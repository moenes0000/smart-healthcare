package tn.smarthealth.portail.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/** Creneau de consultation propose par un medecin. */
@Entity
public class Creneau {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String medecin;
    private String specialite;
    private LocalDateTime debut;
    private boolean disponible = true;

    public Creneau() {
    }

    public Creneau(String medecin, String specialite, LocalDateTime debut) {
        this.medecin = medecin;
        this.specialite = specialite;
        this.debut = debut;
    }

    public Long getId() { return id; }
    public String getMedecin() { return medecin; }
    public void setMedecin(String medecin) { this.medecin = medecin; }
    public String getSpecialite() { return specialite; }
    public void setSpecialite(String specialite) { this.specialite = specialite; }
    public LocalDateTime getDebut() { return debut; }
    public void setDebut(LocalDateTime debut) { this.debut = debut; }
    public boolean isDisponible() { return disponible; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }
}
