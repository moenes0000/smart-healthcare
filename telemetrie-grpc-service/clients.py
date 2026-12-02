"""Appels sortants de la telemetrie vers les autres services (REST interne)."""
import os
import threading

import requests

FIABILITE_URL = os.getenv("FIABILITE_URL", "http://localhost:8086")
ORCHESTRATEUR_URL = os.getenv("ORCHESTRATEUR_URL", "http://localhost:8085")
ANOMALIES_URL = os.getenv("ANOMALIES_URL", "http://localhost:8089")


def verifier_fiabilite(mesure):
    """Appel synchrone (court) au service de fiabilite. Si indisponible : NON_VERIFIEE."""
    try:
        r = requests.post(f"{FIABILITE_URL}/api/fiabilite/valider", json=mesure, timeout=2)
        r.raise_for_status()
        return r.json()
    except Exception as e:  # le service supplementaire ne doit pas bloquer la telemetrie
        print(f"[fiabilite] indisponible : {e}")
        return {"statut": "NON_VERIFIEE", "raisons": ["service de fiabilite indisponible"], "action": "AUCUNE"}


def _en_arriere_plan(fonction, *args):
    threading.Thread(target=fonction, args=args, daemon=True).start()


def declencher_workflow(alerte):
    """Envoie l'alerte a l'orchestrateur sans bloquer le flux gRPC."""
    def appel():
        try:
            r = requests.post(f"{ORCHESTRATEUR_URL}/api/workflows/alerte", json=alerte, timeout=30)
            wf = r.json().get("workflow", {}) if r.ok else {}
            print(f"[orchestrateur] workflow {wf.get('id')} -> {wf.get('statut')}")
        except Exception as e:
            print(f"[orchestrateur] indisponible : {e}")
    _en_arriere_plan(appel)


def analyser_anomalies(patient_id, constante, valeurs):
    """Envoie une serie de valeurs au service d'analyse comportementale."""
    def appel():
        try:
            requests.post(f"{ANOMALIES_URL}/api/anomalies/analyser",
                          json={"patient_id": patient_id, "constante": constante, "valeurs": valeurs}, timeout=5)
        except Exception as e:
            print(f"[anomalies] indisponible : {e}")
    _en_arriere_plan(appel)
