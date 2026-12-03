// =====================================================================
//  Acces aux services : TOUT passe par l'API Gateway (port 8080)
// =====================================================================
export const GATEWAY: string = import.meta.env.VITE_GATEWAY_URL ?? "http://localhost:8080";

export type Session = { token: string; username: string; role: string; patientId: string };

let session: Session | null = null;
try {
  const brut = sessionStorage.getItem("session");
  if (brut) session = JSON.parse(brut);
} catch {
  session = null;
}

export function getSession() {
  return session;
}

export function setSession(s: Session | null) {
  session = s;
  try {
    if (s) sessionStorage.setItem("session", JSON.stringify(s));
    else sessionStorage.removeItem("session");
  } catch {
    /* stockage indisponible : la session reste en memoire */
  }
}

export async function login(username: string, password: string): Promise<Session> {
  const r = await fetch(`${GATEWAY}/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  if (!r.ok) throw new Error("Identifiants invalides");
  return r.json();
}

function entetes(extra: Record<string, string> = {}): Record<string, string> {
  return { ...extra, ...(session ? { Authorization: `Bearer ${session.token}` } : {}) };
}

/** Message lisible pour l'utilisateur (le détail technique reste entre parenthèses). */
function messageErreur(statut: number, appel: string): string {
  const textes: Record<number, string> = {
    400: "les informations saisies sont incomplètes",
    401: "votre session a expiré, reconnectez-vous",
    403: "vous n'avez pas accès à cette fonction",
    404: "élément introuvable",
    409: "ce créneau vient d'être réservé",
  };
  const texte = textes[statut] ?? (statut >= 500 ? "le service est momentanément indisponible, réessayez dans quelques secondes" : "erreur inattendue");
  return `${texte} (${appel}, code ${statut})`;
}

// ---------------------------------------------------------------- REST
export async function rest<T = any>(chemin: string, methode = "GET", corps?: unknown): Promise<T> {
  const r = await fetch(`${GATEWAY}${chemin}`, {
    method: methode,
    headers: entetes(corps !== undefined ? { "Content-Type": "application/json" } : {}),
    body: corps !== undefined ? JSON.stringify(corps) : undefined,
  });
  if (!r.ok) throw new Error(messageErreur(r.status, `${methode} ${chemin}`));
  const texte = await r.text();
  return texte ? JSON.parse(texte) : (null as T);
}

// ---------------------------------------------------------------- GraphQL
export async function graphql<T = any>(query: string, variables: Record<string, unknown> = {}): Promise<T> {
  const r = await fetch(`${GATEWAY}/graphql`, {
    method: "POST",
    headers: entetes({ "Content-Type": "application/json" }),
    body: JSON.stringify({ query, variables }),
  });
  if (!r.ok) throw new Error(messageErreur(r.status, "GraphQL"));
  const json = await r.json();
  if (json.errors) throw new Error(json.errors.map((e: any) => e.message).join(", "));
  return json.data;
}

// ---------------------------------------------------------------- SOAP
const NS = "http://smarthealth.tn/dossier";

/** Appelle une operation SOAP et renvoie { xml, resultat } (resultat = objet JS lu dans la reponse). */
export async function soap(operation: string, params: Record<string, string | number>) {
  const corps = Object.entries(params)
    .map(([k, v]) => `<${k}>${String(v).replace(/[<&>]/g, "")}</${k}>`)
    .join("");
  const enveloppe =
    `<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:dos="${NS}">` +
    `<soapenv:Header/><soapenv:Body><dos:${operation}>${corps}</dos:${operation}></soapenv:Body></soapenv:Envelope>`;

  const r = await fetch(`${GATEWAY}/ws/dossier`, {
    method: "POST",
    headers: entetes({ "Content-Type": "text/xml; charset=utf-8", SOAPAction: '""' }),
    body: enveloppe,
  });
  const xml = await r.text();
  const doc = new DOMParser().parseFromString(xml, "text/xml");
  const fault = doc.getElementsByTagNameNS("*", "Fault")[0];
  if (fault) {
    const msg = fault.getElementsByTagName("faultstring")[0]?.textContent ?? "SOAP Fault";
    return { xml, erreur: msg, resultat: null };
  }
  const reponse = doc.getElementsByTagNameNS(NS, `${operation}Response`)[0];
  const racine = reponse?.firstElementChild;
  return { xml, erreur: null, resultat: racine ? elementVersObjet(racine) : null };
}

function elementVersObjet(el: Element): any {
  const enfants = Array.from(el.children);
  if (enfants.length === 0) return el.textContent;
  const obj: Record<string, any> = {};
  for (const e of enfants) {
    const v = elementVersObjet(e);
    if (e.localName === "actes") (obj.actes ??= []).push(v);
    else obj[e.localName] = v;
  }
  return obj;
}
