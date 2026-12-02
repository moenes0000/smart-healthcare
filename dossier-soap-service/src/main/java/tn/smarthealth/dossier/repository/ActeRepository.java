package tn.smarthealth.dossier.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.dossier.model.ActeMedical;

import java.util.List;

public interface ActeRepository extends JpaRepository<ActeMedical, Long> {
    List<ActeMedical> findByIdentifiantPatientOrderByDateDesc(String identifiantPatient);
}
