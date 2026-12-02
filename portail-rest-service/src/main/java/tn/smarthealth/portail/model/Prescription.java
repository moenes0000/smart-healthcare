package tn.smarthealth.portail.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDate;

/** Ligne d'ordonnance. */
@Entity
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private String medecin;
    private LocalDate date;
    private String medicament;
    private String posologie;
    private int dureeJours;
    private boolean active = true;

    public Prescription() {
    }

    public Prescription(String patientId, String medecin, LocalDate date, String medicament, String posologie,
                        int dureeJours) {
        this.patientId = patientId;
        this.medecin = medecin;
        this.date = date;
        this.medicament = medicament;
        this.posologie = posologie;
        this.dureeJours = dureeJours;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getMedecin() { return medecin; }
    public void setMedecin(String medecin) { this.medecin = medecin; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getMedicament() { return medicament; }
    public void setMedicament(String medicament) { this.medicament = medicament; }
    public String getPosologie() { return posologie; }
    public void setPosologie(String posologie) { this.posologie = posologie; }
    public int getDureeJours() { return dureeJours; }
    public void setDureeJours(int dureeJours) { this.dureeJours = dureeJours; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
