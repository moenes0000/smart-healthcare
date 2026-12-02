package tn.smarthealth.portail.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.portail.model.Prescription;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByPatientIdOrderByDateDesc(String patientId);
}
