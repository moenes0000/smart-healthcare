package tn.smarthealth.dashboard.client;

/** Profil patient tel que renvoye par le portail REST. */
public record PatientDto(String id, String nom, String prenom, String dateNaissance, String telephone,
                         String adresse, String serviceHospitalier, String pathologie, String niveauRisque) {
}
