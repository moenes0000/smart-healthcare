package tn.smarthealth.orchestrateur.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.orchestrateur.model.Workflow;

import java.util.List;

public interface WorkflowRepository extends JpaRepository<Workflow, String> {
    List<Workflow> findAllByOrderByDateDebutDesc();
}
