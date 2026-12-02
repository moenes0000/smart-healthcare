package tn.smarthealth.dossier.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDate;

/** Dossier patient certifie (cote systeme institutionnel / CNAM). */
@Entity
public class DossierPatient {

    @Id
    private String identifiantUnique;      // ex : P001 (identifiant unique du patient)
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String codeVignetteCNAM;       // code de la vignette / carte CNAM
    private String filiere;                // Filiere publique, Filiere privee, Systeme de remboursement
    private boolean affiliationActive;     // droits ouverts ou non
    private boolean apci;                  // Affection Prise en Charge Integralement (maladie chronique)
    private String groupeSanguin;
    private String antecedents;

    public DossierPatient() {
    }

    public DossierPatient(String id, String nom, String prenom, LocalDate dateNaissance, String vignette,
                          String filiere, boolean affiliationActive, boolean apci, String groupeSanguin,
                          String antecedents) {
        this.identifiantUnique = id;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.codeVignetteCNAM = vignette;
        this.filiere = filiere;
        this.affiliationActive = affiliationActive;
        this.apci = apci;
        this.groupeSanguin = groupeSanguin;
        this.antecedents = antecedents;
    }

    public String getIdentifiantUnique() { return identifiantUnique; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getCodeVignetteCNAM() { return codeVignetteCNAM; }
    public String getFiliere() { return filiere; }
    public boolean isAffiliationActive() { return affiliationActive; }
    public boolean isApci() { return apci; }
    public String getGroupeSanguin() { return groupeSanguin; }
    public String getAntecedents() { return antecedents; }
}
