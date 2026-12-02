"""
Service supplementaire 4 : Analyse des anomalies comportementales (Python / FastAPI).

Detecte les changements inhabituels dans les constantes d'un patient, meme sans depasser
les seuils critiques. On compare les dernieres mesures a la "ligne de base" du patient :
  - z-score : ecart des 5 dernieres mesures par rapport a la moyenne habituelle
  - tendance : pente de la regression lineaire (derive progressive)
"""
import os
import statistics
from datetime import datetime

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from sqlalchemy import Boolean, Column, DateTime, Float, Integer, String, create_engine
from sqlalchemy.orm import declarative_base, sessionmaker

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./anomalies.db")
engine = create_engine(DATABASE_URL, pool_pre_ping=True,
                       connect_args={"check_same_thread": False} if DATABASE_URL.startswith("sqlite") else {})
Session = sessionmaker(bind=engine)
Base = declarative_base()


class Analyse(Base):
    __tablename__ = "analyses"
    id = Column(Integer, primary_key=True, autoincrement=True)
    patient_id = Column(String, index=True)
    constante = Column(String)
    date = Column(DateTime, default=datetime.now)
    moyenne_habituelle = Column(Float)
    moyenne_recente = Column(Float)
    z_score = Column(Float)
    pente = Column(Float)
    anomalie = Column(Boolean)
    type = Column(String)
    message = Column(String)

    def to_json(self):
        return {"id": self.id, "patientId": self.patient_id, "constante": self.constante,
                "date": self.date.isoformat(), "moyenneHabituelle": self.moyenne_habituelle,
                "moyenneRecente": self.moyenne_recente, "zScore": self.z_score, "pente": self.pente,
                "anomalie": self.anomalie, "type": self.type, "message": self.message}


Base.metadata.create_all(engine)
app = FastAPI(title="Service d'analyse des anomalies comportementales")


class Serie(BaseModel):
    patient_id: str
    constante: str = "frequence_cardiaque"
    valeurs: list[float]


def pente(valeurs):
    """Pente de la droite des moindres carres (variation moyenne par mesure)."""
    n = len(valeurs)
    mx, my = (n - 1) / 2, statistics.fmean(valeurs)
    num = sum((i - mx) * (v - my) for i, v in enumerate(valeurs))
    den = sum((i - mx) ** 2 for i in range(n))
    return num / den if den else 0.0


def analyser_serie(valeurs):
    base, recentes = valeurs[:-5], valeurs[-5:]
    moy_base = statistics.fmean(base)
    ecart = max(statistics.pstdev(base), 1.0)      # evite la division par ~0
    moy_rec = statistics.fmean(recentes)
    z = (moy_rec - moy_base) / ecart
    p = pente(valeurs)

    if abs(z) >= 3:
        type_, anomalie = "CHANGEMENT_BRUTAL", True
    elif abs(z) >= 2:
        type_, anomalie = "CHANGEMENT_INHABITUEL", True
    elif abs(p) * len(valeurs) > 3 * ecart:
        type_, anomalie = "DERIVE_PROGRESSIVE", True
    else:
        type_, anomalie = "STABLE", False
    sens = "hausse" if moy_rec > moy_base else "baisse"
    message = (f"{type_} : moyenne recente {moy_rec:.1f} vs habituelle {moy_base:.1f} "
               f"({sens}, z = {z:.1f}, pente = {p:.2f}/mesure)")
    return moy_base, moy_rec, z, p, anomalie, type_, message


@app.post("/api/anomalies/analyser")
def analyser(serie: Serie):
    if len(serie.valeurs) < 10:
        raise HTTPException(400, "Au moins 10 valeurs sont necessaires")
    moy_base, moy_rec, z, p, anomalie, type_, message = analyser_serie(serie.valeurs)
    with Session() as s:
        a = Analyse(patient_id=serie.patient_id, constante=serie.constante, moyenne_habituelle=round(moy_base, 2),
                    moyenne_recente=round(moy_rec, 2), z_score=round(z, 2), pente=round(p, 3),
                    anomalie=anomalie, type=type_, message=message)
        s.add(a)
        s.commit()
        return a.to_json()


@app.get("/api/anomalies")
def lister(patientId: str | None = None, toutes: bool = False, limite: int = 30):
    """Par defaut, seules les analyses ayant detecte une anomalie sont renvoyees."""
    with Session() as s:
        q = s.query(Analyse)
        if patientId:
            q = q.filter(Analyse.patient_id == patientId)
        if not toutes:
            q = q.filter(Analyse.anomalie.is_(True))
        return [a.to_json() for a in q.order_by(Analyse.id.desc()).limit(limite).all()]


@app.get("/api/anomalies/sante")
def sante():
    return {"statut": "UP"}
