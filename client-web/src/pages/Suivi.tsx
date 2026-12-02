import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

/** Service supplementaire 3 : suivi post-hospitalisation. */
export default function Suivi() {
  const [plans, setPlans] = useState<any[]>([]);
  const [detail, setDetail] = useState<any>(null);
  const [retard, setRetard] = useState<any[]>([]);
  const [form, setForm] = useState({ patientId: "P003", motifHospitalisation: "Crise d'asthme severe", dureeJours: 14, fcMax: 115, spo2Min: 93, consignes: "Debit expiratoire de pointe 2 fois par jour" });
  const [erreur, setErreur] = useState<string | null>(null);

  async function charger() {
    try {
      setPlans(await rest("/api/suivi/plans"));
      setRetard(await rest("/api/suivi/controles/en-retard"));
    } catch (e: any) { setErreur(e.message); }
  }
  useEffect(() => { charger(); }, []);

  async function creer() {
    try {
      await rest("/api/suivi/plans", "POST", form);
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  async function ouvrir(id: number) {
    setDetail(await rest(`/api/suivi/plans/${id}`));
  }

  async function realiser(c: any) {
    await rest(`/api/suivi/controles/${c.id}`, "PUT", { resultat: prompt("Resultat du controle :") ?? "" });
    ouvrir(c.planId);
    charger();
  }

  return (
    <div className="grille">
      <Erreur message={erreur} />
      <Carte titre="Nouveau plan de suivi (sortie d'hopital)" protocole="POST /api/suivi/plans">
        <div className="formulaire">
          {(Object.keys(form) as (keyof typeof form)[]).map((k) => (
            <label key={k}>{k}<input value={form[k]} onChange={(e) => setForm({ ...form, [k]: typeof form[k] === "number" ? +e.target.value : e.target.value })} /></label>
          ))}
          <button onClick={creer}>Creer (controles generes automatiquement)</button>
        </div>
      </Carte>
      <Carte titre="Plans de suivi" protocole="GET /api/suivi/plans">
        <Tableau lignes={plans} colonnes={[["patientId", "Patient"], ["motifHospitalisation", "Motif"], ["dateSortie", "Sortie"], ["dureeJours", "Jours"], ["fcMax", "FC max"], ["spo2Min", "SpO2 min"], ["statut", "Statut"]]}
          actions={(p) => <button onClick={() => ouvrir(p.id)}>Controles</button>} />
      </Carte>
      {detail && (
        <Carte titre={`Controles du plan #${detail.plan.id} (${detail.plan.patientId})`}>
          <p>{detail.plan.consignes}</p>
          <Tableau lignes={detail.controles} colonnes={[["datePrevue", "Date prevue"], ["type", "Type"], ["statut", "Statut"], ["resultat", "Resultat"]]}
            actions={(c) => c.statut === "A_FAIRE" && <button onClick={() => realiser(c)}>Marquer fait</button>} />
        </Carte>
      )}
      <Carte titre="Controles en retard" protocole="GET /api/suivi/controles/en-retard">
        <Tableau lignes={retard} colonnes={[["patientId", "Patient"], ["type", "Type"], ["datePrevue", "Prevu le"]]} />
      </Carte>
    </div>
  );
}
