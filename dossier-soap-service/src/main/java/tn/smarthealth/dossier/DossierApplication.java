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
                dossiers.save(new DossierPatient("P001", "Ben Salah", "Ahmed", LocalDate.of(1958, 3, 12),
                        "CNAM-1958-0312-A", "Filiere publique", true, false, "A+",
                        "Hypertension arterielle; Infarctus en 2021"));
                dossiers.save(new DossierPatient("P002", "Trabelsi", "Fatma", LocalDate.of(1972, 7, 25),
                        "CNAM-1972-0725-B", "Filiere privee", true, true, "O+",
                        "Diabete type 2 (APCI); Insuffisance renale legere"));
                dossiers.save(new DossierPatient("P003", "Jaziri", "Mohamed", LocalDate.of(1990, 11, 2),
                        "CNAM-1990-1102-C", "Systeme de remboursement", false, false, "B-",
                        "Asthme"));
            }
            Endpoint.publish(url, new DossierMedicalWebService(dossiers, actes));
            System.out.println(">>> Service SOAP publie sur " + url + "  (WSDL : " + url + "?wsdl)");
        };
    }
}
