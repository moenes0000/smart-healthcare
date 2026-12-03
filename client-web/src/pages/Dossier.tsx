import { useState } from "react";
import { Session, soap } from "../api";
import { Carte, Erreur, Fiche, Tableau, Technique } from "../composants";

const ACTES: [string, string][] = [
  ["C", "Consultation généraliste"], ["CS", "Consultation spécialiste"], ["V", "Visite à domicile"],
  ["K", "Acte technique"], ["B", "Analyse biologique"], ["Z", "Radiologie"],
];

/** Dossier médical certifié et droits à l'assurance maladie (CNAM). */
export default function Dossier({ session }: { session: Session }) {
  const estPatient = session.role === "PATIENT";
  const [patientId, setPatientId] = useState(estPatient ? session.patientId : "P001");
  const [lettre, setLettre] = useState("C");
  const [coef, setCoef] = useState(1);
  const [lettre2, setLettre2] = useState("K");
  const [coef2, setCoef2] = useState(20);
  const [titre, setTitre] = useState("");
  const [resultat, setResultat] = useState<any>(null);
  const [xml, setXml] = useState("");
  const [erreur, setErreur] = useState<string | null>(null);

  async function appeler(operation: string, libelle: string, params: Record<string, string | number>) {
    try {
      const r = await soap(operation, params);
      setTitre(libelle);
      setXml(r.xml);
      setErreur(r.erreur);
      setResultat(r.resultat);
    } catch (e: any) {
      setErreur(e.message);
    }
  }

  const choixActe = (valeur: string, changer: (v: string) => void) => (
    <select value={valeur} onChange={(e) => changer(e.target.value)}>
      {ACTES.map(([code, nom]) => <option key={code} value={code}>{nom} ({code})</option>)}
    </select>
  );

  return (
    <div className="grille">
      <Carte titre={estPatient ? "Mon dossier et mes droits" : "Dossier patient et assurance"} protocole="SOAP · POST /ws/dossier (WSDL : /ws/dossier?wsdl)">
        <div className="formulaire">
          {!estPatient && (
            <label>Identifiant patient <input value={patientId} onChange={(e) => setPatientId(e.target.value)} /></label>
          )}
          <label>Type d'acte {choixActe(lettre, setLettre)}</label>
          <label>Coefficient <input type="number" min={1} value={coef} onChange={(e) => setCoef(+e.target.value)} /></label>
        </div>
        <div className="boutons">
          <button className="principal" onClick={() => appeler("verifierDroitsCNAM", "Droits à l'assurance maladie", { identifiantPatient: patientId, lettreCle: lettre })}>
            Vérifier les droits
          </button>
          <button onClick={() => appeler("consulterHistorique", "Historique médical", { identifiantPatient: patientId })}>
            Historique médical
          </button>
          {!estPatient && (
            <button onClick={() => appeler("emettreFeuilleDeSoins", "Feuille de soins", { identifiantPatient: patientId, lettreCle: lettre, coefficient: coef, medecin: "Dr Nadia Chebbi" })}>
              Émettre une feuille de soins
            </button>
          )}
        </div>
        <details className="comparer">
          <summary>Comparer le remboursement de deux actes</summary>
          <div className="formulaire">
            <label>Second acte {choixActe(lettre2, setLettre2)}</label>
            <label>Coefficient <input type="number" min={1} value={coef2} onChange={(e) => setCoef2(+e.target.value)} /></label>
            <button onClick={() => appeler("comparerGaranties", "Comparaison des remboursements", { identifiantPatient: patientId, lettreCle1: lettre, coefficient1: coef, lettreCle2: lettre2, coefficient2: coef2 })}>
              Comparer
            </button>
          </div>
        </details>
      </Carte>

      {(resultat || erreur) && (
        <Carte titre={titre || "Résultat"}>
          <Erreur message={erreur} />
          <Fiche objet={resultat} masquer={["identifiantPatient", "lettreCle"]} />
          {resultat?.actes && (
            <Tableau lignes={resultat.actes} vide="Aucun acte enregistré."
              colonnes={[["date", "Date"], ["numeroFeuille", "N° de feuille"], ["lettreCle", "Acte"], ["montantTotal", "Montant (DT)"], ["tauxRemboursement", "Taux (%)"], ["montantRembourse", "Remboursé (DT)"]]} />
          )}
          {resultat?.priseEnCharge1 && (
            <div className="deux">
              <div><h4>Premier acte</h4><Fiche objet={resultat.priseEnCharge1} /></div>
              <div><h4>Second acte</h4><Fiche objet={resultat.priseEnCharge2} /></div>
            </div>
          )}
        </Carte>
      )}

      <Technique>
        {xml && (
          <Carte titre="Réponse SOAP brute (XML)">
            <pre className="code">{xml.replace(/></g, ">\n<")}</pre>
          </Carte>
        )}
      </Technique>
    </div>
  );
}
