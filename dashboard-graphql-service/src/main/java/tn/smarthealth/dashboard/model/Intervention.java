package tn.smarthealth.dashboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/** Fiche d'intervention d'urgence affichee sur le tableau de bord du medecin. */
@Entity
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private String typeAlerte;
    private String niveau;
    @Column(length = 1000)
    private String message;
    @Column(length = 1000)
    private String actions;
    private String couverture;
    private String rendezVous;
    private String visite;
    private String suiviPostHospitalisation;
    private String statut = "NOUVELLE";      // NOUVELLE, EN_COURS, CLOTUREE
    private String workflowId;
    private LocalDateTime dateCreation = LocalDateTime.now();

    public Long getId() { return id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getTypeAlerte() { return typeAlerte; }
    public void setTypeAlerte(String typeAlerte) { this.typeAlerte = typeAlerte; }
    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getActions() { return actions; }
    public void setActions(String actions) { this.actions = actions; }
    public String getCouverture() { return couverture; }
    public void setCouverture(String couverture) { this.couverture = couverture; }
    public String getRendezVous() { return rendezVous; }
    public void setRendezVous(String rendezVous) { this.rendezVous = rendezVous; }
    public String getVisite() { return visite; }
    public void setVisite(String visite) { this.visite = visite; }
    public String getSuiviPostHospitalisation() { return suiviPostHospitalisation; }
    public void setSuiviPostHospitalisation(String s) { this.suiviPostHospitalisation = s; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getWorkflowId() { return workflowId; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setWorkflowId(String workflowId) { this.workflowId = workflowId; }
}
