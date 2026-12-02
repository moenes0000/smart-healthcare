package tn.smarthealth.dashboard.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.dashboard.model.Intervention;

import java.util.List;

public interface InterventionRepository extends JpaRepository<Intervention, Long> {
    List<Intervention> findAllByOrderByDateCreationDesc();

    List<Intervention> findByPatientIdOrderByDateCreationDesc(String patientId);

    long countByStatutNot(String statut);
}
