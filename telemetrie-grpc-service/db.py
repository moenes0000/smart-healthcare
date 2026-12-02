"""Base de donnees de la telemetrie : mesures et alertes (SQLAlchemy)."""
import os
from datetime import datetime

from sqlalchemy import Boolean, Column, DateTime, Float, Integer, String, create_engine
from sqlalchemy.orm import declarative_base, sessionmaker

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./telemetrie.db")

engine = create_engine(
    DATABASE_URL,
    connect_args={"check_same_thread": False} if DATABASE_URL.startswith("sqlite") else {},
    pool_pre_ping=True,
)
Session = sessionmaker(bind=engine)
Base = declarative_base()


class MesureDB(Base):
    __tablename__ = "mesures"
    id = Column(Integer, primary_key=True, autoincrement=True)
    patient_id = Column(String, index=True)
    capteur_id = Column(String)
    timestamp = Column(DateTime, default=datetime.now)
    frequence_cardiaque = Column(Float)
    spo2 = Column(Float)
    tension_systolique = Column(Float)
    tension_diastolique = Column(Float)
    temperature = Column(Float)
    frequence_respiratoire = Column(Float)
    chute = Column(Boolean, default=False)
    statut_fiabilite = Column(String)
    score_news2 = Column(Integer)

    def to_json(self):
        return {
            "patientId": self.patient_id,
            "capteurId": self.capteur_id,
            "timestamp": self.timestamp.isoformat(),
            "frequenceCardiaque": self.frequence_cardiaque,
            "spo2": self.spo2,
            "tensionSystolique": self.tension_systolique,
            "tensionDiastolique": self.tension_diastolique,
            "temperature": self.temperature,
            "frequenceRespiratoire": self.frequence_respiratoire,
            "chute": self.chute,
            "statutFiabilite": self.statut_fiabilite,
            "scoreNews2": self.score_news2,
        }


class AlerteDB(Base):
    __tablename__ = "alertes"
    id = Column(String, primary_key=True)
    patient_id = Column(String, index=True)
    type = Column(String)
    niveau = Column(String)
    message = Column(String)
    valeur = Column(Float)
    score_news2 = Column(Integer)
    timestamp = Column(DateTime, default=datetime.now)
    workflow_declenche = Column(Boolean, default=False)

    def to_json(self):
        return {
            "id": self.id,
            "patientId": self.patient_id,
            "type": self.type,
            "niveau": self.niveau,
            "message": self.message,
            "valeur": self.valeur,
            "scoreNews2": self.score_news2,
            "timestamp": self.timestamp.isoformat(),
            "workflowDeclenche": self.workflow_declenche,
        }


def init_db():
    Base.metadata.create_all(engine)
