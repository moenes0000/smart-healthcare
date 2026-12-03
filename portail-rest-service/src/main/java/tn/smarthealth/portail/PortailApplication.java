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
            patients.save(new Patient("P001", "Gharsalli", "Mounir", LocalDate.of(1957, 4, 18), "+216 21 437 908",
                    "m.gharsalli@mail.tn", "Bizerte", "Cardiologie", "Insuffisance cardiaque", "ELEVE"));
            patients.save(new Patient("P002", "Ben Amor", "Samia", LocalDate.of(1969, 9, 3), "+216 52 316 774",
                    "samia.benamor@mail.tn", "Sfax", "Endocrinologie", "Diabète de type 2", "MOYEN"));
            patients.save(new Patient("P003", "Khelifi", "Yassine", LocalDate.of(1994, 1, 27), "+216 98 702 153",
                    "y.khelifi@mail.tn", "Sousse", "Pneumologie", "Asthme", "FAIBLE"));
            patients.save(new Patient("P004", "Ouertani", "Habiba", LocalDate.of(1949, 12, 11), "+216 23 845 019",
                    "habiba.ouertani@mail.tn", "Nabeul", "Cardiologie", "Hypertension artérielle", "MOYEN"));
            patients.save(new Patient("P005", "Dridi", "Anis", LocalDate.of(1981, 6, 22), "+216 55 190 462",
                    "anis.dridi@mail.tn", "Tunis", "Neurologie", "Épilepsie", "FAIBLE"));

            // Créneaux des 5 prochains jours pour trois médecins
            LocalDateTime demain = LocalDate.now().plusDays(1).atStartOfDay();
            for (int jour = 0; jour < 5; jour++) {
                LocalDateTime j = demain.plusDays(jour);
                for (int h : new int[]{9, 10, 11}) {
                    creneaux.save(new Creneau("Dr Nadia Chebbi", "Cardiologie", j.withHour(h)));
                }
                for (int h : new int[]{9, 10, 14, 15}) {
                    creneaux.save(new Creneau("Dr Walid Zouari", "Médecine générale", j.withHour(h).withMinute(30)));
                }
                for (int h : new int[]{14, 16}) {
                    creneaux.save(new Creneau("Dr Leila Ferchichi", "Pneumologie", j.withHour(h)));
                }
            }

            LocalDate ilYaTroisSemaines = LocalDate.now().minusDays(21);
            prescriptions.save(new Prescription("P001", "Dr Nadia Chebbi", LocalDate.now().minusDays(3),
                    "Bisoprolol 5 mg", "1 comprimé le matin", 90));
            prescriptions.save(new Prescription("P001", "Dr Nadia Chebbi", LocalDate.now().minusDays(3),
                    "Furosémide 40 mg", "1 comprimé le matin", 30));
            prescriptions.save(new Prescription("P001", "Dr Nadia Chebbi", LocalDate.now().minusDays(3),
                    "Ramipril 5 mg", "1 comprimé le soir", 90));
            prescriptions.save(new Prescription("P002", "Dr Walid Zouari", ilYaTroisSemaines,
                    "Metformine 850 mg", "1 comprimé matin et soir, pendant le repas", 90));
            prescriptions.save(new Prescription("P002", "Dr Walid Zouari", ilYaTroisSemaines,
                    "Gliclazide 30 mg", "1 comprimé le matin", 90));
            prescriptions.save(new Prescription("P003", "Dr Leila Ferchichi", LocalDate.now().minusDays(40),
                    "Salbutamol 100 µg", "2 bouffées en cas de gêne respiratoire", 60));
            prescriptions.save(new Prescription("P003", "Dr Leila Ferchichi", LocalDate.now().minusDays(40),
                    "Budésonide / formotérol", "1 inhalation matin et soir", 90));
            prescriptions.save(new Prescription("P004", "Dr Nadia Chebbi", LocalDate.now().minusDays(15),
                    "Amlodipine 5 mg", "1 comprimé le matin", 90));
            prescriptions.save(new Prescription("P005", "Dr Walid Zouari", LocalDate.now().minusDays(60),
                    "Lévétiracétam 500 mg", "1 comprimé matin et soir", 180));
        };
    }
}
