#!/bin/bash
# =====================================================================
#  Test rapide de TOUTE la plateforme via l'API Gateway (port 8080)
#  Prerequis : docker compose up --build  (attendre ~1 minute)
#  Usage     : bash tests/tester-api.sh
# =====================================================================
GW=${GW:-http://localhost:8080}


titre() { echo; echo "=================== $1 ==================="; }

titre "0. Securite : appel sans jeton (attendu : 401)"
curl -s -o /dev/null -w "HTTP %{http_code}\n" $GW/api/portail/patients

titre "1. Authentification JWT"
TOKEN=$(curl -s -X POST $GW/auth/login -H "Content-Type: application/json" \
  -d '{"username":"medecin","password":"medecin123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')
echo "Jeton : ${TOKEN:0:40}..."
AUTH="Authorization: Bearer $TOKEN"

titre "2. REST - Portail patient"
curl -s $GW/api/portail/patients -H "$AUTH"; echo
echo "-- creneaux disponibles (3 premiers)"
curl -s $GW/api/portail/creneaux -H "$AUTH" | cut -c1-300; echo
echo "-- prise de rendez-vous sur le creneau 1"
curl -s -X POST $GW/api/portail/rendez-vous -H "$AUTH" -H "Content-Type: application/json" \
  -d '{"patientId":"P003","creneauId":1,"motif":"Controle asthme"}'; echo
echo "-- prescriptions de P001"
curl -s $GW/api/portail/patients/P001/prescriptions -H "$AUTH"; echo

titre "3. SOAP - verifierDroitsCNAM (P001, consultation C)"
curl -s -X POST $GW/ws/dossier -H "$AUTH" -H "Content-Type: text/xml" -d @docs/soap-exemples/verifierDroitsCNAM.xml; echo
titre "3b. SOAP - emettreFeuilleDeSoins"
curl -s -X POST $GW/ws/dossier -H "$AUTH" -H "Content-Type: text/xml" -d @docs/soap-exemples/emettreFeuilleDeSoins.xml; echo
titre "3c. SOAP - patient inconnu (attendu : SOAP Fault)"
curl -s -X POST $GW/ws/dossier -H "$AUTH" -H "Content-Type: text/xml" -d @docs/soap-exemples/patientInconnu.xml; echo

titre "4. GraphQL - patients a risque eleve"
curl -s -X POST $GW/graphql -H "$AUTH" -H "Content-Type: application/json" \
  -d '{"query":"{ patients(niveauRisque:\"ELEVE\") { id nom prenom pathologie } }"}'; echo
titre "4b. GraphQL - dossier consolide de P001 en une seule requete"
curl -s -X POST $GW/graphql -H "$AUTH" -H "Content-Type: application/json" \
  -d '{"query":"{ patient(id:\"P001\") { nom prenom traitements { medicament } dernieresMesures(limite:2) { frequenceCardiaque spo2 } alertes(limite:2) { niveau message } } }"}'; echo

titre "5. Telemetrie - envoi de 2 mesures critiques (la 1re est SUSPECTE, la 2e declenche l'alerte)"
for i in 1 2 3; do
  curl -s -X POST $GW/api/telemetrie/mesures -H "$AUTH" -H "Content-Type: application/json" \
    -d '{"patient_id":"P002","frequence_cardiaque":76,"spo2":98,"tension_systolique":122,"tension_diastolique":78,"temperature":36.8,"frequence_respiratoire":15}' > /dev/null
done
for i in 1 2; do
  curl -s -X POST $GW/api/telemetrie/mesures -H "$AUTH" -H "Content-Type: application/json" \
    -d '{"patient_id":"P002","frequence_cardiaque":150,"spo2":86,"tension_systolique":88,"tension_diastolique":60,"temperature":37.2,"frequence_respiratoire":28}'; echo
done
echo "(attente de la fin du workflow...)"; sleep 4

titre "6. Orchestrateur - dernier workflow et ses etapes"
WF=$(curl -s $GW/api/workflows -H "$AUTH" | sed -E 's/^\[\{"id":"([^"]+)".*/\1/')
curl -s $GW/api/workflows/$WF -H "$AUTH"; echo

titre "7. GraphQL - fiche d'intervention creee par le workflow"
curl -s -X POST $GW/graphql -H "$AUTH" -H "Content-Type: application/json" \
  -d '{"query":"{ interventions { id patientId niveau actions couverture rendezVous statut } }"}'; echo

titre "8. Services supplementaires"
echo "-- visites infirmieres"; curl -s $GW/api/visites -H "$AUTH"; echo
echo "-- suivi post-hospitalisation de P001"; curl -s $GW/api/suivi/patients/P001/statut -H "$AUTH"; echo
echo "-- fiabilite : mesures non valides"; curl -s "$GW/api/fiabilite/validations?statut=SUSPECTE" -H "$AUTH"; echo
echo "-- anomalies"; curl -s "$GW/api/anomalies?toutes=true" -H "$AUTH"; echo

titre "9. Controle d'acces : un PATIENT ne peut pas lire le dashboard (attendu : 403)"
TP=$(curl -s -X POST $GW/auth/login -H "Content-Type: application/json" \
  -d '{"username":"patient","password":"patient123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST $GW/graphql -H "Authorization: Bearer $TP" \
  -H "Content-Type: application/json" -d '{"query":"{ interventions { id } }"}'
