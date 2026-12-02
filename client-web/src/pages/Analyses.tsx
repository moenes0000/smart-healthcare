import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

/** Services supplementaires Python : fiabilite des donnees + anomalies comportementales. */
export default function Analyses() {
  const [rejets, setRejets] = useState<any[]>([]);
  const [capteurs, setCapteurs] = useState<any[]>([]);
  const [anomalies, setAnomalies] = useState<any[]>([]);
  const [toutes, setToutes] = useState(false);
  const [erreur, setErreur] = useState<string | null>(null);

  async function charger() {
    try {
      const v = await rest<any[]>("/api/fiabilite/validations?limite=50");
      setRejets(v.filter((x) => x.statut !== "VALIDE"));
      setCapteurs(await rest("/api/fiabilite/capteurs"));
      setAnomalies(await rest(`/api/anomalies?toutes=${toutes}`));
      setErreur(null);
    } catch (e: any) { setErreur(e.message); }
  }
  useEffect(() => { charger(); }, [toutes]);

  return (
    <div className="grille">
      <Erreur message={erreur} />
      <button onClick={charger}>Rafraichir</button>
      <Carte titre="Mesures rejetees ou suspectes" protocole="GET /api/fiabilite/validations">
        <Tableau lignes={rejets} colonnes={[["date", "Date"], ["patientId", "Patient"], ["capteurId", "Capteur"], ["statut", "Statut"], ["raisons", "Raisons"]]} />
      </Carte>
      <Carte titre="Etat des capteurs" protocole="GET /api/fiabilite/capteurs">
        <Tableau lignes={capteurs} colonnes={[["capteurId", "Capteur"], ["patientId", "Patient"], ["dernierContact", "Dernier contact"], ["enLigne", "En ligne"], ["mesuresInvalides", "Mesures invalides"]]} />
      </Carte>
      <Carte titre="Anomalies comportementales" protocole="GET /api/anomalies">
        <label><input type="checkbox" checked={toutes} onChange={(e) => setToutes(e.target.checked)} /> afficher aussi les analyses stables</label>
        <Tableau lignes={anomalies} colonnes={[["date", "Date"], ["patientId", "Patient"], ["constante", "Constante"], ["type", "Type"], ["zScore", "z"], ["message", "Detail"]]} />
      </Carte>
    </div>
  );
}
