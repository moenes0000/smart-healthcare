import { createContext, ReactNode, useContext } from "react";

/**
 * Mode « détails techniques » : quand il est désactivé (par défaut), l'utilisateur ne voit
 * aucun détail technique (protocoles, adresses d'API, XML...). On l'active pour la démonstration.
 */
export const ModeTechnique = createContext(false);

export function useModeTechnique() {
  return useContext(ModeTechnique);
}

/** Noms lisibles pour les champs renvoyés par les services. */
const LIBELLES: Record<string, string> = {
  identifiantPatient: "Patient", nomComplet: "Nom", codeVignetteCNAM: "N° d'affiliation CNAM",
  filiere: "Filière", couvert: "Droits ouverts", apci: "Maladie chronique (APCI)", lettreCle: "Acte",
  tauxRemboursement: "Taux de remboursement (%)", message: "Message", numeroFeuille: "N° de feuille",
  coefficient: "Coefficient", medecin: "Médecin", montantTotal: "Montant (DT)",
  montantRembourse: "Remboursé (DT)", ticketModerateur: "Reste à charge (DT)", dateEmission: "Date",
  certification: "Certification", nom: "Nom", prenom: "Prénom", dateNaissance: "Date de naissance",
  groupeSanguin: "Groupe sanguin", antecedents: "Antécédents", resteACharge: "Reste à charge (DT)",
  plusAvantageuse: "Option la plus avantageuse",
};

/** Tableau générique : colonnes = [clé, titre]. */
export function Tableau({ lignes, colonnes, actions, vide = "Aucun élément pour le moment." }: {
  lignes: any[];
  colonnes: [string, string][];
  actions?: (ligne: any) => ReactNode;
  vide?: string;
}) {
  if (!lignes || lignes.length === 0) return <p className="vide">{vide}</p>;
  return (
    <div className="tableau">
      <table>
        <thead>
          <tr>
            {colonnes.map(([, titre]) => <th key={titre}>{titre}</th>)}
            {actions && <th></th>}
          </tr>
        </thead>
        <tbody>
          {lignes.map((l, i) => (
            <tr key={l.id ?? i}>
              {colonnes.map(([cle]) => <td key={cle}>{formater(l[cle], cle)}</td>)}
              {actions && <td className="actions">{actions(l)}</td>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const NIVEAUX = ["NORMAL", "MODERE", "MOYEN", "FAIBLE", "ELEVE", "CRITIQUE"];
const STATUTS: Record<string, string> = {
  CONFIRME: "Confirmé", ANNULE: "Annulé", TERMINE: "Terminé", PLANIFIEE: "Planifiée", EN_COURS: "En cours",
  TERMINEE: "Terminée", ANNULEE: "Annulée", NOUVELLE: "Nouvelle", CLOTUREE: "Clôturée", A_FAIRE: "À faire",
  FAIT: "Fait", ACTIF: "Actif", VALIDE: "Valide", SUSPECTE: "Suspecte", INVALIDE: "Invalide",
  SUCCES: "Réussie", ECHEC: "Échec", TERMINE_AVEC_ERREURS: "Terminé avec incidents", URGENTE: "Urgente",
  NORMALE: "Normale", MODERE: "Modéré", ELEVE: "Élevé", CRITIQUE: "Critique", FAIBLE: "Faible", MOYEN: "Moyen",
};

export function formater(v: any, cle = ""): ReactNode {
  if (v === null || v === undefined || v === "") return "—";
  if (typeof v === "boolean") return v ? "Oui" : "Non";
  if (typeof v === "number") return Number.isInteger(v) ? String(v) : v.toFixed(1);
  if (typeof v === "string" && /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/.test(v)) {
    const d = new Date(v);
    return isNaN(d.getTime()) ? v : d.toLocaleString("fr-FR", { dateStyle: "short", timeStyle: "short" });
  }
  if (typeof v === "string" && /^\d{4}-\d{2}-\d{2}$/.test(v)) {
    const [a, m, j] = v.split("-");
    return `${j}/${m}/${a}`;
  }
  if (typeof v === "string" && (cle === "niveau" || cle === "niveauRisque") && NIVEAUX.includes(v)) {
    return <Badge valeur={v} />;
  }
  if (typeof v === "string" && STATUTS[v]) return STATUTS[v];
  return String(v);
}

export function Fiche({ objet, masquer = [] }: { objet: Record<string, any> | null; masquer?: string[] }) {
  if (!objet) return null;
  return (
    <dl className="fiche">
      {Object.entries(objet)
        .filter(([k, v]) => (typeof v !== "object" || v === null) && !masquer.includes(k))
        .map(([k, v]) => (
          <div key={k}><dt>{LIBELLES[k] ?? k}</dt><dd>{formater(v, k)}</dd></div>
        ))}
    </dl>
  );
}

export function Badge({ valeur }: { valeur: string }) {
  return <span className={`badge b-${(valeur ?? "").toLowerCase()}`}>{STATUTS[valeur] ?? valeur}</span>;
}

export function Erreur({ message }: { message: string | null }) {
  return message ? <p className="erreur">Une erreur est survenue : {message}</p> : null;
}

/** Bloc de contenu. Le détail technique (protocole, adresse d'API) n'est affiché qu'en mode technique. */
export function Carte({ titre, protocole, children }: { titre: string; protocole?: string; children: ReactNode }) {
  const technique = useModeTechnique();
  return (
    <section className="carte">
      <h3>{titre} {technique && protocole && <span className="proto">{protocole}</span>}</h3>
      {children}
    </section>
  );
}

/** Contenu réservé au mode technique. */
export function Technique({ children }: { children: ReactNode }) {
  return useModeTechnique() ? <>{children}</> : null;
}
