import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, formater, Tableau, Technique, useModeTechnique } from "../composants";

const MESURE_NORMALE = { frequence_cardiaque: 76, spo2: 98, tension_systolique: 122, tension_diastolique: 78, temperature: 36.8, frequence_respiratoire: 15, chute: false };
const MESURE_CRITIQUE = { frequence_cardiaque: 150, spo2: 86, tension_systolique: 88, tension_diastolique: 60, temperature: 37.2, frequence_respiratoire: 28, chute: false };

/** Surveillance à distance : alertes temps réel (flux gRPC) et prises en charge automatiques. */
export default function Telemetrie() {
  const technique = useModeTechnique();
  const [alertes, setAlertes] = useState<any[]>([]);
  const [capteurs, setCapteurs] = useState<any[]>([]);
  const [workflows, setWorkflows] = useState<any[]>([]);
  const [patients, setPatients] = useState<any[]>([]);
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
    rest("/api/portail/patients").then(setPatients).catch(() => setPatients([]));
    charger();
    const t = setInterval(charger, 3000);
    return () => clearInterval(t);
  }, []);

  const nom = (id: string) => {
    const p = patients.find((x) => x.id === id);
    return p ? `${p.prenom} ${p.nom}` : id;
  };

  async function envoyer(mesure: object) {
    try {
      setRetour(await rest("/api/telemetrie/mesures", "POST", { ...mesure, patient_id: patientId }));
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  async function workflowManuel() {
    try {
      const r = await rest("/api/workflows/alerte", "POST", { patientId, type: "TEST_MANUEL", niveau: "ELEVE", message: "Déclenchement manuel" });
      setDetail(r);
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  const colonnesEtapes: [string, string][] = technique
    ? [["ordre", "#"], ["nom", "Étape"], ["protocole", "Protocole"], ["statut", "Résultat"], ["detail", "Détail"]]
    : [["ordre", "#"], ["nom", "Étape"], ["statut", "Résultat"], ["detail", "Détail"]];

  return (
    <div className="grille">
      <Erreur message={erreur} />

      <Technique>
        <Carte titre="Simulateur de mesures" protocole="HTTP de test — le vrai capteur utilise gRPC (capteur.py)">
          <div className="formulaire">
            <label>Patient
              <select value={patientId} onChange={(e) => setPatientId(e.target.value)}>
                {patients.map((p) => <option key={p.id} value={p.id}>{p.prenom} {p.nom}</option>)}
              </select>
            </label>
            <button onClick={() => envoyer(MESURE_NORMALE)}>Mesure normale</button>
            <button className="danger" onClick={() => envoyer(MESURE_CRITIQUE)}>Mesure critique</button>
            <button onClick={workflowManuel}>Lancer une prise en charge</button>
          </div>
          {retour && <p className="info">Mesure {formater(retour.statut_fiabilite)} · niveau {formater(retour.niveau)} (score NEWS2 {retour.score_news2}) — {retour.message}</p>}
          <p className="aide">Une mesure critique isolée juste après une mesure normale est jugée suspecte : envoyez-en une seconde pour confirmer l'alerte.</p>
        </Carte>
      </Technique>

      <Carte titre="Alertes en temps réel" protocole="GET /api/telemetrie/alertes">
        <Tableau lignes={alertes.map((a) => ({ ...a, patient: nom(a.patientId) }))} vide="Aucune alerte. Tout va bien."
          colonnes={[["timestamp", "Heure"], ["patient", "Patient"], ["niveau", "Gravité"], ["message", "Détail"]]} />
      </Carte>

      <Carte titre="Prises en charge automatiques" protocole="GET /api/workflows (orchestrateur)">
        <Tableau lignes={workflows.map((w) => ({ ...w, patient: nom(w.patientId) }))} vide="Aucune prise en charge pour le moment."
          colonnes={[["dateDebut", "Début"], ["patient", "Patient"], ["niveau", "Gravité"], ["statut", "Statut"], ["resume", "Résumé"]]}
          actions={(w) => <button onClick={async () => setDetail(await rest(`/api/workflows/${w.id}`))}>Voir les étapes</button>} />
      </Carte>

      {detail && (
        <Carte titre={`Étapes de la prise en charge de ${nom(detail.workflow?.patientId)}`} protocole={detail.workflow?.id}>
          <Tableau lignes={detail.etapes} colonnes={colonnesEtapes} />
        </Carte>
      )}

      <Carte titre="Capteurs connectés" protocole="GET /api/telemetrie/capteurs">
        <Tableau lignes={capteurs.map((c) => ({ ...c, patient: nom(c.patientId) }))} vide="Aucun capteur n'a encore envoyé de mesure."
          colonnes={[["patient", "Patient"], ["capteurId", "Capteur"], ["derniereMesure", "Dernière mesure"], ["enLigne", "En ligne"]]} />
      </Carte>
    </div>
  );
}
