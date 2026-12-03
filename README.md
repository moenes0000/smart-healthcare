# Smart Healthcare — Plateforme d'hôpital connecté et de suivi à domicile

Projet *Service Oriented Computing* — 3ᵉ année ING GINF — 2026-2027

4 services obligatoires (SOAP, REST, GraphQL, gRPC) + 1 orchestrateur + 4 services supplémentaires,
une API Gateway (JWT) et un client web React, le tout conteneurisé avec Docker.

```
                     Client Web (React + TypeScript)  :3000
                                   │
                     API Gateway (Spring Cloud Gateway + JWT)  :8080
   ┌──────────────┬──────────────┬─┴────────────┬──────────────┬─────────────────────────┐
   │ SOAP  :8081  │ REST  :8082  │ GraphQL :8083│ gRPC :50051  │ Orchestrateur :8085     │
   │ Dossier &    │ Portail &    │ Dashboard    │ Télémétrie   │ (workflow d'urgence)    │
   │ CNAM (Java)  │ RDV (Java)   │ (Java)       │ (Python)     │ (Java)                  │
   └──────────────┴──────────────┴──────────────┴──────────────┴─────────────────────────┘
   Supplémentaires : Fiabilité :8086 (Python) • Visites infirmières :8087 (Java)
                     Post-hospitalisation :8088 (Java) • Anomalies :8089 (Python)
   PostgreSQL :5432 — une base par microservice
```

## 1. Contenu du projet

| Dossier | Rôle | Langage | Protocole | Port |
|---|---|---|---|---|
| `dossier-soap-service` | Dossier médical certifié, droits CNAM, feuilles de soins | Java / JAX-WS | SOAP | 8081 |
| `portail-rest-service` | Patients, créneaux, rendez-vous (CRUD), prescriptions | Java / Spring Boot | REST | 8082 |
| `dashboard-graphql-service` | Vue consolidée des patients, fiches d'intervention | Java / Spring for GraphQL | GraphQL | 8083 |
| `telemetrie-grpc-service` | Streaming des capteurs, NEWS2, alertes temps réel | Python / grpcio | gRPC (+ API de lecture HTTP 8084) | 50051 |
| `orchestrateur-service` | Workflow de prise en charge d'une alerte | Java / Spring Boot | REST + appels SOAP/REST/GraphQL | 8085 |
| `fiabilite-service` | Mesures aberrantes, variations brutales, capteurs hors ligne | Python / FastAPI | REST interne | 8086 |
| `visites-service` | Planification et affectation des visites infirmières | Java / Spring Boot | REST | 8087 |
| `suivi-posthospitalisation-service` | Plans de suivi après la sortie, contrôles | Java / Spring Boot | REST | 8088 |
| `anomalies-service` | Changements inhabituels dans les constantes (z-score, tendance) | Python / FastAPI | REST interne | 8089 |
| `api-gateway` | Point d'entrée unique, routage, authentification JWT, rôles | Java / Spring Cloud Gateway | HTTP | 8080 |
| `client-web` | Interface patient / médecin / infirmier / admin | TypeScript / React | REST, GraphQL, SOAP | 3000 |
| `infra/` | Script de création des bases PostgreSQL | SQL | — | 5432 |
| `docs/` | Documentation des contrats + exemples SOAP | — | — | — |
| `tests/tester-api.sh` | Script de test de toute la plateforme via la Gateway | bash + curl | — | — |

## 2. Prérequis

- **Docker Desktop** (ou Docker Engine + plugin Compose) — c'est tout ce qu'il faut pour lancer le projet.
- Pour développer sans Docker (facultatif) : Java 17+, Maven 3.9+, Python 3.11+, Node.js 20+, PostgreSQL 16.

## 3. Lancer la plateforme

```bash
cd smart-healthcare
docker compose up --build
```

Le premier lancement télécharge les images et les dépendances Maven/pip/npm : comptez **5 à 10 minutes**.
Ensuite, attendez que les logs affichent `Started ...Application` pour les services Java et
`>>> Service SOAP publie sur ...`.

