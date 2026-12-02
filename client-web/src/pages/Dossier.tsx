import { useState } from "react";
import { Session, soap } from "../api";
import { Carte, Erreur, Fiche, Tableau } from "../composants";

const LETTRES = ["C", "CS", "V", "K", "B", "Z"];

/** Service SOAP : dossier certifie et assurance CNAM. Le XML echange est affiche. */
export default function Dossier({ session }: { session: Session }) {
  const [patientId, setPatientId] = useState(session.role === "PATIENT" ? session.patientId : "P001");
  const [lettre, setLettre] = useState("C");
  const [coef, setCoef] = useState(1);
  const [lettre2, setLettre2] = useState("K");
  const [coef2, setCoef2] = useState(20);
  const [resultat, setResultat] = useState<any>(null);
  const [xml, setXml] = useState("");
  const [erreur, setErreur] = useState<string | null>(null);

  async function appeler(operation: string, params: Record<string, string | number>) {
    try {
      const r = await soap(operation, params);
      setXml(r.xml);
      setErreur(r.erreur);
      setResultat(r.resultat);
    } catch (e: any) {
      setErreur(e.message);
    }
  }

  return (
    <div className="grille">
      <Carte titre="Operations SOAP" protocole="POST /ws/dossier (WSDL : /ws/dossier?wsdl)">
        <div className="formulaire">
          <label>Patient <input value={patientId} disabled={session.role === "PATIENT"} onChange={(e) => setPatientId(e.target.value)} /></label>
          <label>Lettre-cle
            <select value={lettre} onChange={(e) => setLettre(e.target.value)}>{LETTRES.map((l) => <option key={l}>{l}</option>)}</select>
          </label>
          <label>Coefficient <input type="number" value={coef} onChange={(e) => setCoef(+e.target.value)} /></label>
        </div>
        <div className="boutons">
          <button onClick={() => appeler("verifierDroitsCNAM", { identifiantPatient: patientId, lettreCle: lettre })}>verifierDroitsCNAM</button>
          <button onClick={() => appeler("consulterHistorique", { identifiantPatient: patientId })}>consulterHistorique</button>
          {session.role !== "PATIENT" && (
            <button onClick={() => appeler("emettreFeuilleDeSoins", { identifiantPatient: patientId, lettreCle: lettre, coefficient: coef, medecin: "Dr. Karray" })}>
              emettreFeuilleDeSoins
            </button>
          )}
        </div>
        <div className="formulaire">
          <label>Comparer avec
            <select value={lettre2} onChange={(e) => setLettre2(e.target.value)}>{LETTRES.map((l) => <option key={l}>{l}</option>)}</select>
          </label>
          <label>Coefficient <input type="number" value={coef2} onChange={(e) => setCoef2(+e.target.value)} /></label>
          <button onClick={() => appeler("comparerGaranties", { identifiantPatient: patientId, lettreCle1: lettre, coefficient1: coef, lettreCle2: lettre2, coefficient2: coef2 })}>
            comparerGaranties
          </button>
        </div>
      </Carte>

      <Carte titre="Resultat">
        <Erreur message={erreur} />
        <Fiche objet={resultat} />
        {resultat?.actes && (
          <Tableau lignes={resultat.actes} colonnes={[["date", "Date"], ["numeroFeuille", "Feuille"], ["lettreCle", "Acte"], ["coefficient", "Coef"], ["montantTotal", "Montant"], ["tauxRemboursement", "Taux %"], ["montantRembourse", "Rembourse"]]} />
        )}
        {resultat?.priseEnCharge1 && (
          <div className="deux">
            <div><h4>Prise en charge 1</h4><Fiche objet={resultat.priseEnCharge1} /></div>
            <div><h4>Prise en charge 2</h4><Fiche objet={resultat.priseEnCharge2} /></div>
          </div>
        )}
      </Carte>

      {xml && (
        <Carte titre="Reponse XML brute (SOAP)">
          <pre className="code">{xml.replace(/></g, ">\n<")}</pre>
        </Carte>
      )}
    </div>
  );
}
