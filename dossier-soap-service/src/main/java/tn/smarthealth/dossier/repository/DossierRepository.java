package tn.smarthealth.dossier.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.dossier.model.DossierPatient;

public interface DossierRepository extends JpaRepository<DossierPatient, String> {
}
