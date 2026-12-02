package tn.smarthealth.portail.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.portail.model.Patient;

public interface PatientRepository extends JpaRepository<Patient, String> {
}
