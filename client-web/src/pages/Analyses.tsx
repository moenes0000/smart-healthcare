import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

const CONSTANTES: Record<string, string> = { frequence_cardiaque: "Pouls", spo2: "Saturation (SpO2)" };
const TYPES: Record<string, string> = {
  CHANGEMENT_BRUTAL: "Changement brutal", CHANGEMENT_INHABITUEL: "Changement inhabituel",
  DERIVE_PROGRESSIVE: "Dérive progressive", STABLE: "Stable",
};

/** Qualité des mesures (service de fiabilité) et changements inhabituels (service d'anomalies). */
export default function Analyses() {
  const [rejets, setRejets] = useState<any[]>([]);
  const [capteurs, setCapteurs] = useState<any[]>([]);
  const [anomalies, setAnomalies] = useState<any[]>([]);
  const [patients, setPatients] = useState<any[]>([]);
  const [toutes, setToutes] = useState(false);
  const [erreur, setErreur] = useState<string | null>(null);

  async function charger() {
    try {
      const v = await rest<any[]>("/api/fiabilite/validations?limite=50");
      setRejets(v.filter((x) => x.statut !== "VALIDE"));
      setCapteurs(await rest("/api/fiabilite/capteurs"));
      setAnomalies(await rest(`/api/anomalies?toutes=${toutes}`));
      setPatients(await rest("/api/portail/patients"));
      setErreur(null);
    } catch (e: any) { setErreur(e.message); }
  }
  useEffect(() => { charger(); }, [toutes]);

  const nom = (id: string) => {
    const p = patients.find((x) => x.id === id);
    return p ? `${p.prenom} ${p.nom}` : id;
  };

  return (
    <div className="grille">
      <Erreur message={erreur} />
      <div><button onClick={charger}>Actualiser</button></div>

      <Carte titre="Changements inhabituels chez les patients" protocole="GET /api/anomalies">
        <label className="case"><input type="checkbox" checked={toutes} onChange={(e) => setToutes(e.target.checked)} /> Afficher aussi les analyses sans anomalie</label>
        <Tableau vide="Aucun changement inhabituel détecté."
          lignes={anomalies.map((a) => ({ ...a, patient: nom(a.patientId), constanteLibelle: CONSTANTES[a.constante] ?? a.constante, typeLibelle: TYPES[a.type] ?? a.type }))}
          colonnes={[["date", "Date"], ["patient", "Patient"], ["constanteLibelle", "Constante"], ["typeLibelle", "Résultat"], ["moyenneHabituelle", "Habituellement"], ["moyenneRecente", "Récemment"]]} />
      </Carte>

      <Carte titre="Mesures écartées (suspectes ou invalides)" protocole="GET /api/fiabilite/validations">
        <Tableau lignes={rejets.map((r) => ({ ...r, patient: nom(r.patientId) }))} vide="Aucune mesure écartée."
          colonnes={[["date", "Date"], ["patient", "Patient"], ["statut", "Statut"], ["raisons", "Raison"]]} />
      </Carte>

      <Carte titre="État des capteurs" protocole="GET /api/fiabilite/capteurs">
        <Tableau lignes={capteurs.map((c) => ({ ...c, patient: nom(c.patientId) }))} vide="Aucun capteur connu."
          colonnes={[["patient", "Patient"], ["capteurId", "Capteur"], ["dernierContact", "Dernier contact"], ["enLigne", "En ligne"], ["mesuresInvalides", "Mesures invalides"]]} />
      </Carte>
    </div>
  );
}
