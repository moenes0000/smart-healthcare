import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

const SERVICES = ["Cardiologie", "Endocrinologie", "Pneumologie", "Neurologie", "Médecine générale"];

/** Administration : ajouter des patients, des créneaux de médecins et des infirmiers. */
export default function Administration() {
  const [patients, setPatients] = useState<any[]>([]);
  const [creneaux, setCreneaux] = useState<any[]>([]);
  const [infirmiers, setInfirmiers] = useState<any[]>([]);
  const [erreur, setErreur] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  const [patient, setPatient] = useState({
    prenom: "", nom: "", dateNaissance: "1980-01-01", telephone: "", email: "", adresse: "",
    serviceHospitalier: "Cardiologie", pathologie: "", niveauRisque: "FAIBLE",
  });
  const [creneau, setCreneau] = useState({ medecin: "Dr ", specialite: "Médecine générale", debut: "" });
  const [infirmier, setInfirmier] = useState({ nom: "", zone: "" });

  async function charger() {
    try {
      setPatients(await rest("/api/portail/patients"));
      setCreneaux((await rest<any[]>("/api/portail/creneaux")).slice(-8).reverse());
      setInfirmiers(await rest("/api/visites/infirmiers"));
    } catch (e: any) { setErreur(e.message); }
  }
  useEffect(() => { charger(); }, []);

  async function envoyer(chemin: string, corps: object, message: string) {
    try {
      setErreur(null);
      await rest(chemin, "POST", corps);
      setInfo(message);
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  function champ(objet: any, setObjet: (o: any) => void, cle: string, titre: string, type = "text") {
    return (
      <label key={cle}>{titre}
        <input type={type} value={objet[cle]} onChange={(e) => setObjet({ ...objet, [cle]: e.target.value })} />
      </label>
    );
  }

  return (
    <div className="grille">
      <Erreur message={erreur} />
      {info && <p className="info" onClick={() => setInfo(null)}>{info}</p>}

      <Carte titre="Nouveau patient" protocole="POST /api/portail/patients">
        <div className="formulaire">
          {champ(patient, setPatient, "prenom", "Prénom")}
          {champ(patient, setPatient, "nom", "Nom")}
          {champ(patient, setPatient, "dateNaissance", "Date de naissance", "date")}
          {champ(patient, setPatient, "telephone", "Téléphone")}
          {champ(patient, setPatient, "email", "E-mail")}
          {champ(patient, setPatient, "adresse", "Ville")}
          <label>Service
            <select value={patient.serviceHospitalier} onChange={(e) => setPatient({ ...patient, serviceHospitalier: e.target.value })}>
              {SERVICES.map((s) => <option key={s}>{s}</option>)}
            </select>
          </label>
          {champ(patient, setPatient, "pathologie", "Pathologie")}
          <label>Niveau de risque
            <select value={patient.niveauRisque} onChange={(e) => setPatient({ ...patient, niveauRisque: e.target.value })}>
              <option value="FAIBLE">Faible</option><option value="MOYEN">Moyen</option><option value="ELEVE">Élevé</option>
            </select>
          </label>
          <button className="principal" onClick={() => envoyer("/api/portail/patients", patient, `${patient.prenom} ${patient.nom} a été ajouté(e).`)}>
            Ajouter le patient
          </button>
        </div>
        <Tableau lignes={patients} colonnes={[["id", "N°"], ["prenom", "Prénom"], ["nom", "Nom"], ["serviceHospitalier", "Service"], ["niveauRisque", "Risque"]]} />
      </Carte>

      <div className="deux">
        <Carte titre="Ajouter une consultation au planning" protocole="POST /api/portail/creneaux">
          <div className="formulaire">
            {champ(creneau, setCreneau, "medecin", "Médecin")}
            <label>Spécialité
              <select value={creneau.specialite} onChange={(e) => setCreneau({ ...creneau, specialite: e.target.value })}>
                {SERVICES.map((s) => <option key={s}>{s}</option>)}
              </select>
            </label>
            {champ(creneau, setCreneau, "debut", "Date et heure", "datetime-local")}
            <button className="principal" onClick={() => envoyer("/api/portail/creneaux",
              { ...creneau, debut: creneau.debut.length === 16 ? creneau.debut + ":00" : creneau.debut }, "Le créneau a été ajouté au planning.")}>
              Ajouter
            </button>
          </div>
          <p className="aide">Un nouveau médecin apparaît dans le planning dès qu'il a un créneau (date future).</p>
          <Tableau lignes={creneaux} colonnes={[["debut", "Date"], ["medecin", "Médecin"], ["specialite", "Spécialité"]]} />
        </Carte>

        <Carte titre="Ajouter un infirmier" protocole="POST /api/visites/infirmiers">
          <div className="formulaire">
            {champ(infirmier, setInfirmier, "nom", "Nom complet")}
            {champ(infirmier, setInfirmier, "zone", "Secteur")}
            <button className="principal" onClick={() => envoyer("/api/visites/infirmiers", infirmier, `${infirmier.nom} a rejoint l'équipe.`)}>Ajouter</button>
          </div>
          <Tableau lignes={infirmiers} colonnes={[["nom", "Nom"], ["zone", "Secteur"], ["actif", "Disponible"]]} />
        </Carte>
      </div>
    </div>
  );
}
