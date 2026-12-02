package tn.smarthealth.orchestrateur.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.smarthealth.orchestrateur.model.EtapeWorkflow;

import java.util.List;

public interface EtapeRepository extends JpaRepository<EtapeWorkflow, Long> {
    List<EtapeWorkflow> findByWorkflowIdOrderByOrdreAsc(String workflowId);
}
