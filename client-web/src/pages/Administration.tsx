import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

/** Administration : ajouter des patients, des creneaux de medecins et des infirmiers. */
export default function Administration() {
  const [patients, setPatients] = useState<any[]>([]);
  const [creneaux, setCreneaux] = useState<any[]>([]);
  const [infirmiers, setInfirmiers] = useState<any[]>([]);
  const [erreur, setErreur] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  const [patient, setPatient] = useState({
    nom: "", prenom: "", dateNaissance: "1980-01-01", telephone: "", email: "", adresse: "",
    serviceHospitalier: "Cardiologie", pathologie: "", niveauRisque: "FAIBLE",
  });
  const [creneau, setCreneau] = useState({ medecin: "Dr. ", specialite: "Medecine generale", debut: "" });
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
      const r = await rest(chemin, "POST", corps);
      setInfo(`${message}${r?.id ? ` (id : ${r.id})` : ""}`);
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  function champ(objet: any, setObjet: (o: any) => void, cle: string, type = "text") {
    return (
      <label key={cle}>{cle}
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
          {["nom", "prenom", "telephone", "email", "adresse", "pathologie"].map((c) => champ(patient, setPatient, c))}
          {champ(patient, setPatient, "dateNaissance", "date")}
          <label>serviceHospitalier
            <select value={patient.serviceHospitalier} onChange={(e) => setPatient({ ...patient, serviceHospitalier: e.target.value })}>
              {["Cardiologie", "Pneumologie", "Endocrinologie", "Neurologie", "Medecine generale"].map((s) => <option key={s}>{s}</option>)}
            </select>
          </label>
          <label>niveauRisque
            <select value={patient.niveauRisque} onChange={(e) => setPatient({ ...patient, niveauRisque: e.target.value })}>
              <option>FAIBLE</option><option>MOYEN</option><option>ELEVE</option>
            </select>
          </label>
          <button onClick={() => envoyer("/api/portail/patients", patient, "Patient ajouté")}>Ajouter le patient</button>
        </div>
        <p className="aide">L'identifiant (P004, P005...) est généré automatiquement. Le dossier CNAM (SOAP) reste limité aux 3 patients de démonstration.</p>
        <Tableau lignes={patients} colonnes={[["id", "Id"], ["prenom", "Prénom"], ["nom", "Nom"], ["serviceHospitalier", "Service"], ["niveauRisque", "Risque"]]} />
      </Carte>

      <Carte titre="Nouveau créneau de médecin" protocole="POST /api/portail/creneaux">
        <div className="formulaire">
          {champ(creneau, setCreneau, "medecin")}
          {champ(creneau, setCreneau, "specialite")}
          {champ(creneau, setCreneau, "debut", "datetime-local")}
          <button onClick={() => envoyer("/api/portail/creneaux",
            { ...creneau, debut: creneau.debut.length === 16 ? creneau.debut + ":00" : creneau.debut }, "Créneau ajouté")}>
            Ajouter le créneau
          </button>
        </div>
        <p className="aide">Un nouveau médecin apparaît dès qu'il a un créneau. La date doit être dans le futur pour être visible et réservable.</p>
        <Tableau lignes={creneaux} colonnes={[["debut", "Date"], ["medecin", "Médecin"], ["specialite", "Spécialité"]]} />
      </Carte>

      <Carte titre="Nouvel infirmier" protocole="POST /api/visites/infirmiers">
        <div className="formulaire">
          {champ(infirmier, setInfirmier, "nom")}
          {champ(infirmier, setInfirmier, "zone")}
          <button onClick={() => envoyer("/api/visites/infirmiers", infirmier, "Infirmier ajouté")}>Ajouter l'infirmier</button>
        </div>
        <Tableau lignes={infirmiers} colonnes={[["nom", "Nom"], ["zone", "Zone"], ["actif", "Actif"]]} />
      </Carte>
    </div>
  );
}
