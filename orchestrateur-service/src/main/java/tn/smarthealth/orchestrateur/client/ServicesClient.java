package tn.smarthealth.orchestrateur.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Clients des services appeles par l'orchestrateur.
 * Chaque methode utilise le protocole natif du service : SOAP (XML), REST (JSON), GraphQL (JSON).
 */
@Component
public class ServicesClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient http = RestClient.create();
    private final String soapUrl;
    private final String portailUrl;
    private final String dashboardUrl;
    private final String visitesUrl;
    private final String suiviUrl;

    public ServicesClient(@Value("${services.soap-url}") String soapUrl,
                          @Value("${services.portail-url}") String portailUrl,
                          @Value("${services.dashboard-url}") String dashboardUrl,
                          @Value("${services.visites-url}") String visitesUrl,
                          @Value("${services.suivi-url}") String suiviUrl) {
        this.soapUrl = soapUrl;
        this.portailUrl = portailUrl;
        this.dashboardUrl = dashboardUrl;
        this.visitesUrl = visitesUrl;
        this.suiviUrl = suiviUrl;
    }

    // ------------------------------------------------------------------ SOAP

    /** Appel de l'operation SOAP verifierDroitsCNAM. Renvoie les champs utiles de la reponse XML. */
    public Map<String, String> verifierDroitsCNAM(String patientId, String lettreCle) {
        String enveloppe = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                                  xmlns:dos="http://smarthealth.tn/dossier">
                  <soapenv:Header/>
                  <soapenv:Body>
                    <dos:verifierDroitsCNAM>
                      <identifiantPatient>%s</identifiantPatient>
                      <lettreCle>%s</lettreCle>
                    </dos:verifierDroitsCNAM>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(patientId, lettreCle);

        String xml = http.post().uri(soapUrl)
                .contentType(MediaType.TEXT_XML)
                .header("SOAPAction", "\"\"")
                .body(enveloppe)
                .retrieve()
                .body(String.class);

        Map<String, String> r = new HashMap<>();
        for (String champ : List.of("nomComplet", "codeVignetteCNAM", "couvert", "tauxRemboursement", "message")) {
            r.put(champ, extraire(xml, champ));
        }
        return r;
    }

    private static String extraire(String xml, String balise) {
        Matcher m = Pattern.compile("<" + balise + ">(.*?)</" + balise + ">").matcher(xml == null ? "" : xml);
        return m.find() ? m.group(1) : null;
    }

    // ------------------------------------------------------------------ REST

    public Map<String, Object> statutPostHospitalisation(String patientId) {
        return http.get().uri(suiviUrl + "/api/suivi/patients/{id}/statut", patientId).retrieve().body(MAP);
    }

    public Map<String, Object> rendezVousUrgence(String patientId, String motif) {
        return http.post().uri(portailUrl + "/api/portail/rendez-vous/urgence")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("patientId", patientId, "motif", motif))
                .retrieve().body(MAP);
    }

    public Map<String, Object> visiteUrgente(String patientId, String motif) {
        return http.post().uri(visitesUrl + "/api/visites/urgence")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("patientId", patientId, "motif", motif))
                .retrieve().body(MAP);
    }

    // ------------------------------------------------------------------ GraphQL

    /** Mutation creerIntervention sur le tableau de bord. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> creerIntervention(Map<String, Object> input) {
        String mutation = """
                mutation Creer($input: InterventionInput!) {
                  creerIntervention(input: $input) { id statut dateCreation }
                }
                """;
        Map<String, Object> reponse = http.post().uri(dashboardUrl + "/graphql")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("query", mutation, "variables", Map.of("input", input)))
                .retrieve().body(MAP);
        if (reponse == null || reponse.get("errors") != null) {
            throw new IllegalStateException("Erreur GraphQL : " + (reponse == null ? "vide" : reponse.get("errors")));
        }
        Map<String, Object> data = (Map<String, Object>) reponse.get("data");
        return (Map<String, Object>) data.get("creerIntervention");
    }
}
