package tn.smarthealth.orchestrateur.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealth.orchestrateur.model.Workflow;
import tn.smarthealth.orchestrateur.repository.WorkflowRepository;
import tn.smarthealth.orchestrateur.service.WorkflowAlerteService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowAlerteService service;
    private final WorkflowRepository workflows;

    public WorkflowController(WorkflowAlerteService service, WorkflowRepository workflows) {
        this.service = service;
        this.workflows = workflows;
    }

    /**
     * Point d'entree du workflow (appele par la telemetrie, ou manuellement pour les tests).
     * body = {"patientId":"P001","type":"TACHYCARDIE","niveau":"CRITIQUE","message":"FC 150 bpm","valeur":150}
     */
    @PostMapping("/alerte")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> alerte(@RequestBody Map<String, Object> alerte) {
        if (alerte.get("patientId") == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "patientId obligatoire");
        }
        return service.traiterAlerte(alerte);
    }

    @GetMapping
    public List<Workflow> lister() {
        return workflows.findAllByOrderByDateDebutDesc();
    }

    @GetMapping("/{id}")
    public Map<String, Object> details(@PathVariable String id) {
        if (!workflows.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow introuvable");
        }
        return service.details(id);
    }
}
