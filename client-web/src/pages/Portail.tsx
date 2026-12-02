import { useEffect, useState } from "react";
import { rest, Session } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

/** Service REST : portail patient, creneaux, rendez-vous (CRUD), prescriptions. */
export default function Portail({ session }: { session: Session }) {
  const estPatient = session.role === "PATIENT";
  const [patients, setPatients] = useState<any[]>([]);
  const [patientId, setPatientId] = useState(estPatient ? session.patientId : "P001");
  const [profil, setProfil] = useState<any>(null);
  const [creneaux, setCreneaux] = useState<any[]>([]);
  const [rdv, setRdv] = useState<any[]>([]);
  const [prescriptions, setPrescriptions] = useState<any[]>([]);
  const [motif, setMotif] = useState("Consultation de controle");
  const [erreur, setErreur] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  async function charger() {
    try {
      setErreur(null);
      if (!estPatient) setPatients(await rest("/api/portail/patients"));
      setProfil(await rest(`/api/portail/patients/${patientId}`));
      setCreneaux((await rest<any[]>("/api/portail/creneaux")).slice(0, 8));
      setRdv(await rest(`/api/portail/rendez-vous?patientId=${patientId}`));
      setPrescriptions(await rest(`/api/portail/patients/${patientId}/prescriptions`));
    } catch (e: any) {
      setErreur(e.message);
    }
  }

  useEffect(() => { charger(); }, [patientId]);

  async function reserver(creneauId: number) {
    try {
      await rest("/api/portail/rendez-vous", "POST", { patientId, creneauId, motif });
      setInfo("Rendez-vous confirme");
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  async function annuler(id: number) {
    await rest(`/api/portail/rendez-vous/${id}`, "DELETE");
    charger();
  }

  async function enregistrerProfil() {
    try {
      setProfil(await rest(`/api/portail/patients/${patientId}`, "PUT", profil));
      setInfo("Profil mis a jour");
    } catch (e: any) { setErreur(e.message); }
  }

  return (
    <div className="grille">
      <Erreur message={erreur} />
      {info && <p className="info" onClick={() => setInfo(null)}>{info}</p>}

      {!estPatient && (
        <Carte titre="Patients" protocole="GET /api/portail/patients">
          <select value={patientId} onChange={(e) => setPatientId(e.target.value)}>
            {patients.map((p) => <option key={p.id} value={p.id}>{p.id} - {p.prenom} {p.nom}</option>)}
          </select>
        </Carte>
      )}

      {profil && (
        <Carte titre={`Profil de ${profil.prenom} ${profil.nom}`} protocole="PUT /api/portail/patients/{id}">
          <div className="formulaire">
            {["telephone", "email", "adresse"].map((champ) => (
              <label key={champ}>{champ}
                <input value={profil[champ] ?? ""} onChange={(e) => setProfil({ ...profil, [champ]: e.target.value })} />
              </label>
            ))}
            <button onClick={enregistrerProfil}>Enregistrer</button>
          </div>
          <p>Service : {profil.serviceHospitalier} - Pathologie : {profil.pathologie} - Risque : {profil.niveauRisque}</p>
        </Carte>
      )}

      <Carte titre="Creneaux disponibles" protocole="GET /api/portail/creneaux">
        <label>Motif <input value={motif} onChange={(e) => setMotif(e.target.value)} /></label>
        <Tableau lignes={creneaux} colonnes={[["debut", "Date"], ["medecin", "Medecin"], ["specialite", "Specialite"]]}
          actions={(c) => <button onClick={() => reserver(c.id)}>Reserver</button>} />
      </Carte>

      <Carte titre="Mes rendez-vous" protocole="POST / DELETE /api/portail/rendez-vous">
        <Tableau lignes={rdv} colonnes={[["dateHeure", "Date"], ["medecin", "Medecin"], ["motif", "Motif"], ["statut", "Statut"], ["urgent", "Urgent"]]}
          actions={(r) => r.statut !== "ANNULE" && <button onClick={() => annuler(r.id)}>Annuler</button>} />
      </Carte>

      <Carte titre="Prescriptions / ordonnances" protocole="GET /api/portail/patients/{id}/prescriptions">
        <Tableau lignes={prescriptions} colonnes={[["date", "Date"], ["medicament", "Medicament"], ["posologie", "Posologie"], ["dureeJours", "Jours"], ["medecin", "Medecin"]]} />
      </Carte>
    </div>
  );
}
