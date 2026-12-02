package tn.smarthealth.suivi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.suivi.model.Controle;

import java.time.LocalDate;
import java.util.List;

public interface ControleRepository extends JpaRepository<Controle, Long> {
    List<Controle> findByPlanIdOrderByDatePrevueAsc(Long planId);

    List<Controle> findByStatutAndDatePrevueBefore(String statut, LocalDate date);
}
