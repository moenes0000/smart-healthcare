package tn.smarthealth.dossier.ws;

import java.util.ArrayList;
import java.util.List;

/**
 * Structures XML echangees par le service SOAP (elles apparaissent dans le WSDL / XSD).
 * Champs publics = serialisation JAXB automatique, code simple.
 */
public final class Dto {

    private Dto() {
    }

    public static class ReponseDroits {
        public String identifiantPatient;
        public String nomComplet;
        public String codeVignetteCNAM;
        public String filiere;
        public boolean couvert;
        public boolean apci;
        public String lettreCle;
        public int tauxRemboursement;
        public String message;
    }

    public static class FeuilleDeSoins {
        public String numeroFeuille;
        public String identifiantPatient;
        public String codeVignetteCNAM;
        public String lettreCle;
        public int coefficient;
        public String medecin;
        public double montantTotal;
        public int tauxRemboursement;
        public double montantRembourse;
        public double ticketModerateur;   // part restant a la charge du patient
        public String dateEmission;
        public String certification;      // "signature" simulee du document
    }

    public static class ActeDto {
        public String numeroFeuille;
        public String date;
        public String lettreCle;
        public int coefficient;
        public String medecin;
        public double montantTotal;
        public int tauxRemboursement;
        public double montantRembourse;
    }

    public static class HistoriqueMedical {
        public String identifiantPatient;
        public String nom;
        public String prenom;
        public String dateNaissance;
        public String groupeSanguin;
        public String antecedents;
        public String codeVignetteCNAM;
        public List<ActeDto> actes = new ArrayList<>();
    }

    public static class Estimation {
        public String lettreCle;
        public int coefficient;
        public double montantTotal;
        public int tauxRemboursement;
        public double montantRembourse;
        public double resteACharge;
    }

    public static class ComparaisonGaranties {
        public String identifiantPatient;
        public Estimation priseEnCharge1;
        public Estimation priseEnCharge2;
        public String plusAvantageuse;
    }
}