Vérifier que tout tourne :

```bash
docker compose ps
```

Tous les conteneurs doivent être `running` (ou `Up`).

Ouvrir le client web : **http://localhost:3000**

| Utilisateur | Mot de passe | Accès |
|---|---|---|
| `medecin` | `medecin123` | tous les écrans |
| `infirmier` | `infirmier123` | dashboard, télémétrie, visites, suivi, analyses, portail |
| `patient` | `patient123` | son portail (P001) et son dossier SOAP uniquement |
| `admin` | `admin123` | tous les écrans |

Arrêter : `docker compose down` — tout effacer (bases comprises) : `docker compose down -v`

## 4. Données de démonstration

| Patient | Nom | Particularité |
|---|---|---|
| **P001** | Mounir Gharsalli | Cardiologie, risque ÉLEVÉ, **en suivi post-hospitalisation** (toute alerte devient CRITIQUE) |
| **P002** | Samia Ben Amor | Diabète, **APCI** → remboursement 100 % |
| **P003** | Yassine Khelifi | Asthme, **affiliation CNAM inactive** → non couvert |
| **P004** | Habiba Ouertani | Hypertension, couverte à 80 % |
| **P005** | Anis Dridi | Épilepsie, **APCI** → remboursement 100 % |

Médecins : Dr Nadia Chebbi (cardiologie), Dr Walid Zouari (médecine générale), Dr Leila Ferchichi (pneumologie).
Infirmiers : Rim Saidi, Karim Jlassi, Olfa Baccouche, Mehdi Arfaoui.

Ces données sont insérées au **premier** démarrage. Pour les recréer : `docker compose down -v` puis `docker compose up -d`.

## 5. Étapes de test (à suivre dans l'ordre)

### Étape 1 — Test automatique complet (2 minutes)

```bash
bash tests/tester-api.sh
```

Le script teste : 401 sans jeton → login JWT → REST → SOAP (dont un SOAP Fault) → GraphQL →
télémétrie → workflow de l'orchestrateur → fiche d'intervention GraphQL → services supplémentaires → 403 pour un patient.

> Sous Windows : lancez-le depuis **Git Bash** ou WSL.

### Étape 2 — Tester chaque protocole séparément

**Obtenir un jeton** (à refaire si vous redémarrez) :

```bash
TOKEN=$(curl -s -X POST localhost:8080/auth/login -H "Content-Type: application/json" \
  -d '{"username":"medecin","password":"medecin123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')
```

**REST** (portail)

```bash
curl localhost:8080/api/portail/patients -H "Authorization: Bearer $TOKEN"
curl localhost:8080/api/portail/creneaux -H "Authorization: Bearer $TOKEN"
curl -X POST localhost:8080/api/portail/rendez-vous -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"patientId":"P002","creneauId":2,"motif":"Bilan"}'
curl -X DELETE localhost:8080/api/portail/rendez-vous/1 -H "Authorization: Bearer $TOKEN"
```

Swagger UI (accès direct au service) : http://localhost:8082/swagger-ui.html

**SOAP** (dossier & CNAM)

- WSDL : http://localhost:8080/ws/dossier?wsdl
- Requête :

```bash
curl -X POST localhost:8080/ws/dossier -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: text/xml" -d @docs/soap-exemples/verifierDroitsCNAM.xml
```

- À essayer : `consulterHistorique.xml`, `emettreFeuilleDeSoins.xml`, `comparerGaranties.xml`,
  `patientInconnu.xml` (renvoie un **SOAP Fault**). Avec SoapUI : *New SOAP Project* → URL du WSDL.
- Comparer P001 (80 %), P002 (APCI : 100 %), P003 (non couvert) en changeant l'identifiant.

**GraphQL** (dashboard)

- Interface GraphiQL (accès direct) : **http://localhost:8083/graphiql** — collez par exemple :

