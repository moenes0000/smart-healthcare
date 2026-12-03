"""
Service supplementaire 1 : Fiabilite des donnees medicales (Python / FastAPI).

Avant qu'une mesure puisse declencher une urgence, on verifie qu'elle est credible :
  - INVALIDE : valeur physiologiquement impossible (capteur debranche, defaillant...)
  - SUSPECTE : variation trop brutale par rapport a la mesure precedente -> nouvelle mesure demandee
  - VALIDE   : la mesure peut etre utilisee
Il suit aussi l'etat des capteurs (en ligne / hors ligne).
"""
import os
from datetime import datetime, timedelta

from fastapi import FastAPI
from pydantic import BaseModel
from sqlalchemy import Column, DateTime, Integer, String, create_engine
from sqlalchemy.orm import declarative_base, sessionmaker

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./fiabilite.db")
engine = create_engine(DATABASE_URL, pool_pre_ping=True,
                       connect_args={"check_same_thread": False} if DATABASE_URL.startswith("sqlite") else {})
Session = sessionmaker(bind=engine)
Base = declarative_base()


class Validation(Base):
    __tablename__ = "validations"
    id = Column(Integer, primary_key=True, autoincrement=True)
    patient_id = Column(String, index=True)
    capteur_id = Column(String)
    date = Column(DateTime, default=datetime.now)
    statut = Column(String)
    raisons = Column(String)


class Capteur(Base):
    __tablename__ = "capteurs"
    capteur_id = Column(String, primary_key=True)
    patient_id = Column(String)
    dernier_contact = Column(DateTime)
    nb_mesures_invalides = Column(Integer, default=0)


Base.metadata.create_all(engine)

app = FastAPI(title="Service de fiabilite des donnees medicales")

# Derniere mesure de reference par patient (en memoire : suffisant pour la demo)
_reference = {}

# Bornes physiologiquement possibles (au-dela : capteur defaillant)
BORNES = {
    "frequence_cardiaque": (20, 250),
    "spo2": (50, 100),
    "tension_systolique": (40, 300),
    "tension_diastolique": (20, 200),
    "temperature": (30, 44),
    "frequence_respiratoire": (1, 80),
}
# Variation maximale credible entre deux mesures successives (sinon : SUSPECTE)
VARIATION_MAX = {"frequence_cardiaque": 40, "spo2": 8, "tension_systolique": 50, "temperature": 2}
NOMS = {"frequence_cardiaque": "du pouls", "spo2": "de l'oxygene", "tension_systolique": "de la tension",
        "tension_diastolique": "de la tension", "temperature": "de la temperature",
        "frequence_respiratoire": "de la respiration"}


class Mesure(BaseModel):
    patient_id: str
    capteur_id: str | None = None
    timestamp: int | None = None          # epoch ms
    frequence_cardiaque: float
    spo2: float
    tension_systolique: float
    tension_diastolique: float
    temperature: float
    frequence_respiratoire: float
    chute: bool = False


@app.post("/api/fiabilite/valider")
def valider(m: Mesure):
    raisons = []
    valeurs = m.model_dump()

    # 1. Valeurs impossibles
    if all(valeurs[c] == 0 for c in BORNES):
        raisons.append("toutes les valeurs sont nulles (capteur debranche ?)")
    else:
        for champ, (mini, maxi) in BORNES.items():
            if not mini <= valeurs[champ] <= maxi:
                raisons.append(f"valeur impossible {NOMS[champ]} ({valeurs[champ]:.0f})")
        if m.tension_systolique <= m.tension_diastolique:
            raisons.append("tension systolique <= diastolique")
    statut = "INVALIDE" if raisons else "VALIDE"

    # 2. Incoherences temporelles et variations brutales
    if statut == "VALIDE":
        if m.timestamp:
            ecart = abs(datetime.now() - datetime.fromtimestamp(m.timestamp / 1000))
            if ecart > timedelta(minutes=5):
                raisons.append("horodatage incoherent (horloge du capteur ?)")
        precedente = _reference.get(m.patient_id)
        if precedente and datetime.now() - precedente["date"] < timedelta(minutes=5):
            for champ, maxi in VARIATION_MAX.items():
                delta = abs(valeurs[champ] - precedente[champ])
                if delta > maxi:
                    raisons.append(f"variation brutale {NOMS[champ]} ({precedente[champ]:.0f} -> {valeurs[champ]:.0f})")
        if raisons:
            statut = "SUSPECTE"
        # la mesure devient la reference : si la suivante confirme la valeur, elle sera VALIDE
        _reference[m.patient_id] = {**valeurs, "date": datetime.now()}

    # 3. Enregistrement + etat du capteur
    with Session() as s:
        s.add(Validation(patient_id=m.patient_id, capteur_id=m.capteur_id, statut=statut, raisons="; ".join(raisons)))
        if m.capteur_id:
            c = s.get(Capteur, m.capteur_id) or Capteur(capteur_id=m.capteur_id, nb_mesures_invalides=0)
            c.patient_id = m.patient_id
            c.dernier_contact = datetime.now()
            if statut == "INVALIDE":
                c.nb_mesures_invalides = (c.nb_mesures_invalides or 0) + 1
            s.merge(c)
        s.commit()

    action = {"VALIDE": "AUCUNE", "SUSPECTE": "NOUVELLE_MESURE", "INVALIDE": "VERIFIER_CAPTEUR"}[statut]
    return {"statut": statut, "raisons": raisons, "action": action}


@app.get("/api/fiabilite/validations")
def validations(patientId: str | None = None, statut: str | None = None, limite: int = 30):
    with Session() as s:
        q = s.query(Validation)
        if patientId:
            q = q.filter(Validation.patient_id == patientId)
        if statut:
            q = q.filter(Validation.statut == statut)
        return [{"id": v.id, "patientId": v.patient_id, "capteurId": v.capteur_id, "date": v.date.isoformat(),
                 "statut": v.statut, "raisons": v.raisons}
                for v in q.order_by(Validation.id.desc()).limit(limite).all()]


@app.get("/api/fiabilite/capteurs")
def capteurs():
    """Un capteur est hors ligne s'il n'a rien envoye depuis 30 secondes."""
    with Session() as s:
        return [{"capteurId": c.capteur_id, "patientId": c.patient_id,
                 "dernierContact": c.dernier_contact.isoformat() if c.dernier_contact else None,
                 "enLigne": bool(c.dernier_contact and datetime.now() - c.dernier_contact < timedelta(seconds=30)),
                 "mesuresInvalides": c.nb_mesures_invalides}
                for c in s.query(Capteur).all()]


@app.get("/api/fiabilite/sante")
def sante():
    return {"statut": "UP"}
