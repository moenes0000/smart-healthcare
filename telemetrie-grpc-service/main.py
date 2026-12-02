"""
Service de Telemetrie medicale (gRPC) - point d'entree.

  - Serveur gRPC (port 50051) : streaming des mesures depuis les capteurs IoT
  - API HTTP de lecture (port 8084) : utilisee par le dashboard GraphQL et le client web
"""
import os
import queue
import time
from concurrent import futures
from datetime import datetime, timedelta

import grpc
import uvicorn
from fastapi import FastAPI

import telemetrie_pb2 as pb
import telemetrie_pb2_grpc as pb_grpc
from db import AlerteDB, MesureDB, Session, init_db
from traitement import abonner, desabonner, traiter_mesure

GRPC_PORT = int(os.getenv("GRPC_PORT", "50051"))
HTTP_PORT = int(os.getenv("HTTP_PORT", "8084"))


# =====================================================================
#  Implementation du service gRPC
# =====================================================================
class TelemetrieService(pb_grpc.TelemetrieServiceServicer):

    def EnvoyerMesures(self, request_iterator, context):
        """Streaming bidirectionnel : une reponse (Accuse) par mesure recue."""
        for mesure in request_iterator:
            m = {
                "patient_id": mesure.patient_id, "capteur_id": mesure.capteur_id, "timestamp": mesure.timestamp,
                "frequence_cardiaque": mesure.frequence_cardiaque, "spo2": mesure.spo2,
                "tension_systolique": mesure.tension_systolique, "tension_diastolique": mesure.tension_diastolique,
                "temperature": mesure.temperature, "frequence_respiratoire": mesure.frequence_respiratoire,
                "chute": mesure.chute_detectee,
            }
            accuse = traiter_mesure(m)
            yield pb.Accuse(**accuse)

    def SurveillerAlertes(self, request, context):
        """Streaming serveur : pousse chaque nouvelle alerte a la centrale de surveillance."""
        q = abonner()
        try:
            while context.is_active():
                try:
                    a = q.get(timeout=1)
                except queue.Empty:
                    continue
                if request.patient_id and request.patient_id != a["patientId"]:
                    continue
                yield pb.Alerte(id=a["id"], patient_id=a["patientId"], type=a["type"], niveau=a["niveau"],
                                message=a["message"], valeur=a["valeur"] or 0, score_news2=a["scoreNews2"] or 0,
                                timestamp=int(time.time() * 1000))
        finally:
            desabonner(q)

    def DernieresMesures(self, request, context):
        limite = request.limite or 10
        with Session() as s:
            lignes = (s.query(MesureDB).filter(MesureDB.patient_id == request.patient_id)
                      .order_by(MesureDB.id.desc()).limit(limite).all())
            return pb.ListeMesures(mesures=[pb.Mesure(
                patient_id=x.patient_id, capteur_id=x.capteur_id or "",
                timestamp=int(x.timestamp.timestamp() * 1000),
                frequence_cardiaque=x.frequence_cardiaque, spo2=x.spo2,
                tension_systolique=x.tension_systolique, tension_diastolique=x.tension_diastolique,
                temperature=x.temperature, frequence_respiratoire=x.frequence_respiratoire,
                chute_detectee=bool(x.chute)) for x in lignes])


def demarrer_grpc():
    serveur = grpc.server(futures.ThreadPoolExecutor(max_workers=20))
    pb_grpc.add_TelemetrieServiceServicer_to_server(TelemetrieService(), serveur)
    serveur.add_insecure_port(f"[::]:{GRPC_PORT}")
    serveur.start()
    print(f">>> Serveur gRPC demarre sur le port {GRPC_PORT}")
    return serveur


# =====================================================================
#  API HTTP de lecture (consommee par le dashboard et le client web)
# =====================================================================
app = FastAPI(title="Telemetrie - API de lecture",
              description="Lecture des mesures et alertes. L'ingestion temps reel se fait en gRPC.")


@app.get("/api/telemetrie/mesures")
def mesures(patientId: str, limite: int = 20):
    with Session() as s:
        lignes = (s.query(MesureDB).filter(MesureDB.patient_id == patientId)
                  .order_by(MesureDB.id.desc()).limit(limite).all())
        return [x.to_json() for x in lignes]


@app.get("/api/telemetrie/alertes")
def alertes(patientId: str | None = None, limite: int = 20):
    with Session() as s:
        q = s.query(AlerteDB)
        if patientId:
            q = q.filter(AlerteDB.patient_id == patientId)
        return [x.to_json() for x in q.order_by(AlerteDB.timestamp.desc()).limit(limite).all()]


@app.get("/api/telemetrie/capteurs")
def capteurs():
    """Etat des capteurs : en ligne si une mesure a ete recue il y a moins de 30 s."""
    with Session() as s:
        resultat = {}
        for x in s.query(MesureDB).order_by(MesureDB.id.desc()).limit(500).all():
            if x.capteur_id not in resultat:
                resultat[x.capteur_id] = {
                    "capteurId": x.capteur_id, "patientId": x.patient_id,
                    "derniereMesure": x.timestamp.isoformat(),
                    "enLigne": datetime.now() - x.timestamp < timedelta(seconds=30)}
        return list(resultat.values())


@app.post("/api/telemetrie/mesures")
def envoyer_mesure_http(m: dict):
    """Outil de test : meme traitement que le flux gRPC, mais via HTTP (bouton du client web)."""
    m.setdefault("capteur_id", "SIMULATEUR-WEB")
    return traiter_mesure(m)


@app.get("/api/telemetrie/sante")
def sante():
    return {"statut": "UP", "grpc": GRPC_PORT}


if __name__ == "__main__":
    init_db()
    serveur_grpc = demarrer_grpc()
    uvicorn.run(app, host="0.0.0.0", port=HTTP_PORT)
    serveur_grpc.stop(0)
