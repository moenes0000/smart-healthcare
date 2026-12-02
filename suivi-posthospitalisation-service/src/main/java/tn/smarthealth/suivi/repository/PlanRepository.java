package tn.smarthealth.suivi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.suivi.model.PlanSuivi;

import java.util.List;

public interface PlanRepository extends JpaRepository<PlanSuivi, Long> {
    List<PlanSuivi> findByPatientId(String patientId);

    List<PlanSuivi> findByPatientIdAndStatut(String patientId, String statut);
}
