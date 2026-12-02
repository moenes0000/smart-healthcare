package tn.smarthealth.visites;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import tn.smarthealth.visites.model.Infirmier;
import tn.smarthealth.visites.repository.InfirmierRepository;

@SpringBootApplication
public class VisitesApplication {

    public static void main(String[] args) {
        SpringApplication.run(VisitesApplication.class, args);
    }

    @Bean
    CommandLineRunner donneesDemo(InfirmierRepository infirmiers) {
        return args -> {
            if (infirmiers.count() == 0) {
                infirmiers.save(new Infirmier("Salma Gharbi", "Ariana"));
                infirmiers.save(new Infirmier("Youssef Hammami", "Tunis"));
                infirmiers.save(new Infirmier("Ines Chaabane", "Sfax"));
            }
        };
    }
}
