# Documentation technique des contrats

| Service | Protocole | Contrat | Ou le trouver |
|---|---|---|---|
| Dossier medical & CNAM | SOAP | **WSDL** | genere automatiquement : http://localhost:8081/ws/dossier?wsdl (aussi via la gateway : http://localhost:8080/ws/dossier?wsdl) |
| Portail patient & RDV | REST | **OpenAPI 3** | JSON : http://localhost:8082/v3/api-docs — Swagger UI : http://localhost:8082/swagger-ui.html |
| Dashboard medical | GraphQL | **SDL** | `dashboard-graphql-service/src/main/resources/graphql/schema.graphqls` — en ligne : http://localhost:8083/graphql/schema — GraphiQL : http://localhost:8083/graphiql |
| Telemetrie | gRPC | **.proto** | `telemetrie-grpc-service/proto/telemetrie.proto` |
| Orchestrateur | REST | OpenAPI 3 | http://localhost:8085/swagger-ui.html |
| Visites infirmieres | REST | OpenAPI 3 | http://localhost:8087/swagger-ui.html |
| Suivi post-hospitalisation | REST | OpenAPI 3 | http://localhost:8088/swagger-ui.html |
| Fiabilite des donnees | REST (FastAPI) | OpenAPI 3 | http://localhost:8086/docs |
| Anomalies comportementales | REST (FastAPI) | OpenAPI 3 | http://localhost:8089/docs |
| Telemetrie (API de lecture) | REST (FastAPI) | OpenAPI 3 | http://localhost:8084/docs |

## Exporter les contrats dans des fichiers (pour le rapport)

Une fois la plateforme demarree :

```bash
mkdir -p docs/contrats
curl -s "http://localhost:8081/ws/dossier?wsdl"  > docs/contrats/dossier.wsdl
curl -s "http://localhost:8081/ws/dossier?xsd=1" > docs/contrats/dossier.xsd
curl -s http://localhost:8082/v3/api-docs        > docs/contrats/portail-openapi.json
curl -s http://localhost:8083/graphql/schema     > docs/contrats/dashboard.graphqls
cp telemetrie-grpc-service/proto/telemetrie.proto docs/contrats/
```

## Operations SOAP

| Operation | Parametres | Retour |
|---|---|---|
| `verifierDroitsCNAM` | identifiantPatient, lettreCle | droits (couvert, taux 80 % / 50 % / 100 % APCI, code vignette) |
| `emettreFeuilleDeSoins` | identifiantPatient, lettreCle, coefficient, medecin | feuille de soins certifiee (montant, rembourse, ticket moderateur) |
| `consulterHistorique` | identifiantPatient | historique certifie + liste des actes |
| `comparerGaranties` | identifiantPatient, lettreCle1, coefficient1, lettreCle2, coefficient2 | comparaison de deux prises en charge |

Lettres-cles (valeurs de simulation, en dinars) : C = 45, CS = 60, V = 55, K = 4,5 x coef, B = 0,3 x coef, Z = 3 x coef.
Regle de remboursement simplifiee : APCI = 100 %, C/CS/V = 80 %, autres actes = 50 %, affiliation inactive = 0 %.

Des exemples de requetes sont dans `docs/soap-exemples/` (utilisables avec curl, Postman ou SoapUI).

## RPC gRPC

| RPC | Type | Role |
|---|---|---|
| `EnvoyerMesures` | streaming bidirectionnel | le capteur envoie ses mesures, recoit un accuse (+ alerte) pour chacune |
| `SurveillerAlertes` | streaming serveur | la centrale recoit les alertes en temps reel |
| `DernieresMesures` | unaire | dernieres mesures d'un patient |

## Seuils d'alerte (telemetrie)

Score NEWS2 simplifie (frequence respiratoire, SpO2, tension systolique, frequence cardiaque, temperature).
- **CRITIQUE** : NEWS2 >= 7 ou chute detectee -> ambulance
- **ELEVE** : NEWS2 >= 5, ou une constante a 3 points, ou seuil depasse (FC >= 131 ou <= 40, SpO2 <= 91, TA <= 90 ou >= 180, T >= 39,5, FR >= 25 ou <= 8) -> visite infirmiere urgente
- Un patient en suivi post-hospitalisation voit son alerte relevee a CRITIQUE par l'orchestrateur.
- Un seul workflow par patient et par type d'alerte toutes les 60 secondes.
