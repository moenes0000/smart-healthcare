package tn.smarthealth.visites.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.visites.model.Infirmier;

import java.util.List;

public interface InfirmierRepository extends JpaRepository<Infirmier, Long> {
    List<Infirmier> findByActifTrue();
}
