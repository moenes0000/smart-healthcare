import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

const MESURE_NORMALE = { frequence_cardiaque: 76, spo2: 98, tension_systolique: 122, tension_diastolique: 78, temperature: 36.8, frequence_respiratoire: 15, chute: false };
const MESURE_CRITIQUE = { frequence_cardiaque: 150, spo2: 86, tension_systolique: 88, tension_diastolique: 60, temperature: 37.2, frequence_respiratoire: 28, chute: false };

/** Alertes temps reel (issues du flux gRPC) + workflows de l'orchestrateur. */
export default function Telemetrie() {
  const [alertes, setAlertes] = useState<any[]>([]);
  const [capteurs, setCapteurs] = useState<any[]>([]);
  const [workflows, setWorkflows] = useState<any[]>([]);
  const [detail, setDetail] = useState<any>(null);
  const [patientId, setPatientId] = useState("P002");
  const [retour, setRetour] = useState<any>(null);
  const [erreur, setErreur] = useState<string | null>(null);

  async function charger() {
    try {
      setAlertes(await rest("/api/telemetrie/alertes?limite=15"));
      setCapteurs(await rest("/api/telemetrie/capteurs"));
      setWorkflows(await rest("/api/workflows"));
      setErreur(null);
    } catch (e: any) { setErreur(e.message); }
  }

  useEffect(() => {
    charger();
    const t = setInterval(charger, 3000);
    return () => clearInterval(t);
  }, []);

  async function envoyer(mesure: object) {
    try {
      setRetour(await rest("/api/telemetrie/mesures", "POST", { ...mesure, patient_id: patientId }));
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  async function workflowManuel() {
    try {
      const r = await rest("/api/workflows/alerte", "POST", { patientId, type: "TEST_MANUEL", niveau: "ELEVE", message: "Declenchement manuel depuis le client web" });
      setDetail(r);
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  return (
    <div className="grille">
      <Erreur message={erreur} />
      <Carte titre="Simulation" protocole="(le vrai capteur utilise gRPC : capteur.py)">
        <div className="formulaire">
          <label>Patient
            <select value={patientId} onChange={(e) => setPatientId(e.target.value)}>
              <option>P001</option><option>P002</option><option>P003</option>
            </select>
          </label>
          <button onClick={() => envoyer(MESURE_NORMALE)}>Envoyer mesure normale</button>
          <button className="danger" onClick={() => envoyer(MESURE_CRITIQUE)}>Envoyer mesure critique</button>
          <button onClick={workflowManuel}>Declencher le workflow manuellement</button>
        </div>
        {retour && <p className="info">[{retour.statut_fiabilite}] niveau {retour.niveau} (NEWS2 {retour.score_news2}) : {retour.message}</p>}
        <p className="aide">Une mesure critique isolee apres une mesure normale est jugee SUSPECTE par le service de fiabilite :
          cliquez une deuxieme fois pour la confirmer et declencher l'alerte.</p>
      </Carte>

      <Carte titre="Alertes temps reel" protocole="GET /api/telemetrie/alertes">
        <Tableau lignes={alertes}
          colonnes={[["timestamp", "Date"], ["patientId", "Patient"], ["niveau", "Niveau"], ["type", "Type"], ["message", "Message"], ["workflowDeclenche", "Workflow"]]} />
      </Carte>

      <Carte titre="Workflows de prise en charge" protocole="GET /api/workflows (orchestrateur)">
        <Tableau lignes={workflows} colonnes={[["dateDebut", "Debut"], ["id", "Workflow"], ["patientId", "Patient"], ["niveau", "Niveau"], ["statut", "Statut"], ["resume", "Resume"]]}
          actions={(w) => <button onClick={async () => setDetail(await rest(`/api/workflows/${w.id}`))}>Etapes</button>} />
      </Carte>

      {detail && (
        <Carte titre={`Etapes du workflow ${detail.workflow?.id}`}>
          <Tableau lignes={detail.etapes} colonnes={[["ordre", "#"], ["nom", "Etape"], ["protocole", "Protocole"], ["statut", "Statut"], ["detail", "Detail"]]} />
        </Carte>
      )}

      <Carte titre="Capteurs" protocole="GET /api/telemetrie/capteurs">
        <Tableau lignes={capteurs} colonnes={[["capteurId", "Capteur"], ["patientId", "Patient"], ["derniereMesure", "Derniere mesure"], ["enLigne", "En ligne"]]} />
      </Carte>
    </div>
  );
}
