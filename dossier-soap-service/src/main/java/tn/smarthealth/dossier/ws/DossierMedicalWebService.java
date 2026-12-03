package tn.smarthealth.dossier.ws;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import tn.smarthealth.dossier.model.ActeMedical;
import tn.smarthealth.dossier.model.DossierPatient;
import tn.smarthealth.dossier.repository.ActeRepository;
import tn.smarthealth.dossier.repository.DossierRepository;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Service SOAP : Dossier Patient Informatise & Facturation Assurance (CNAM).
 * WSDL genere automatiquement : http://localhost:8081/ws/dossier?wsdl
 */
@WebService(serviceName = "DossierMedicalService", portName = "DossierMedicalPort",
        targetNamespace = "http://smarthealth.tn/dossier")
public class DossierMedicalWebService {

    /**
     * Valeur (en dinars, valeurs de SIMULATION) d'une unite de chaque lettre-cle.
     * C = consultation generaliste, CS = consultation specialiste, V = visite a domicile,
     * K = acte technique/chirurgical, B = biologie, Z = radiologie.
     */
    private static final Map<String, Double> VALEUR_LETTRE_CLE = Map.of(
            "C", 45.0, "CS", 60.0, "V", 55.0, "K", 4.5, "B", 0.3, "Z", 3.0);

    private final DossierRepository dossiers;
    private final ActeRepository actes;

    public DossierMedicalWebService(DossierRepository dossiers, ActeRepository actes) {
        this.dossiers = dossiers;
        this.actes = actes;
    }

    @WebMethod
    @WebResult(name = "droits")
    public Dto.ReponseDroits verifierDroitsCNAM(@WebParam(name = "identifiantPatient") String identifiantPatient,
                                                @WebParam(name = "lettreCle") String lettreCle)
            throws PatientInconnuException {
        DossierPatient p = trouver(identifiantPatient);
        String lc = normaliser(lettreCle);
        Dto.ReponseDroits r = new Dto.ReponseDroits();
        r.identifiantPatient = p.getIdentifiantUnique();
        r.nomComplet = p.getPrenom() + " " + p.getNom();
        r.codeVignetteCNAM = p.getCodeVignetteCNAM();
        r.filiere = p.getFiliere();
        r.apci = p.isApci();
        r.lettreCle = lc;
        r.couvert = p.isAffiliationActive();
        r.tauxRemboursement = r.couvert ? taux(p, lc) : 0;
        r.message = r.couvert
                ? "Droits ouverts : remboursement à " + r.tauxRemboursement + " %"
                : "Affiliation inactive : prise en charge à régulariser";
        return r;
    }

    @WebMethod
    @WebResult(name = "feuilleDeSoins")
    public Dto.FeuilleDeSoins emettreFeuilleDeSoins(@WebParam(name = "identifiantPatient") String identifiantPatient,
                                                    @WebParam(name = "lettreCle") String lettreCle,
                                                    @WebParam(name = "coefficient") int coefficient,
                                                    @WebParam(name = "medecin") String medecin)
            throws PatientInconnuException {
        DossierPatient p = trouver(identifiantPatient);
        String lc = normaliser(lettreCle);
        int coef = Math.max(coefficient, 1);
        double total = arrondi(VALEUR_LETTRE_CLE.get(lc) * coef);
        int t = p.isAffiliationActive() ? taux(p, lc) : 0;
        double rembourse = arrondi(total * t / 100.0);
        String numero = "FS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        actes.save(new ActeMedical(numero, p.getIdentifiantUnique(), lc, coef, medecin, total, t, rembourse));

        Dto.FeuilleDeSoins f = new Dto.FeuilleDeSoins();
        f.numeroFeuille = numero;
        f.identifiantPatient = p.getIdentifiantUnique();
        f.codeVignetteCNAM = p.getCodeVignetteCNAM();
        f.lettreCle = lc;
        f.coefficient = coef;
        f.medecin = medecin;
        f.montantTotal = total;
        f.tauxRemboursement = t;
        f.montantRembourse = rembourse;
        f.ticketModerateur = arrondi(total - rembourse);
        f.dateEmission = LocalDateTime.now().toString();
        f.certification = "CERT-" + Integer.toHexString((numero + total).hashCode()).toUpperCase();
        return f;
    }

