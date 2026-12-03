import { FormEvent, useState } from "react";
import { getSession, login, Session, setSession } from "./api";
import { ModeTechnique } from "./composants";
import Portail from "./pages/Portail";
import Dossier from "./pages/Dossier";
import Dashboard from "./pages/Dashboard";
import Telemetrie from "./pages/Telemetrie";
import Visites from "./pages/Visites";
import Suivi from "./pages/Suivi";
import Analyses from "./pages/Analyses";
import Administration from "./pages/Administration";

type Onglet = { id: string; titre: string; titrePatient?: string; proto: string; roles: string[] };

const ONGLETS: Onglet[] = [
  { id: "dashboard", titre: "Tableau de bord", proto: "GraphQL", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "portail", titre: "Patients & rendez-vous", titrePatient: "Mes rendez-vous", proto: "REST", roles: ["PATIENT", "MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "dossier", titre: "Dossiers & assurance", titrePatient: "Mon dossier", proto: "SOAP", roles: ["PATIENT", "MEDECIN", "ADMIN"] },
  { id: "telemetrie", titre: "Surveillance à distance", proto: "gRPC", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "visites", titre: "Visites à domicile", proto: "REST", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "suivi", titre: "Suivi après hospitalisation", proto: "REST", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "analyses", titre: "Qualité des mesures", proto: "Python", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "admin", titre: "Administration", proto: "REST", roles: ["MEDECIN", "ADMIN"] },
];

const ROLES: Record<string, string> = { PATIENT: "Patient", MEDECIN: "Médecin", INFIRMIER: "Infirmier", ADMIN: "Administrateur" };

function lireModeTechnique() {
  try { return sessionStorage.getItem("technique") === "1"; } catch { return false; }
}

export default function App() {
  const [session, setS] = useState<Session | null>(getSession());
  const [onglet, setOnglet] = useState<string | null>(null);
  const [technique, setTechnique] = useState(lireModeTechnique());

  if (!session) return <Connexion onConnecte={(s) => { setSession(s); setS(s); }} />;

  const estPatient = session.role === "PATIENT";
  const visibles = ONGLETS.filter((o) => o.roles.includes(session.role));
  const actif = onglet && visibles.some((o) => o.id === onglet) ? onglet : visibles[0].id;

  function basculerTechnique() {
    const v = !technique;
    setTechnique(v);
    try { sessionStorage.setItem("technique", v ? "1" : "0"); } catch { /* stockage indisponible */ }
  }

  return (
    <ModeTechnique.Provider value={technique}>
      <div className="app">
        <header>
          <div className="marque">
            <span className="logo">+</span>
            <div>
              <h1>Smart Healthcare</h1>
              <small>Hôpital connecté &amp; suivi à domicile</small>
            </div>
          </div>
          <div className="utilisateur">
            {!estPatient && (
              <label className="interrupteur" title="Afficher les protocoles et les échanges techniques">
                <input type="checkbox" checked={technique} onChange={basculerTechnique} />
                Détails techniques
              </label>
            )}
            <span className="qui">{session.username} · {ROLES[session.role] ?? session.role}</span>
            <button onClick={() => { setSession(null); setS(null); }}>Se déconnecter</button>
          </div>
        </header>
        <nav>
          {visibles.map((o) => (
            <button key={o.id} className={o.id === actif ? "actif" : ""} onClick={() => setOnglet(o.id)}>
              {estPatient && o.titrePatient ? o.titrePatient : o.titre}
              {technique && <small>{o.proto}</small>}
            </button>
          ))}
        </nav>
        <main>
          {actif === "portail" && <Portail session={session} />}
          {actif === "dossier" && <Dossier session={session} />}
          {actif === "dashboard" && <Dashboard />}
          {actif === "telemetrie" && <Telemetrie />}
          {actif === "visites" && <Visites />}
          {actif === "suivi" && <Suivi />}
          {actif === "analyses" && <Analyses />}
          {actif === "admin" && <Administration />}
        </main>
      </div>
    </ModeTechnique.Provider>
  );
}

function Connexion({ onConnecte }: { onConnecte: (s: Session) => void }) {
  const [username, setU] = useState("");
  const [password, setP] = useState("");
  const [erreur, setErreur] = useState<string | null>(null);

  async function valider(u = username, p = password) {
    try {
      onConnecte(await login(u, p));
    } catch {
      setErreur("Identifiant ou mot de passe incorrect.");
    }
  }

  function soumettre(e: FormEvent) {
    e.preventDefault();
    valider();
  }

  return (
    <div className="page-connexion">
      <form className="connexion" onSubmit={soumettre}>
        <span className="logo grand">+</span>
        <h1>Smart Healthcare</h1>
        <p>Votre suivi médical, à l'hôpital comme à la maison.</p>
        <input value={username} onChange={(e) => setU(e.target.value)} placeholder="Identifiant" autoFocus />
        <input value={password} onChange={(e) => setP(e.target.value)} placeholder="Mot de passe" type="password" />
        <button type="submit">Se connecter</button>
        {erreur && <p className="erreur">{erreur}</p>}
        <p className="aide">Accès rapide (démonstration)</p>
        <div className="comptes">
          {[["medecin", "Médecin"], ["infirmier", "Infirmier"], ["patient", "Patient"], ["admin", "Admin"]].map(([u, t]) => (
            <button type="button" key={u} onClick={() => valider(u, `${u}123`)}>{t}</button>
          ))}
        </div>
      </form>
    </div>
  );
}
