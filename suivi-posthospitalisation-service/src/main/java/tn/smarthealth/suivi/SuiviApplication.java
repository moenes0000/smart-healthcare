package tn.smarthealth.suivi;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealth.suivi.model.PlanSuivi;
import tn.smarthealth.suivi.repository.PlanRepository;
import tn.smarthealth.suivi.service.PlanService;

import java.time.LocalDate;

@SpringBootApplication
public class SuiviApplication {

    public static void main(String[] args) {
        SpringApplication.run(SuiviApplication.class, args);
    }

    /** Patient P001 vient de sortir de l'hopital : il a un plan de suivi actif. */
    @Bean
    CommandLineRunner donneesDemo(PlanRepository plans, PlanService service) {
        return args -> {
            if (plans.count() == 0) {
                PlanSuivi p = new PlanSuivi();
                p.setPatientId("P001");
                p.setMotifHospitalisation("Décompensation cardiaque");
                p.setDateSortie(LocalDate.now().minusDays(3));
                p.setDureeJours(30);
                p.setFcMax(110);
                p.setSpo2Min(93);
                p.setConsignes("Pesée chaque matin, régime pauvre en sel, prise de tension matin et soir");
                service.creer(p);
            }
        };
    }
}
