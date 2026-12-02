package tn.smarthealth.visites.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

@Entity
public class Visite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private Long infirmierId;
    private String infirmierNom;
    private LocalDateTime dateHeure;
    private String motif;
    private String priorite = "NORMALE";   // NORMALE, URGENTE
    private String statut = "PLANIFIEE";   // PLANIFIEE, EN_COURS, TERMINEE, ANNULEE
    @Column(length = 1000)
    private String compteRendu;

    public Long getId() { return id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public Long getInfirmierId() { return infirmierId; }
    public void setInfirmierId(Long infirmierId) { this.infirmierId = infirmierId; }
    public String getInfirmierNom() { return infirmierNom; }
    public void setInfirmierNom(String infirmierNom) { this.infirmierNom = infirmierNom; }
    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
    public String getPriorite() { return priorite; }
    public void setPriorite(String priorite) { this.priorite = priorite; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getCompteRendu() { return compteRendu; }
    public void setCompteRendu(String compteRendu) { this.compteRendu = compteRendu; }
}