```graphql
{
  patient(id: "P001") {
    nom prenom pathologie
    dernieresMesures(limite: 3) { timestamp frequenceCardiaque spo2 }
    alertes { niveau message }
    traitements { medicament posologie }
    interventions { niveau actions statut }
  }
  patients(service: "Cardiologie") { id nom niveauRisque }
  statistiques { totalPatients interventionsOuvertes }
}
```

Montrez qu'en retirant `dernieresMesures` de la requête, le dashboard n'appelle plus la télémétrie
(champs résolus à la demande).

**gRPC** (télémétrie) — le capteur virtuel est un script Python inclus dans le conteneur :

```bash
# Terminal 1 : centrale de surveillance (streaming serveur)
docker compose exec telemetrie-grpc-service python capteur.py --surveiller

# Terminal 2 : capteurs (streaming bidirectionnel)
docker compose exec telemetrie-grpc-service python capteur.py --patient P002 --scenario normal
docker compose exec telemetrie-grpc-service python capteur.py --patient P003 --scenario tachycardie
docker compose exec telemetrie-grpc-service python capteur.py --patient P002 --scenario critique
docker compose exec telemetrie-grpc-service python capteur.py --patient P003 --scenario aberrant
docker compose exec telemetrie-grpc-service python capteur.py --patient P001 --scenario chute
```

Options : `--nombre 20` (nombre de mesures), `--intervalle 0.5` (secondes).
Avec **grpcurl** (facultatif) : `grpcurl -plaintext -import-path telemetrie-grpc-service/proto -proto telemetrie.proto -d '{"patient_id":"P002","limite":3}' localhost:50051 telemetrie.TelemetrieService/DernieresMesures`

### Étape 3 — Le workflow d'urgence de bout en bout (scénario de soutenance)

1. Connectez-vous au client web en `medecin`, ouvrez **Dashboard médical** (il se rafraîchit toutes les 5 s).
2. Lancez la centrale : `docker compose exec telemetrie-grpc-service python capteur.py --surveiller`
3. Lancez le scénario critique :
   `docker compose exec telemetrie-grpc-service python capteur.py --patient P002 --scenario critique`
4. Observez dans le terminal du capteur :
   - mesures 1 à 5 : `[VALIDE] niveau=NORMAL`
   - mesure 6 : `[SUSPECTE] ... nouvelle mesure demandee` → le **service de fiabilité** bloque
     une urgence déclenchée par une seule valeur brutale
   - mesure 7 : `!!! [VALIDE] niveau=CRITIQUE ... ALERTE` → l'alerte est confirmée
5. Observez les logs de l'orchestrateur : `docker compose logs -f orchestrateur-service`

   ```
   [WF-xxxx] 1. Reception de l'alerte (gRPC -> REST) : SUCCES
   [WF-xxxx] 2. Verification dossier & droits CNAM (SOAP) : SUCCES - Fatma Trabelsi - Couvert CNAM 100% ...
   [WF-xxxx] 3. Verification suivi post-hospitalisation (REST) : SUCCES - Non
   [WF-xxxx] 4. Declenchement ambulance (interne) : SUCCES
   [WF-xxxx] 5. Reservation consultation d'urgence (REST) : SUCCES - RDV #...
   [WF-xxxx] 6. Publication fiche d'intervention (GraphQL) : SUCCES - Intervention #...
   ```

6. Dans le client web : la fiche apparaît dans **Dashboard médical** ; l'onglet **Télémétrie & urgences**
   montre l'alerte et les étapes du workflow ; **Portail & RDV** (patient P002) montre le RDV urgent.
7. Variante **ELEVE → visite infirmière** : `--patient P003 --scenario tachycardie` → onglet **Visites infirmières**.
   P003 n'est pas couvert par la CNAM : l'étape SOAP l'indique mais la prise en charge continue.
8. Variante **post-hospitalisation** : `--patient P001 --scenario tachycardie` → l'alerte ELEVE est
   relevée à CRITIQUE car P001 est sorti de l'hôpital il y a 3 jours.
