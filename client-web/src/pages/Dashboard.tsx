import { useEffect, useState } from "react";
import { graphql } from "../api";
import { Badge, Carte, Erreur, Tableau } from "../composants";

const REQ_PATIENTS = `query Patients($service: String, $pathologie: String, $niveauRisque: String) {
  patients(service: $service, pathologie: $pathologie, niveauRisque: $niveauRisque) {
    id nom prenom serviceHospitalier pathologie niveauRisque
  }
  statistiques { totalPatients patientsRisqueEleve interventionsOuvertes interventionsTotal }
}`;

const REQ_DOSSIER = `query Dossier($id: ID!) {
  patient(id: $id) {
    id nom prenom pathologie niveauRisque
    dernieresMesures(limite: 5) { timestamp frequenceCardiaque spo2 tensionSystolique temperature statutFiabilite }
    alertes(limite: 5) { timestamp type niveau message scoreNews2 }
    traitements { medicament posologie }
    interventions { id niveau statut actions }
  }
}`;

const REQ_INTERVENTIONS = `{
  interventions {
    id patientId typeAlerte niveau message actions couverture rendezVous visite suiviPostHospitalisation statut workflowId dateCreation
    patient { nom prenom telephone }
  }
}`;

/** Service GraphQL : vue consolidee et sur-mesure pour les soignants. */
export default function Dashboard() {
  const [filtres, setFiltres] = useState({ service: "", pathologie: "", niveauRisque: "" });
  const [patients, setPatients] = useState<any[]>([]);
  const [stats, setStats] = useState<any>(null);
  const [dossier, setDossier] = useState<any>(null);
  const [interventions, setInterventions] = useState<any[]>([]);
  const [erreur, setErreur] = useState<string | null>(null);

  async function chercher() {
    try {
      const vars = Object.fromEntries(Object.entries(filtres).map(([k, v]) => [k, v || null]));
      const d = await graphql(REQ_PATIENTS, vars);
      setPatients(d.patients);
      setStats(d.statistiques);
    } catch (e: any) { setErreur(e.message); }
  }

  async function chargerInterventions() {
    try {
      const d = await graphql(REQ_INTERVENTIONS);
      setInterventions(d.interventions.map((i: any) => ({ ...i, nomPatient: i.patient ? `${i.patient.prenom} ${i.patient.nom}` : i.patientId })));
    } catch (e: any) { setErreur(e.message); }
  }

  async function ouvrir(id: string) {
    try {
      setDossier((await graphql(REQ_DOSSIER, { id })).patient);
    } catch (e: any) { setErreur(e.message); }
  }

  async function changerStatut(id: string, statut: string) {
    await graphql(`mutation($id: ID!, $statut: String!) { changerStatutIntervention(id: $id, statut: $statut) { id statut } }`, { id, statut });
    chargerInterventions();
  }

  useEffect(() => {
    chercher();
    chargerInterventions();
    const t = setInterval(chargerInterventions, 5000);   // rafraichissement automatique
    return () => clearInterval(t);
  }, []);

  return (
    <div className="grille">
      <Erreur message={erreur} />
      {stats && (
        <div className="stats">
          <div><b>{stats.totalPatients}</b> patients</div>
          <div><b>{stats.patientsRisqueEleve}</b> a risque eleve</div>
          <div><b>{stats.interventionsOuvertes}</b> interventions ouvertes</div>
          <div><b>{stats.interventionsTotal}</b> interventions au total</div>
        </div>
      )}

      <Carte titre="Fiches d'intervention d'urgence (mise a jour toutes les 5 s)" protocole="GraphQL query interventions">
        <Tableau lignes={interventions}
          colonnes={[["dateCreation", "Date"], ["nomPatient", "Patient"], ["niveau", "Niveau"], ["message", "Alerte"], ["actions", "Actions"], ["couverture", "Couverture"], ["rendezVous", "RDV"], ["visite", "Visite"], ["statut", "Statut"]]}
          actions={(i) => (
            <>
              {i.statut === "NOUVELLE" && <button onClick={() => changerStatut(i.id, "EN_COURS")}>Prendre en charge</button>}
              {i.statut !== "CLOTUREE" && <button onClick={() => changerStatut(i.id, "CLOTUREE")}>Cloturer</button>}
            </>
          )} />
      </Carte>

      <Carte titre="Patients (filtrage dynamique)" protocole="GraphQL query patients(...)">
        <div className="formulaire">
          <label>Service <input value={filtres.service} onChange={(e) => setFiltres({ ...filtres, service: e.target.value })} placeholder="Cardiologie" /></label>
          <label>Pathologie <input value={filtres.pathologie} onChange={(e) => setFiltres({ ...filtres, pathologie: e.target.value })} /></label>
          <label>Risque
            <select value={filtres.niveauRisque} onChange={(e) => setFiltres({ ...filtres, niveauRisque: e.target.value })}>
              <option value="">tous</option><option>FAIBLE</option><option>MOYEN</option><option>ELEVE</option>
            </select>
          </label>
          <button onClick={chercher}>Filtrer</button>
        </div>
        <Tableau lignes={patients} colonnes={[["id", "Id"], ["prenom", "Prenom"], ["nom", "Nom"], ["serviceHospitalier", "Service"], ["pathologie", "Pathologie"], ["niveauRisque", "Risque"]]}
          actions={(p) => <button onClick={() => ouvrir(p.id)}>Dossier consolide</button>} />
      </Carte>

      {dossier && (
        <Carte titre={`Dossier consolide : ${dossier.prenom} ${dossier.nom}`} protocole="1 seule requete GraphQL">
          <p>{dossier.pathologie} - risque <Badge valeur={dossier.niveauRisque} /></p>
          <h4>Dernieres constantes</h4>
          <Tableau lignes={dossier.dernieresMesures} colonnes={[["timestamp", "Date"], ["frequenceCardiaque", "FC"], ["spo2", "SpO2"], ["tensionSystolique", "TA sys"], ["temperature", "Temp"], ["statutFiabilite", "Fiabilite"]]} />
          <h4>Alertes recentes</h4>
          <Tableau lignes={dossier.alertes} colonnes={[["timestamp", "Date"], ["niveau", "Niveau"], ["type", "Type"], ["message", "Message"]]} />
          <h4>Traitement en cours</h4>
          <Tableau lignes={dossier.traitements} colonnes={[["medicament", "Medicament"], ["posologie", "Posologie"]]} />
          <details><summary>Requete GraphQL utilisee</summary><pre className="code">{REQ_DOSSIER}</pre></details>
        </Carte>
      )}
    </div>
  );
}
