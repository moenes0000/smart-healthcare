import { useState } from "react";
import { getSession, login, Session, setSession } from "./api";
import Portail from "./pages/Portail";
import Dossier from "./pages/Dossier";
import Dashboard from "./pages/Dashboard";
import Telemetrie from "./pages/Telemetrie";
import Visites from "./pages/Visites";
import Suivi from "./pages/Suivi";
import Analyses from "./pages/Analyses";
import Administration from "./pages/Administration";

const ONGLETS = [
  { id: "portail", titre: "Portail & RDV", proto: "REST", roles: ["PATIENT", "MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "dossier", titre: "Dossier & CNAM", proto: "SOAP", roles: ["PATIENT", "MEDECIN", "ADMIN"] },
  { id: "dashboard", titre: "Dashboard medical", proto: "GraphQL", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "telemetrie", titre: "Telemetrie & urgences", proto: "gRPC", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "visites", titre: "Visites infirmieres", proto: "REST", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "suivi", titre: "Post-hospitalisation", proto: "REST", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "analyses", titre: "Fiabilite & anomalies", proto: "Python", roles: ["MEDECIN", "INFIRMIER", "ADMIN"] },
  { id: "admin", titre: "Administration", proto: "REST", roles: ["MEDECIN", "ADMIN"] },
];

export default function App() {
  const [session, setS] = useState<Session | null>(getSession());
  const [onglet, setOnglet] = useState<string | null>(null);

  if (!session) return <Connexion onConnecte={(s) => { setSession(s); setS(s); }} />;

  const visibles = ONGLETS.filter((o) => o.roles.includes(session.role));
  const actif = onglet && visibles.some((o) => o.id === onglet) ? onglet : visibles[0].id;

  return (
    <div className="app">
      <header>
        <h1>Smart Healthcare</h1>
        <nav>
          {visibles.map((o) => (
            <button key={o.id} className={o.id === actif ? "actif" : ""} onClick={() => setOnglet(o.id)}>
              {o.titre} <small>{o.proto}</small>
            </button>
          ))}
        </nav>
        <div className="utilisateur">
          {session.username} ({session.role})
          <button onClick={() => { setSession(null); setS(null); }}>Deconnexion</button>
        </div>
      </header>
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
  );
}

function Connexion({ onConnecte }: { onConnecte: (s: Session) => void }) {
  const [username, setU] = useState("medecin");
  const [password, setP] = useState("medecin123");
  const [erreur, setErreur] = useState<string | null>(null);

  async function valider(u = username, p = password) {
    try {
      onConnecte(await login(u, p));
    } catch (e: any) {
      setErreur(e.message);
    }
  }

  return (
    <div className="connexion">
      <h1>Smart Healthcare</h1>
      <p>Plateforme d'hopital connecte et de suivi a domicile</p>
      <input value={username} onChange={(e) => setU(e.target.value)} placeholder="utilisateur" />
      <input value={password} onChange={(e) => setP(e.target.value)} placeholder="mot de passe" type="password" />
      <button onClick={() => valider()}>Se connecter</button>
      {erreur && <p className="erreur">{erreur}</p>}
      <p className="aide">Comptes de demo :</p>
      <div className="comptes">
        {["medecin", "infirmier", "patient", "admin"].map((u) => (
          <button key={u} onClick={() => valider(u, `${u}123`)}>{u}</button>
        ))}
      </div>
    </div>
  );
}
