package tn.smarthealth.portail.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDate;

@Entity
public class Patient {

    @Id
    private String id;                    // identifiant unique partage par tous les services (P001...)
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String telephone;
    private String email;
    private String adresse;
    private String serviceHospitalier;    // Cardiologie, Pneumologie...
    private String pathologie;
    private String niveauRisque;          // FAIBLE, MOYEN, ELEVE

    public Patient() {
    }

    public Patient(String id, String nom, String prenom, LocalDate dateNaissance, String telephone, String email,
                   String adresse, String serviceHospitalier, String pathologie, String niveauRisque) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.telephone = telephone;
        this.email = email;
        this.adresse = adresse;
        this.serviceHospitalier = serviceHospitalier;
        this.pathologie = pathologie;
        this.niveauRisque = niveauRisque;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public String getServiceHospitalier() { return serviceHospitalier; }
    public void setServiceHospitalier(String s) { this.serviceHospitalier = s; }
    public String getPathologie() { return pathologie; }
    public void setPathologie(String pathologie) { this.pathologie = pathologie; }
    public String getNiveauRisque() { return niveauRisque; }
    public void setNiveauRisque(String niveauRisque) { this.niveauRisque = niveauRisque; }
}
