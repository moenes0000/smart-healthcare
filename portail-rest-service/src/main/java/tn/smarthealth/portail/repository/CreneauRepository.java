package tn.smarthealth.portail.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.portail.model.Creneau;

import java.time.LocalDateTime;
import java.util.List;

public interface CreneauRepository extends JpaRepository<Creneau, Long> {
    List<Creneau> findByDisponibleTrueAndDebutAfterOrderByDebutAsc(LocalDateTime apres);
}
