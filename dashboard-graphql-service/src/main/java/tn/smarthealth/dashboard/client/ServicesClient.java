package tn.smarthealth.dashboard.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Appels vers les autres microservices (portail REST et API de lecture de la telemetrie).
 * En cas d'indisponibilite d'un service, on renvoie une liste vide : le dashboard reste utilisable.
 */
@Component
public class ServicesClient {

    private static final ParameterizedTypeReference<List<Map<String, Object>>> LISTE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<List<PatientDto>> PATIENTS =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient portail;
    private final RestClient telemetrie;

    public ServicesClient(@Value("${services.portail-url}") String portailUrl,
                          @Value("${services.telemetrie-url}") String telemetrieUrl) {
        this.portail = RestClient.create(portailUrl);
        this.telemetrie = RestClient.create(telemetrieUrl);
    }

    public List<PatientDto> patients() {
        try {
            List<PatientDto> r = portail.get().uri("/api/portail/patients").retrieve().body(PATIENTS);
            return r == null ? List.of() : r;
        } catch (Exception e) {
            System.err.println("Portail indisponible : " + e.getMessage());
            return List.of();
        }
    }

    public PatientDto patient(String id) {
        try {
            return portail.get().uri("/api/portail/patients/{id}", id).retrieve().body(PatientDto.class);
        } catch (Exception e) {
            return null;
        }
    }

    public List<Map<String, Object>> prescriptions(String patientId) {
        return liste(portail, "/api/portail/patients/" + patientId + "/prescriptions");
    }

    public List<Map<String, Object>> rendezVous(String patientId) {
        return liste(portail, "/api/portail/rendez-vous?patientId=" + patientId);
    }

    public List<Map<String, Object>> mesures(String patientId, int limite) {
        return liste(telemetrie, "/api/telemetrie/mesures?patientId=" + patientId + "&limite=" + limite);
    }

    public List<Map<String, Object>> alertes(String patientId, int limite) {
        return liste(telemetrie, "/api/telemetrie/alertes?patientId=" + patientId + "&limite=" + limite);
    }

    private List<Map<String, Object>> liste(RestClient client, String uri) {
        try {
            List<Map<String, Object>> r = client.get().uri(uri).retrieve().body(LISTE);
            return r == null ? List.of() : r;
        } catch (Exception e) {
            System.err.println("Service indisponible (" + uri + ") : " + e.getMessage());
            return List.of();
        }
    }
}