9. **Tolérance aux pannes** : `docker compose stop dossier-soap-service`, relancez un scénario
   (attendre 60 s entre deux alertes du même type pour un même patient) : l'étape SOAP passe en ECHEC,
   le workflow continue et se termine en `TERMINE_AVEC_ERREURS`. Puis `docker compose start dossier-soap-service`.

### Étape 4 — Services supplémentaires

| Test | Commande / écran | Résultat attendu |
|---|---|---|
| Fiabilité | `capteur.py --scenario aberrant` puis onglet *Fiabilité & anomalies* | mesures INVALIDE (FC 0 ou 300, SpO2 120), compteur du capteur incrémenté |
| Capteur hors ligne | attendre 30 s sans envoyer de mesure | `enLigne = non` |
| Anomalies | `capteur.py --scenario critique --nombre 20` | analyse `CHANGEMENT_BRUTAL` sur FC et SpO2 (analyse toutes les 10 mesures valides) |
| Visites | onglet *Visites infirmières* → Planifier / Démarrer / Terminer | affectation automatique à l'infirmier le moins chargé |
| Post-hospitalisation | onglet *Post-hospitalisation* → créer un plan pour P003 | contrôles J+2, J+7, J+14 générés |

Test direct d'un service Python : http://localhost:8086/docs et http://localhost:8089/docs (Swagger FastAPI).

### Étape 5 — Sécurité (Gateway)

```bash
curl -i localhost:8080/api/portail/patients                       # 401 : pas de jeton
curl -i localhost:8080/api/portail/patients -H "Authorization: Bearer faux"   # 401
# connecté en patient : accès au portail OK, au dashboard interdit (403)
```

## 6. Lancer sans Docker (développement)

1. PostgreSQL local avec l'utilisateur `healthcare` / `healthcare`, puis : `psql -U healthcare -f infra/init-databases.sql`
2. Services Java (un terminal par service) : `cd portail-rest-service && mvn spring-boot:run`
   (idem pour `dossier-soap-service`, `dashboard-graphql-service`, `orchestrateur-service`,
   `visites-service`, `suivi-posthospitalisation-service`, `api-gateway`). Les adresses par défaut
   pointent vers `localhost`.
3. Services Python :

   ```bash
   cd telemetrie-grpc-service && pip install -r requirements.txt && sh generer_proto.sh
   DATABASE_URL=postgresql+psycopg2://healthcare:healthcare@localhost:5432/telemetrie_db python main.py
   cd fiabilite-service && pip install -r requirements.txt && uvicorn main:app --port 8086
   cd anomalies-service && pip install -r requirements.txt && uvicorn main:app --port 8089
   ```

   Sans `DATABASE_URL`, les services Python utilisent un fichier SQLite local (pratique pour tester vite).
4. Client : `cd client-web && npm install && npm run dev` → http://localhost:5173

## 7. Problèmes fréquents

| Symptôme | Solution |
|---|---|
| Un service Java redémarre en boucle au premier lancement | PostgreSQL n'était pas prêt : il redémarre tout seul (`restart: on-failure`). Attendez. |
| `port is already allocated` | Un autre programme utilise le port (souvent 5432 ou 8080) : arrêtez-le ou changez le port à gauche dans `docker-compose.yml`. |
| Le client affiche `HTTP 401` | Le jeton a expiré (4 h) : déconnexion / reconnexion. |
| Le dashboard est vide | Aucune alerte encore : lancez un scénario `critique`. |
| Pas de nouveau workflow | Un seul workflow par patient et par type d'alerte toutes les 60 s (anti-doublon) : attendez ou changez de patient. |
| Modifications du code non prises en compte | `docker compose up --build <nom-du-service>` |

## 8. Pour aller plus loin

- Remplacer les utilisateurs en dur de la Gateway par Keycloak.
- Ajouter un broker (Kafka / RabbitMQ) entre la télémétrie et l'orchestrateur.
- Ajouter un service de découverte (Eureka) et des healthchecks Actuator.
