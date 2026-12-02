import { ReactNode } from "react";

/** Tableau generique : colonnes = [cle, titre]. */
export function Tableau({ lignes, colonnes, actions }: {
  lignes: any[];
  colonnes: [string, string][];
  actions?: (ligne: any) => ReactNode;
}) {
  if (!lignes || lignes.length === 0) return <p className="vide">Aucune donnee.</p>;
  return (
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
            {colonnes.map(([cle]) => <td key={cle}>{formater(l[cle])}</td>)}
            {actions && <td className="actions">{actions(l)}</td>}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

export function formater(v: any): string {
  if (v === null || v === undefined || v === "") return "-";
  if (typeof v === "boolean") return v ? "oui" : "non";
  if (typeof v === "number") return Number.isInteger(v) ? String(v) : v.toFixed(1);
  if (typeof v === "string" && /^\d{4}-\d{2}-\d{2}T/.test(v)) return v.replace("T", " ").slice(0, 16);
  return String(v);
}

export function Fiche({ objet }: { objet: Record<string, any> | null }) {
  if (!objet) return null;
  return (
    <dl className="fiche">
      {Object.entries(objet).filter(([, v]) => typeof v !== "object" || v === null).map(([k, v]) => (
        <div key={k}><dt>{k}</dt><dd>{formater(v)}</dd></div>
      ))}
    </dl>
  );
}

export function Badge({ valeur }: { valeur: string }) {
  return <span className={`badge b-${(valeur ?? "").toLowerCase()}`}>{valeur}</span>;
}

export function Erreur({ message }: { message: string | null }) {
  return message ? <p className="erreur">{message}</p> : null;
}

export function Carte({ titre, protocole, children }: { titre: string; protocole?: string; children: ReactNode }) {
  return (
    <section className="carte">
      <h3>{titre} {protocole && <span className="proto">{protocole}</span>}</h3>
      {children}
    </section>
  );
}
