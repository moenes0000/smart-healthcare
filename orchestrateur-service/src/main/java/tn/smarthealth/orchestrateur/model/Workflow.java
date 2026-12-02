package tn.smarthealth.orchestrateur.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/** Une execution du processus metier "prise en charge d'une alerte a domicile". */
@Entity
public class Workflow {

    @Id
    private String id;
    private String patientId;
    private String typeAlerte;
    private String niveau;
    @Column(length = 1000)
    private String message;
    private String statut;            // EN_COURS, TERMINE, TERMINE_AVEC_ERREURS
    @Column(length = 2000)
    private String resume;
    private LocalDateTime dateDebut = LocalDateTime.now();
    private LocalDateTime dateFin;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getTypeAlerte() { return typeAlerte; }
    public void setTypeAlerte(String typeAlerte) { this.typeAlerte = typeAlerte; }
    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getResume() { return resume; }
    public void setResume(String resume) { this.resume = resume; }
    public LocalDateTime getDateDebut() { return dateDebut; }
    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }
}
