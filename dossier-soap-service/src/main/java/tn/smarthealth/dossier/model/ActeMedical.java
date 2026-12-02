package tn.smarthealth.dossier.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/** Acte medical enregistre formellement (une ligne de feuille de soins). */
@Entity
public class ActeMedical {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String numeroFeuille;
    private String identifiantPatient;
    private String lettreCle;        // C, CS, V, K, B, Z ...
    private int coefficient;
    private String medecin;
    private double montantTotal;
    private int tauxRemboursement;   // 80, 50 ou 100 (APCI)
    private double montantRembourse;
    private LocalDateTime date;

    public ActeMedical() {
    }

    public ActeMedical(String numeroFeuille, String identifiantPatient, String lettreCle, int coefficient,
                       String medecin, double montantTotal, int taux, double montantRembourse) {
        this.numeroFeuille = numeroFeuille;
        this.identifiantPatient = identifiantPatient;
        this.lettreCle = lettreCle;
        this.coefficient = coefficient;
        this.medecin = medecin;
        this.montantTotal = montantTotal;
        this.tauxRemboursement = taux;
        this.montantRembourse = montantRembourse;
        this.date = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getNumeroFeuille() { return numeroFeuille; }
    public String getIdentifiantPatient() { return identifiantPatient; }
    public String getLettreCle() { return lettreCle; }
    public int getCoefficient() { return coefficient; }
    public String getMedecin() { return medecin; }
    public double getMontantTotal() { return montantTotal; }
    public int getTauxRemboursement() { return tauxRemboursement; }
    public double getMontantRembourse() { return montantRembourse; }
    public LocalDateTime getDate() { return date; }
}