    @WebMethod
    @WebResult(name = "historique")
    public Dto.HistoriqueMedical consulterHistorique(@WebParam(name = "identifiantPatient") String identifiantPatient)
            throws PatientInconnuException {
        DossierPatient p = trouver(identifiantPatient);
        Dto.HistoriqueMedical h = new Dto.HistoriqueMedical();
        h.identifiantPatient = p.getIdentifiantUnique();
        h.nom = p.getNom();
        h.prenom = p.getPrenom();
        h.dateNaissance = String.valueOf(p.getDateNaissance());
        h.groupeSanguin = p.getGroupeSanguin();
        h.antecedents = p.getAntecedents();
        h.codeVignetteCNAM = p.getCodeVignetteCNAM();
        for (ActeMedical a : actes.findByIdentifiantPatientOrderByDateDesc(p.getIdentifiantUnique())) {
            Dto.ActeDto d = new Dto.ActeDto();
            d.numeroFeuille = a.getNumeroFeuille();
            d.date = String.valueOf(a.getDate());
            d.lettreCle = a.getLettreCle();
            d.coefficient = a.getCoefficient();
            d.medecin = a.getMedecin();
            d.montantTotal = a.getMontantTotal();
            d.tauxRemboursement = a.getTauxRemboursement();
            d.montantRembourse = a.getMontantRembourse();
            h.actes.add(d);
        }
        return h;
    }

    @WebMethod
    @WebResult(name = "comparaison")
    public Dto.ComparaisonGaranties comparerGaranties(@WebParam(name = "identifiantPatient") String identifiantPatient,
                                                      @WebParam(name = "lettreCle1") String lettreCle1,
                                                      @WebParam(name = "coefficient1") int coefficient1,
                                                      @WebParam(name = "lettreCle2") String lettreCle2,
                                                      @WebParam(name = "coefficient2") int coefficient2)
            throws PatientInconnuException {
        DossierPatient p = trouver(identifiantPatient);
        Dto.ComparaisonGaranties c = new Dto.ComparaisonGaranties();
        c.identifiantPatient = p.getIdentifiantUnique();
        c.priseEnCharge1 = estimer(p, normaliser(lettreCle1), Math.max(coefficient1, 1));
        c.priseEnCharge2 = estimer(p, normaliser(lettreCle2), Math.max(coefficient2, 1));
        c.plusAvantageuse = c.priseEnCharge1.resteACharge <= c.priseEnCharge2.resteACharge
                ? "priseEnCharge1" : "priseEnCharge2";
        return c;
    }

    // ----------------------------------------------------------------- outils

    private DossierPatient trouver(String id) throws PatientInconnuException {
        return dossiers.findById(id == null ? "" : id.trim()).orElseThrow(() -> new PatientInconnuException(id));
    }

    private String normaliser(String lettreCle) {
        String lc = lettreCle == null ? "C" : lettreCle.trim().toUpperCase();
        return VALEUR_LETTRE_CLE.containsKey(lc) ? lc : "C";
    }

    /** Regle simplifiee : APCI = 100 %, consultations/visites = 80 %, autres actes = 50 %. */
    private int taux(DossierPatient p, String lettreCle) {
        if (p.isApci()) {
            return 100;
        }
        return switch (lettreCle) {
            case "C", "CS", "V" -> 80;
            default -> 50;
        };
    }

    private Dto.Estimation estimer(DossierPatient p, String lc, int coef) {
        Dto.Estimation e = new Dto.Estimation();
        e.lettreCle = lc;
        e.coefficient = coef;
        e.montantTotal = arrondi(VALEUR_LETTRE_CLE.get(lc) * coef);
        e.tauxRemboursement = p.isAffiliationActive() ? taux(p, lc) : 0;
        e.montantRembourse = arrondi(e.montantTotal * e.tauxRemboursement / 100.0);
        e.resteACharge = arrondi(e.montantTotal - e.montantRembourse);
        return e;
    }

    private static double arrondi(double v) {
        return Math.round(v * 1000.0) / 1000.0;   // millimes
    }
}
