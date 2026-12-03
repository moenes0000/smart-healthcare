import { useEffect, useState } from "react";
import { rest } from "../api";
import { Carte, Erreur, Tableau } from "../composants";

/** Suivi après hospitalisation : plans de suivi et contrôles programmés. */
export default function Suivi() {
  const [plans, setPlans] = useState<any[]>([]);
  const [patients, setPatients] = useState<any[]>([]);
  const [detail, setDetail] = useState<any>(null);
  const [retard, setRetard] = useState<any[]>([]);
  const [form, setForm] = useState({
    patientId: "P003", motifHospitalisation: "Crise d'asthme sévère", dureeJours: 14,
    fcMax: 115, spo2Min: 93, consignes: "Mesurer le souffle (débit de pointe) matin et soir",
  });
  const [erreur, setErreur] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  async function charger() {
    try {
      setPlans(await rest("/api/suivi/plans"));
      setRetard(await rest("/api/suivi/controles/en-retard"));
      setPatients(await rest("/api/portail/patients"));
    } catch (e: any) { setErreur(e.message); }
  }
  useEffect(() => { charger(); }, []);

  const nom = (id: string) => {
    const p = patients.find((x) => x.id === id);
    return p ? `${p.prenom} ${p.nom}` : id;
  };

  async function creer() {
    try {
      await rest("/api/suivi/plans", "POST", form);
      setInfo("Plan de suivi créé. Les contrôles ont été programmés automatiquement.");
      charger();
    } catch (e: any) { setErreur(e.message); }
  }

  async function ouvrir(id: number) {
    setDetail(await rest(`/api/suivi/plans/${id}`));
  }

  async function realiser(c: any) {
    const resultat = prompt("Résultat du contrôle :");
    if (resultat === null) return;
    await rest(`/api/suivi/controles/${c.id}`, "PUT", { resultat });
    ouvrir(c.planId);
    charger();
  }

  return (
    <div className="grille">
      <Erreur message={erreur} />
      {info && <p className="info" onClick={() => setInfo(null)}>{info}</p>}

      <Carte titre="Nouveau plan de suivi (sortie d'hôpital)" protocole="POST /api/suivi/plans">
        <div className="formulaire">
          <label>Patient
            <select value={form.patientId} onChange={(e) => setForm({ ...form, patientId: e.target.value })}>
              {patients.map((p) => <option key={p.id} value={p.id}>{p.prenom} {p.nom}</option>)}
            </select>
          </label>
          <label className="large">Motif d'hospitalisation
            <input value={form.motifHospitalisation} onChange={(e) => setForm({ ...form, motifHospitalisation: e.target.value })} />
          </label>
          <label>Durée (jours) <input type="number" value={form.dureeJours} onChange={(e) => setForm({ ...form, dureeJours: +e.target.value })} /></label>
          <label>Pouls maximum <input type="number" value={form.fcMax} onChange={(e) => setForm({ ...form, fcMax: +e.target.value })} /></label>
          <label>SpO2 minimum (%) <input type="number" value={form.spo2Min} onChange={(e) => setForm({ ...form, spo2Min: +e.target.value })} /></label>
          <label className="large">Consignes <input value={form.consignes} onChange={(e) => setForm({ ...form, consignes: e.target.value })} /></label>
          <button className="principal" onClick={creer}>Créer le plan</button>
        </div>
      </Carte>

      <Carte titre="Patients en suivi" protocole="GET /api/suivi/plans">
        <Tableau lignes={plans.map((p) => ({ ...p, patient: nom(p.patientId) }))} vide="Aucun plan de suivi."
          colonnes={[["patient", "Patient"], ["motifHospitalisation", "Motif"], ["dateSortie", "Sortie le"], ["dureeJours", "Durée (j)"], ["statut", "Statut"]]}
          actions={(p) => <button onClick={() => ouvrir(p.id)}>Contrôles</button>} />
      </Carte>

      {detail && (
        <Carte titre={`Contrôles de ${nom(detail.plan.patientId)}`}>
          <p className="sous-titre">{detail.plan.consignes}</p>
          <Tableau lignes={detail.controles}
            colonnes={[["datePrevue", "Prévu le"], ["type", "Contrôle"], ["statut", "Statut"], ["resultat", "Résultat"]]}
            actions={(c) => c.statut === "A_FAIRE" && <button onClick={() => realiser(c)}>Marquer comme fait</button>} />
        </Carte>
      )}

      <Carte titre="Contrôles en retard" protocole="GET /api/suivi/controles/en-retard">
        <Tableau lignes={retard.map((c) => ({ ...c, patient: nom(c.patientId) }))} vide="Aucun contrôle en retard."
          colonnes={[["patient", "Patient"], ["type", "Contrôle"], ["datePrevue", "Prévu le"]]} />
      </Carte>
    </div>
  );
}
