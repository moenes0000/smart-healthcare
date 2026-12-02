package tn.smarthealth.portail;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealth.portail.model.Creneau;
import tn.smarthealth.portail.model.Patient;
import tn.smarthealth.portail.model.Prescription;
import tn.smarthealth.portail.repository.CreneauRepository;
import tn.smarthealth.portail.repository.PatientRepository;
import tn.smarthealth.portail.repository.PrescriptionRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;

@SpringBootApplication
public class PortailApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortailApplication.class, args);
    }

    /** Donnees de demonstration (inserees une seule fois). */
    @Bean
    CommandLineRunner donneesDemo(PatientRepository patients, CreneauRepository creneaux,
                                  PrescriptionRepository prescriptions) {
        return args -> {
            if (patients.count() > 0) {
                return;
            }
            patients.save(new Patient("P001", "Ben Salah", "Ahmed", LocalDate.of(1958, 3, 12), "+216 20 111 222",
                    "ahmed.bensalah@mail.tn", "Ariana", "Cardiologie", "Insuffisance cardiaque", "ELEVE"));
            patients.save(new Patient("P002", "Trabelsi", "Fatma", LocalDate.of(1972, 7, 25), "+216 22 333 444",
                    "fatma.trabelsi@mail.tn", "Sfax", "Endocrinologie", "Diabete type 2", "MOYEN"));
            patients.save(new Patient("P003", "Jaziri", "Mohamed", LocalDate.of(1990, 11, 2), "+216 98 555 666",
                    "mohamed.jaziri@mail.tn", "Tunis", "Pneumologie", "Asthme", "FAIBLE"));

            LocalDateTime demain = LocalDate.now().plusDays(1).atTime(9, 0);
            for (int jour = 0; jour < 5; jour++) {
                for (int h = 0; h < 4; h++) {
                    creneaux.save(new Creneau("Dr. Karray", "Cardiologie", demain.plusDays(jour).plusHours(h)));
                    creneaux.save(new Creneau("Dr. Mansouri", "Medecine generale",
                            demain.plusDays(jour).plusHours(h).plusMinutes(30)));
                }
            }

            prescriptions.save(new Prescription("P001", "Dr. Karray", LocalDate.now().minusDays(10),
                    "Bisoprolol 5 mg", "1 comprime le matin", 90));
            prescriptions.save(new Prescription("P001", "Dr. Karray", LocalDate.now().minusDays(10),
                    "Aspirine 100 mg", "1 comprime par jour", 90));
            prescriptions.save(new Prescription("P002", "Dr. Mansouri", LocalDate.now().minusDays(5),
                    "Metformine 850 mg", "2 fois par jour", 60));
            prescriptions.save(new Prescription("P003", "Dr. Mansouri", LocalDate.now().minusDays(20),
                    "Salbutamol inhalateur", "En cas de crise", 30));
        };
    }
}
