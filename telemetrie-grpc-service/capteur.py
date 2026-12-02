"""
Capteur IoT virtuel : envoie des constantes vitales en streaming gRPC.

Exemples :
  python capteur.py --patient P002 --scenario normal
  python capteur.py --patient P003 --scenario tachycardie   (alerte ELEVE -> visite infirmiere)
  python capteur.py --patient P002 --scenario critique      (crise cardiaque progressive -> ambulance)
  python capteur.py --patient P003 --scenario aberrant      (capteur defaillant : valeurs impossibles)
  python capteur.py --patient P002 --scenario chute
  python capteur.py --surveiller                            (centrale : affiche les alertes en direct)
"""
import argparse
import random
import time

import grpc

import telemetrie_pb2 as pb
import telemetrie_pb2_grpc as pb_grpc


def constantes(scenario, i):
    """Genere une mesure selon le scenario et le numero de la mesure."""
    m = dict(frequence_cardiaque=random.uniform(68, 82), spo2=random.uniform(96, 99),
             tension_systolique=random.uniform(115, 130), tension_diastolique=random.uniform(72, 84),
             temperature=random.uniform(36.5, 37.1), frequence_respiratoire=random.uniform(13, 17),
             chute_detectee=False)
    if scenario == "critique" and i >= 5:
        # degradation brutale a partir de la 6e mesure
        m.update(frequence_cardiaque=random.uniform(145, 155), spo2=random.uniform(85, 88),
                 tension_systolique=random.uniform(85, 92), frequence_respiratoire=random.uniform(26, 30))
    elif scenario == "tachycardie" and i >= 5:
        # alerte de niveau ELEVE (une seule constante anormale) -> visite infirmiere
        m.update(frequence_cardiaque=random.uniform(134, 140))
    elif scenario == "aberrant" and i % 3 == 2:
        m.update(frequence_cardiaque=random.choice([0, 300]), spo2=random.choice([0, 120]))
    elif scenario == "chute" and i == 5:
        m.update(chute_detectee=True, frequence_cardiaque=random.uniform(95, 105))
    return {k: (round(v, 1) if isinstance(v, float) else v) for k, v in m.items()}


def flux_mesures(patient, capteur, scenario, nombre, intervalle):
    for i in range(nombre):
        m = constantes(scenario, i)
        print(f"-> mesure {i + 1}: FC={m['frequence_cardiaque']:.0f} SpO2={m['spo2']:.0f} "
              f"TA={m['tension_systolique']:.0f} T={m['temperature']:.1f} FR={m['frequence_respiratoire']:.0f}"
              f"{' CHUTE' if m['chute_detectee'] else ''}")
        yield pb.Mesure(patient_id=patient, capteur_id=capteur, timestamp=int(time.time() * 1000), **m)
        time.sleep(intervalle)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--serveur", default="localhost:50051")
    p.add_argument("--patient", default="P002")
    p.add_argument("--capteur", default=None)
    p.add_argument("--scenario", choices=["normal", "tachycardie", "critique", "aberrant", "chute"], default="normal")
    p.add_argument("--nombre", type=int, default=12)
    p.add_argument("--intervalle", type=float, default=1.0)
    p.add_argument("--surveiller", action="store_true", help="mode centrale de surveillance")
    a = p.parse_args()

    with grpc.insecure_channel(a.serveur) as canal:
        stub = pb_grpc.TelemetrieServiceStub(canal)
        if a.surveiller:
            print("Centrale de surveillance : en attente d'alertes (Ctrl+C pour quitter)...")
            for alerte in stub.SurveillerAlertes(pb.DemandeSurveillance()):
                print(f"!!! [{alerte.niveau}] {alerte.patient_id} {alerte.type} : {alerte.message}")
            return

        capteur = a.capteur or f"CAPT-{a.patient}"
        reponses = stub.EnvoyerMesures(flux_mesures(a.patient, capteur, a.scenario, a.nombre, a.intervalle))
        for r in reponses:
            prefixe = "!!!" if r.alerte else "<-"
            print(f"   {prefixe} [{r.statut_fiabilite}] niveau={r.niveau} NEWS2={r.score_news2} : {r.message}")


if __name__ == "__main__":
    main()
