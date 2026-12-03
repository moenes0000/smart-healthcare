package tn.smarthealth.dossier;

import jakarta.xml.ws.Endpoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealth.dossier.model.DossierPatient;
import tn.smarthealth.dossier.repository.ActeRepository;
import tn.smarthealth.dossier.repository.DossierRepository;
import tn.smarthealth.dossier.ws.DossierMedicalWebService;

import java.time.LocalDate;

@SpringBootApplication
public class DossierApplication {

    public static void main(String[] args) throws InterruptedException {
        SpringApplication.run(DossierApplication.class, args);
        // Pas de serveur web Spring : on garde le programme actif pour le serveur SOAP
        Thread.currentThread().join();
    }

    /** Donnees de demonstration + publication du service SOAP. */
    @Bean
    CommandLineRunner demarrer(DossierRepository dossiers, ActeRepository actes,
                               @Value("${soap.url}") String url) {
        return args -> {
            if (dossiers.count() == 0) {
                dossiers.save(new DossierPatient("P001", "Gharsalli", "Mounir", LocalDate.of(1957, 4, 18),
                        "57041823/06", "Filière publique", true, false, "A+",
                        "Hypertension depuis 2009 ; infarctus du myocarde en 2021 ; "
                                + "hospitalisé en novembre 2026 pour décompensation cardiaque"));
                dossiers.save(new DossierPatient("P002", "Ben Amor", "Samia", LocalDate.of(1969, 9, 3),
                        "69090344/12", "Filière privée", true, true, "O+",
                        "Diabète de type 2 depuis 2012 (APCI) ; rétinopathie débutante"));
                dossiers.save(new DossierPatient("P003", "Khelifi", "Yassine", LocalDate.of(1994, 1, 27),
                        "94012761/03", "Système de remboursement", false, false, "B-",
                        "Asthme depuis l'enfance ; allergie aux acariens"));
                dossiers.save(new DossierPatient("P004", "Ouertani", "Habiba", LocalDate.of(1949, 12, 11),
                        "49121105/09", "Filière publique", true, false, "AB+",
                        "Hypertension artérielle ; hypercholestérolémie ; prothèse de hanche (2018)"));
                dossiers.save(new DossierPatient("P005", "Dridi", "Anis", LocalDate.of(1981, 6, 22),
                        "81062287/14", "Filière privée", true, true, "O-",
                        "Épilepsie diagnostiquée en 2015 (APCI)"));
            }
            Endpoint.publish(url, new DossierMedicalWebService(dossiers, actes));
            System.out.println(">>> Service SOAP publie sur " + url + "  (WSDL : " + url + "?wsdl)");
        };
    }
}
