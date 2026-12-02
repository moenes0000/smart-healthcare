package tn.smarthealth.suivi.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDate;

/** Controle prevu dans un plan de suivi (consultation, bilan, appel...). */
@Entity
public class Controle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long planId;
    private String patientId;
    private String type;
    private LocalDate datePrevue;
    private String statut = "A_FAIRE";   // A_FAIRE, FAIT
    private String resultat;

    public Controle() {
    }

    public Controle(Long planId, String patientId, String type, LocalDate datePrevue) {
        this.planId = planId;
        this.patientId = patientId;
        this.type = type;
        this.datePrevue = datePrevue;
    }

    public Long getId() { return id; }
    public Long getPlanId() { return planId; }
    public String getPatientId() { return patientId; }
    public String getType() { return type; }
    public LocalDate getDatePrevue() { return datePrevue; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getResultat() { return resultat; }
    public void setResultat(String resultat) { this.resultat = resultat; }
}
