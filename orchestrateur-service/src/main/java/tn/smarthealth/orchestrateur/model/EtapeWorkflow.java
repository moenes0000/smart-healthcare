package tn.smarthealth.orchestrateur.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/** Historique : une ligne par etape du workflow. */
@Entity
public class EtapeWorkflow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String workflowId;
    private int ordre;
    private String nom;
    private String protocole;        // SOAP, REST, GraphQL, interne
    private String statut;           // SUCCES, ECHEC, IGNOREE
    @Column(length = 1000)
    private String detail;
    private LocalDateTime date = LocalDateTime.now();

    public EtapeWorkflow() {
    }

    public EtapeWorkflow(String workflowId, int ordre, String nom, String protocole, String statut, String detail) {
        this.workflowId = workflowId;
        this.ordre = ordre;
        this.nom = nom;
        this.protocole = protocole;
        this.statut = statut;
        this.detail = detail;
    }

    public Long getId() { return id; }
    public String getWorkflowId() { return workflowId; }
    public int getOrdre() { return ordre; }
    public String getNom() { return nom; }
    public String getProtocole() { return protocole; }
    public String getStatut() { return statut; }
    public String getDetail() { return detail; }
    public LocalDateTime getDate() { return date; }
}
