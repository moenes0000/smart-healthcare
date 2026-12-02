import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

/** Service supplementaire 2 : visites infirmieres a domicile. */
export default function Visites() {
  const [visites, setVisites] = useState<any[]>([]);
  const [infirmiers, setInfirmiers] = useState<any[]>([]);
  const [form, setForm] = useState({ patientId: "P002", motif: "Pansement et controle tension", dateHeure: "" });
  const [erreur, setErreur] = useState<string | null>(null);

  async function charger() {
    try {
      setVisites(await rest("/api/visites"));
      setInfirmiers(await rest("/api/visites/infirmiers"));
    } catch (e: any) { setErreur(e.message); }
  }
  useEffect(() => { charger(); }, []);

  async function planifier() {
    try {
      await rest("/api/visites", "POST", { ...form, dateHeure: form.dateHeure || null });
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
      <Carte titre="Planifier une visite" protocole="POST /api/visites (affectation automatique)">
        <div className="formulaire">
          <label>Patient <input value={form.patientId} onChange={(e) => setForm({ ...form, patientId: e.target.value })} /></label>
          <label>Motif <input value={form.motif} onChange={(e) => setForm({ ...form, motif: e.target.value })} /></label>
          <label>Date <input type="datetime-local" value={form.dateHeure} onChange={(e) => setForm({ ...form, dateHeure: e.target.value })} /></label>
          <button onClick={planifier}>Planifier</button>
        </div>
      </Carte>
      <Carte titre="Visites" protocole="GET /api/visites">
        <Tableau lignes={visites} colonnes={[["dateHeure", "Date"], ["patientId", "Patient"], ["infirmierNom", "Infirmier"], ["motif", "Motif"], ["priorite", "Priorite"], ["statut", "Statut"], ["compteRendu", "Compte rendu"]]}
          actions={(v) => (
            <>
              {v.statut === "PLANIFIEE" && <button onClick={() => statut(v.id, "EN_COURS")}>Demarrer</button>}
              {v.statut === "EN_COURS" && <button onClick={() => statut(v.id, "TERMINEE")}>Terminer</button>}
            </>
          )} />
      </Carte>
      <Carte titre="Infirmiers">
        <Tableau lignes={infirmiers} colonnes={[["nom", "Nom"], ["zone", "Zone"], ["actif", "Actif"]]} />
      </Carte>
    </div>
  );
}
