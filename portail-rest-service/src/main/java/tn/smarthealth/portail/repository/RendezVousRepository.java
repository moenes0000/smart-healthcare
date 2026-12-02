package tn.smarthealth.portail.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.portail.model.RendezVous;

import java.util.List;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {
    List<RendezVous> findByPatientIdOrderByDateHeureDesc(String patientId);
}
