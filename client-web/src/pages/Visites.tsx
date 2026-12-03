import { useEffect, useState } from "react";
import { rest } from "../api";
import { Badge, Carte, Erreur, Tableau } from "../composants";

/** Visites infirmières à domicile. */
export default function Visites() {
  const [visites, setVisites] = useState<any[]>([]);
  const [infirmiers, setInfirmiers] = useState<any[]>([]);
  const [patients, setPatients] = useState<any[]>([]);
  const [form, setForm] = useState({ patientId: "P002", motif: "Pansement et contrôle de la tension", dateHeure: "" });
  const [erreur, setErreur] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  async function charger() {
    try {
      setVisites(await rest("/api/visites"));
      setInfirmiers(await rest("/api/visites/infirmiers"));
      setPatients(await rest("/api/portail/patients"));
    } catch (e: any) { setErreur(e.message); }
  }
  useEffect(() => { charger(); }, []);

  const nom = (id: string) => {
    const p = patients.find((x) => x.id === id);
    return p ? `${p.prenom} ${p.nom}` : id;
  };

  async function planifier() {
    try {
      const v = await rest("/api/visites", "POST", { ...form, dateHeure: form.dateHeure || null });
      setInfo(`Visite planifiée avec ${v.infirmierNom}.`);
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  async function statut(id: number, s: string) {
    const compteRendu = s === "TERMINEE" ? prompt("Compte rendu de la visite :") ?? "" : undefined;
    await rest(`/api/visites/${id}/statut`, "PUT", { statut: s, compteRendu });
    charger();
  }

  return (
    <div className="grille">
      <Erreur message={erreur} />
      {info && <p className="info" onClick={() => setInfo(null)}>{info}</p>}

      <Carte titre="Planifier une visite" protocole="POST /api/visites (affectation automatique)">
        <div className="formulaire">
          <label>Patient
            <select value={form.patientId} onChange={(e) => setForm({ ...form, patientId: e.target.value })}>
              {patients.map((p) => <option key={p.id} value={p.id}>{p.prenom} {p.nom}</option>)}
            </select>
          </label>
          <label className="large">Motif <input value={form.motif} onChange={(e) => setForm({ ...form, motif: e.target.value })} /></label>
          <label>Date et heure <input type="datetime-local" value={form.dateHeure} onChange={(e) => setForm({ ...form, dateHeure: e.target.value })} /></label>
          <button className="principal" onClick={planifier}>Planifier</button>
        </div>
        <p className="aide">L'infirmier le moins chargé est choisi automatiquement. Sans date, la visite est prévue pour demain.</p>
      </Carte>

      <Carte titre="Visites" protocole="GET /api/visites">
        <Tableau lignes={visites.map((v) => ({ ...v, patient: nom(v.patientId) }))} vide="Aucune visite planifiée."
          colonnes={[["dateHeure", "Date"], ["patient", "Patient"], ["infirmierNom", "Infirmier"], ["motif", "Motif"], ["statut", "Statut"], ["compteRendu", "Compte rendu"]]}
          actions={(v) => (
            <>
              {v.priorite === "URGENTE" && <Badge valeur="CRITIQUE" />}
              {v.statut === "PLANIFIEE" && <button onClick={() => statut(v.id, "EN_COURS")}>Démarrer</button>}
              {v.statut === "EN_COURS" && <button className="principal" onClick={() => statut(v.id, "TERMINEE")}>Terminer</button>}
            </>
          )} />
      </Carte>

      <Carte titre="Équipe infirmière">
        <Tableau lignes={infirmiers} colonnes={[["nom", "Nom"], ["zone", "Secteur"], ["actif", "Disponible"]]} />
      </Carte>
    </div>
  );
}
