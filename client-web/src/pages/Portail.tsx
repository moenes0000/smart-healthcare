import { useEffect, useState } from "react";
import { rest, Session } from "../api";
import { Badge, Carte, Erreur, Tableau } from "../composants";

/** Portail patient : profil, créneaux, rendez-vous et ordonnances. */
export default function Portail({ session }: { session: Session }) {
  const estPatient = session.role === "PATIENT";
  const [patients, setPatients] = useState<any[]>([]);
  const [patientId, setPatientId] = useState(estPatient ? session.patientId : "P001");
  const [profil, setProfil] = useState<any>(null);
  const [creneaux, setCreneaux] = useState<any[]>([]);
  const [rdv, setRdv] = useState<any[]>([]);
  const [prescriptions, setPrescriptions] = useState<any[]>([]);
  const [motif, setMotif] = useState("Consultation de contrôle");
  const [erreur, setErreur] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  async function charger() {
    try {
      setErreur(null);
      if (!estPatient) setPatients(await rest("/api/portail/patients"));
      setProfil(await rest(`/api/portail/patients/${patientId}`));
      setCreneaux((await rest<any[]>("/api/portail/creneaux")).slice(0, 10));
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
      setInfo("Le rendez-vous est confirmé.");
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  async function annuler(id: number) {
    if (!confirm("Annuler ce rendez-vous ?")) return;
    await rest(`/api/portail/rendez-vous/${id}`, "DELETE");
    setInfo("Le rendez-vous a été annulé.");
    charger();
  }

  async function enregistrerProfil() {
    try {
      setProfil(await rest(`/api/portail/patients/${patientId}`, "PUT", profil));
      setInfo("Les coordonnées ont été mises à jour.");
    } catch (e: any) { setErreur(e.message); }
  }

  const champs: [string, string][] = [["telephone", "Téléphone"], ["email", "E-mail"], ["adresse", "Ville / adresse"]];

  return (
    <div className="grille">
      <Erreur message={erreur} />
      {info && <p className="info" onClick={() => setInfo(null)}>{info}</p>}

      {!estPatient && (
        <div className="selecteur">
          <label>Patient
            <select value={patientId} onChange={(e) => setPatientId(e.target.value)}>
              {patients.map((p) => <option key={p.id} value={p.id}>{p.prenom} {p.nom} ({p.id})</option>)}
            </select>
          </label>
        </div>
      )}

      {profil && (
        <Carte titre={estPatient ? "Mes coordonnées" : `${profil.prenom} ${profil.nom}`} protocole="PUT /api/portail/patients/{id}">
          <p className="sous-titre">
            {profil.serviceHospitalier} · {profil.pathologie} · niveau de risque <Badge valeur={profil.niveauRisque} />
          </p>
          <div className="formulaire">
            {champs.map(([cle, titre]) => (
              <label key={cle}>{titre}
                <input value={profil[cle] ?? ""} onChange={(e) => setProfil({ ...profil, [cle]: e.target.value })} />
              </label>
            ))}
            <button className="principal" onClick={enregistrerProfil}>Enregistrer</button>
          </div>
        </Carte>
      )}

      <div className="deux">
        <Carte titre="Prendre un rendez-vous" protocole="GET /api/portail/creneaux">
          <label className="ligne">Motif de la consultation
            <input value={motif} onChange={(e) => setMotif(e.target.value)} />
          </label>
          <Tableau lignes={creneaux} vide="Aucun créneau disponible."
            colonnes={[["debut", "Date et heure"], ["medecin", "Médecin"], ["specialite", "Spécialité"]]}
            actions={(c) => <button onClick={() => reserver(c.id)}>Réserver</button>} />
        </Carte>

        <Carte titre={estPatient ? "Mes rendez-vous" : "Rendez-vous"} protocole="POST / DELETE /api/portail/rendez-vous">
          <Tableau lignes={rdv} vide="Aucun rendez-vous."
            colonnes={[["dateHeure", "Date"], ["medecin", "Médecin"], ["motif", "Motif"], ["statut", "Statut"]]}
            actions={(r) => (
              <>
                {r.urgent && <span className="badge b-critique">Urgent</span>}
                {r.statut !== "ANNULE" && <button className="discret" onClick={() => annuler(r.id)}>Annuler</button>}
              </>
            )} />
        </Carte>
      </div>

      <Carte titre={estPatient ? "Mes ordonnances" : "Ordonnances"} protocole="GET /api/portail/patients/{id}/prescriptions">
        <Tableau lignes={prescriptions} vide="Aucune ordonnance."
          colonnes={[["date", "Date"], ["medicament", "Médicament"], ["posologie", "Posologie"], ["dureeJours", "Durée (jours)"], ["medecin", "Prescrit par"]]} />
      </Carte>
    </div>
  );
}
