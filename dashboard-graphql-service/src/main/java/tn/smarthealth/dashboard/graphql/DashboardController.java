package tn.smarthealth.dashboard.graphql;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import tn.smarthealth.dashboard.client.PatientDto;
import tn.smarthealth.dashboard.client.ServicesClient;
import tn.smarthealth.dashboard.model.Intervention;
import tn.smarthealth.dashboard.repository.InterventionRepository;

import java.util.List;
import java.util.Map;

/**
 * Resolveurs GraphQL.
 * Les patients viennent du portail REST (PatientDto) ; les champs imbriques
 * (mesures, alertes, traitements...) sont resolus uniquement s'ils sont demandes.
 */
@Controller
public class DashboardController {

    private final ServicesClient services;
    private final InterventionRepository interventions;

    public DashboardController(ServicesClient services, InterventionRepository interventions) {
        this.services = services;
        this.interventions = interventions;
    }

    // ------------------------------------------------------------ Queries

    @QueryMapping
    public List<PatientDto> patients(@Argument String service, @Argument String pathologie,
                                              @Argument String niveauRisque) {
        return services.patients().stream()
                .filter(p -> correspond(p.serviceHospitalier(), service))
                .filter(p -> correspond(p.pathologie(), pathologie))
                .filter(p -> correspond(p.niveauRisque(), niveauRisque))
                .toList();
    }

    @QueryMapping
    public PatientDto patient(@Argument String id) {
        return services.patient(id);
    }

    @QueryMapping
    public List<Intervention> interventions(@Argument String statut, @Argument String patientId) {
        List<Intervention> toutes = patientId == null
                ? interventions.findAllByOrderByDateCreationDesc()
                : interventions.findByPatientIdOrderByDateCreationDesc(patientId);
        return statut == null ? toutes : toutes.stream().filter(i -> statut.equalsIgnoreCase(i.getStatut())).toList();
    }

    @QueryMapping
    public List<Map<String, Object>> historiqueSoins(@Argument String patientId, @Argument Integer limite) {
        return services.mesures(patientId, limite == null ? 50 : limite);
    }

    @QueryMapping
    public Map<String, Object> statistiques() {
        List<PatientDto> patients = services.patients();
        long risqueEleve = patients.stream().filter(p -> "ELEVE".equals(p.niveauRisque())).count();
        return Map.of(
                "totalPatients", patients.size(),
                "patientsRisqueEleve", risqueEleve,
                "interventionsOuvertes", interventions.countByStatutNot("CLOTUREE"),
                "interventionsTotal", interventions.count());
    }

    // ------------------------------------------------------------ Champs imbriques de Patient

    @SchemaMapping(typeName = "Patient", field = "dernieresMesures")
    public List<Map<String, Object>> dernieresMesures(PatientDto patient, @Argument Integer limite) {
        return services.mesures(id(patient), limite == null ? 5 : limite);
    }

    @SchemaMapping(typeName = "Patient", field = "alertes")
    public List<Map<String, Object>> alertes(PatientDto patient, @Argument Integer limite) {
        return services.alertes(id(patient), limite == null ? 10 : limite);
    }

    @SchemaMapping(typeName = "Patient", field = "traitements")
    public List<Map<String, Object>> traitements(PatientDto patient) {
        return services.prescriptions(id(patient));
    }

    @SchemaMapping(typeName = "Patient", field = "rendezVous")
    public List<Map<String, Object>> rendezVous(PatientDto patient) {
        return services.rendezVous(id(patient));
    }

    @SchemaMapping(typeName = "Patient", field = "interventions")
    public List<Intervention> interventionsPatient(PatientDto patient) {
        return interventions.findByPatientIdOrderByDateCreationDesc(id(patient));
    }

    @SchemaMapping(typeName = "Intervention", field = "patient")
    public PatientDto patientIntervention(Intervention intervention) {
        return services.patient(intervention.getPatientId());
    }

    // ------------------------------------------------------------ Mutations

    @MutationMapping
    public Intervention creerIntervention(@Argument Map<String, Object> input) {
        Intervention i = new Intervention();
        i.setPatientId(texte(input, "patientId"));
        i.setTypeAlerte(texte(input, "typeAlerte"));
        i.setNiveau(texte(input, "niveau"));
        i.setMessage(texte(input, "message"));
        i.setActions(texte(input, "actions"));
        i.setCouverture(texte(input, "couverture"));
        i.setRendezVous(texte(input, "rendezVous"));
        i.setVisite(texte(input, "visite"));
        i.setSuiviPostHospitalisation(texte(input, "suiviPostHospitalisation"));
        i.setWorkflowId(texte(input, "workflowId"));
        return interventions.save(i);
    }

    @MutationMapping
    public Intervention changerStatutIntervention(@Argument Long id, @Argument String statut) {
        return interventions.findById(id).map(i -> {
            i.setStatut(statut);
            return interventions.save(i);
        }).orElse(null);
    }

    // ------------------------------------------------------------ outils

    private static boolean correspond(Object valeur, String filtre) {
        return filtre == null || filtre.isBlank() || (valeur != null && valeur.toString().equalsIgnoreCase(filtre));
    }

    private static String id(PatientDto patient) {
        return String.valueOf(patient.get("id"));
    }

    private static String texte(Map<String, Object> m, String cle) {
        Object v = m.get(cle);
        return v == null ? null : v.toString();
    }
}
