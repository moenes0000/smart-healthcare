import { useEffect, useState } from "react";
import { graphql } from "../api";
import { Badge, Carte, Erreur, Tableau, Technique } from "../composants";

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

/** Tableau de bord des soignants (service GraphQL). */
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

  const ouvertes = interventions.filter((i) => i.statut !== "CLOTUREE");

  return (
    <div className="grille">
      <Erreur message={erreur} />
      {stats && (
        <div className="stats">
          <div><b>{stats.totalPatients}</b>patients suivis</div>
          <div><b>{stats.patientsRisqueEleve}</b>à risque élevé</div>
          <div className={stats.interventionsOuvertes > 0 ? "alerte" : ""}><b>{stats.interventionsOuvertes}</b>interventions en cours</div>
          <div><b>{stats.interventionsTotal}</b>interventions au total</div>
        </div>
      )}

      <Carte titre="Interventions d'urgence" protocole="GraphQL · query interventions (actualisé toutes les 5 s)">
        <Tableau lignes={ouvertes} vide="Aucune intervention en cours."
          colonnes={[["dateCreation", "Reçue le"], ["nomPatient", "Patient"], ["niveau", "Gravité"], ["message", "Alerte"], ["actions", "Mesures prises"], ["couverture", "Assurance"], ["statut", "Statut"]]}
          actions={(i) => (
            <>
              {i.statut === "NOUVELLE" && <button className="principal" onClick={() => changerStatut(i.id, "EN_COURS")}>Prendre en charge</button>}
              <button className="discret" onClick={() => changerStatut(i.id, "CLOTUREE")}>Clôturer</button>
            </>
          )} />
      </Carte>

      <Carte titre="Patients" protocole="GraphQL · query patients(service, pathologie, niveauRisque)">
        <div className="formulaire">
          <label>Service
            <select value={filtres.service} onChange={(e) => setFiltres({ ...filtres, service: e.target.value })}>
              <option value="">Tous</option>
              {["Cardiologie", "Endocrinologie", "Pneumologie", "Neurologie", "Médecine générale"].map((s) => <option key={s}>{s}</option>)}
            </select>
          </label>
          <label>Pathologie <input value={filtres.pathologie} onChange={(e) => setFiltres({ ...filtres, pathologie: e.target.value })} placeholder="ex. Asthme" /></label>
          <label>Niveau de risque
            <select value={filtres.niveauRisque} onChange={(e) => setFiltres({ ...filtres, niveauRisque: e.target.value })}>
              <option value="">Tous</option><option value="FAIBLE">Faible</option><option value="MOYEN">Moyen</option><option value="ELEVE">Élevé</option>
            </select>
          </label>
          <button onClick={chercher}>Filtrer</button>
        </div>
        <Tableau lignes={patients} vide="Aucun patient ne correspond."
          colonnes={[["prenom", "Prénom"], ["nom", "Nom"], ["serviceHospitalier", "Service"], ["pathologie", "Pathologie"], ["niveauRisque", "Risque"]]}
          actions={(p) => <button onClick={() => ouvrir(p.id)}>Voir le dossier</button>} />
      </Carte>

      {dossier && (
        <Carte titre={`Dossier de ${dossier.prenom} ${dossier.nom}`} protocole="Une seule requête GraphQL">
          <p className="sous-titre">{dossier.pathologie} · risque <Badge valeur={dossier.niveauRisque} /></p>
          <div className="deux">
            <div>
              <h4>Dernières constantes</h4>
              <Tableau lignes={dossier.dernieresMesures} vide="Aucune mesure reçue."
                colonnes={[["timestamp", "Date"], ["frequenceCardiaque", "Pouls"], ["spo2", "SpO2 (%)"], ["tensionSystolique", "Tension"], ["temperature", "Temp. (°C)"]]} />
            </div>
            <div>
              <h4>Alertes récentes</h4>
              <Tableau lignes={dossier.alertes} vide="Aucune alerte."
                colonnes={[["timestamp", "Date"], ["niveau", "Gravité"], ["message", "Détail"]]} />
            </div>
          </div>
          <h4>Traitement en cours</h4>
          <Tableau lignes={dossier.traitements} vide="Aucun traitement."
            colonnes={[["medicament", "Médicament"], ["posologie", "Posologie"]]} />
          <Technique>
            <details><summary>Requête GraphQL utilisée</summary><pre className="code">{REQ_DOSSIER}</pre></details>
          </Technique>
        </Carte>
      )}
    </div>
  );
}
