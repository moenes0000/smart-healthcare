package tn.smarthealth.suivi.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDate;

/** Plan de suivi apres la sortie d'hopital, avec des seuils personnalises. */
@Entity
public class PlanSuivi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private String motifHospitalisation;
    private LocalDate dateSortie;
    private int dureeJours = 30;
    private String statut = "ACTIF";     // ACTIF, TERMINE
    private double fcMax = 120;          // seuil personnalise frequence cardiaque
    private double spo2Min = 92;         // seuil personnalise saturation
    @Column(length = 1000)
    private String consignes;

    public Long getId() { return id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getMotifHospitalisation() { return motifHospitalisation; }
    public void setMotifHospitalisation(String m) { this.motifHospitalisation = m; }
    public LocalDate getDateSortie() { return dateSortie; }
    public void setDateSortie(LocalDate dateSortie) { this.dateSortie = dateSortie; }
    public int getDureeJours() { return dureeJours; }
    public void setDureeJours(int dureeJours) { this.dureeJours = dureeJours; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public double getFcMax() { return fcMax; }
    public void setFcMax(double fcMax) { this.fcMax = fcMax; }
    public double getSpo2Min() { return spo2Min; }
    public void setSpo2Min(double spo2Min) { this.spo2Min = spo2Min; }
    public String getConsignes() { return consignes; }
    public void setConsignes(String consignes) { this.consignes = consignes; }
}
