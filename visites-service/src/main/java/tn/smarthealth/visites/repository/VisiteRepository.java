package tn.smarthealth.visites.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.visites.model.Visite;

import java.util.List;

public interface VisiteRepository extends JpaRepository<Visite, Long> {
    List<Visite> findAllByOrderByDateHeureDesc();

    List<Visite> findByPatientIdOrderByDateHeureDesc(String patientId);

    long countByInfirmierIdAndStatut(Long infirmierId, String statut);
}
