"""
Traitement d'une mesure (commun au flux gRPC et a l'API HTTP de test) :
  1. verification de la fiabilite (service supplementaire Python)
  2. calcul NEWS2 + detection des seuils critiques
  3. enregistrement
  4. alerte temps reel + declenchement de l'orchestrateur
  5. envoi periodique au service d'analyse comportementale
"""
import queue
import threading
import time
import uuid
from datetime import datetime

import clients
from db import AlerteDB, MesureDB, Session
from regles import evaluer

DELAI_ENTRE_WORKFLOWS = 60      # secondes : evite de declencher 10 workflows pour la meme crise
_derniers_workflows = {}        # "patient:type d alerte" -> time.time()
_compteurs = {}                 # patient_id -> nombre de mesures valides
_abonnes = []                   # files des clients SurveillerAlertes (streaming serveur)
_verrou = threading.Lock()


def abonner():
    q = queue.Queue()
    with _verrou:
        _abonnes.append(q)
    return q


def desabonner(q):
    with _verrou:
        if q in _abonnes:
            _abonnes.remove(q)


def _diffuser(alerte):
    with _verrou:
        for q in _abonnes:
            q.put(alerte)


def traiter_mesure(m):
    """m : dict au format snake_case (meme noms que le .proto). Renvoie un dict 'accuse'."""
    if not m.get("timestamp"):
        m["timestamp"] = int(time.time() * 1000)

    # 1. Fiabilite
    fiab = clients.verifier_fiabilite(m)
    statut = fiab.get("statut", "NON_VERIFIEE")

    # 2. Evaluation medicale
    niveau, score, type_alerte, message, valeur = evaluer(m)

    # 3. Enregistrement
    with Session() as s:
        s.add(MesureDB(
            patient_id=m["patient_id"], capteur_id=m.get("capteur_id"),
            timestamp=datetime.fromtimestamp(m["timestamp"] / 1000),
            frequence_cardiaque=m["frequence_cardiaque"], spo2=m["spo2"],
            tension_systolique=m["tension_systolique"], tension_diastolique=m["tension_diastolique"],
            temperature=m["temperature"], frequence_respiratoire=m["frequence_respiratoire"],
            chute=bool(m.get("chute")), statut_fiabilite=statut, score_news2=score))
        s.commit()

    accuse = {"patient_id": m["patient_id"], "recue": True, "statut_fiabilite": statut,
              "alerte": False, "niveau": niveau, "score_news2": score, "message": "Mesure enregistree"}

    # Mesure non fiable : pas d'alerte, on demande une nouvelle mesure
    if statut == "INVALIDE":
        accuse["message"] = "Mesure rejetee (capteur ?) : " + "; ".join(fiab.get("raisons", []))
        return accuse
    if statut == "SUSPECTE":
        accuse["message"] = "Mesure suspecte, nouvelle mesure demandee : " + "; ".join(fiab.get("raisons", []))
        return accuse

    # 5. Analyse comportementale toutes les 10 mesures valides
    _envoyer_analyse_si_besoin(m["patient_id"])

    # 4. Alerte
    if niveau in ("ELEVE", "CRITIQUE"):
        alerte = AlerteDB(id="AL-" + uuid.uuid4().hex[:8].upper(), patient_id=m["patient_id"],
                          type=type_alerte, niveau=niveau, message=message, valeur=valeur, score_news2=score)
        lancer = _workflow_autorise(f"{m['patient_id']}:{type_alerte}")
        alerte.workflow_declenche = lancer
        with Session() as s:
            s.add(alerte)
            s.commit()
            donnees = alerte.to_json()
        _diffuser(donnees)
        if lancer:
            clients.declencher_workflow(donnees)
        accuse["alerte"] = True
        accuse["message"] = f"ALERTE {niveau} : {message}" + ("" if lancer else " (workflow deja en cours)")
        print(f"[alerte] {m['patient_id']} {niveau} {message}")
    return accuse


def _workflow_autorise(cle):
    with _verrou:
        maintenant = time.time()
        if maintenant - _derniers_workflows.get(cle, 0) < DELAI_ENTRE_WORKFLOWS:
            return False
        _derniers_workflows[cle] = maintenant
        return True


def _envoyer_analyse_si_besoin(patient_id):
    with _verrou:
        _compteurs[patient_id] = _compteurs.get(patient_id, 0) + 1
        envoyer = _compteurs[patient_id] % 10 == 0
    if not envoyer:
        return
    with Session() as s:
        dernieres = (s.query(MesureDB)
                     .filter(MesureDB.patient_id == patient_id,
                             MesureDB.statut_fiabilite.in_(["VALIDE", "NON_VERIFIEE"]))
                     .order_by(MesureDB.id.desc()).limit(40).all())
        fc = [x.frequence_cardiaque for x in reversed(dernieres)]
        spo2 = [x.spo2 for x in reversed(dernieres)]
    clients.analyser_anomalies(patient_id, "frequence_cardiaque", fc)
    clients.analyser_anomalies(patient_id, "spo2", spo2)
