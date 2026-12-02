package tn.smarthealth.suivi.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealth.suivi.model.Controle;
import tn.smarthealth.suivi.model.PlanSuivi;
import tn.smarthealth.suivi.repository.ControleRepository;
import tn.smarthealth.suivi.repository.PlanRepository;
import tn.smarthealth.suivi.service.PlanService;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/suivi")
public class SuiviController {

    private final PlanRepository plans;
    private final ControleRepository controles;
    private final PlanService service;

    public SuiviController(PlanRepository plans, ControleRepository controles, PlanService service) {
        this.plans = plans;
        this.controles = controles;
        this.service = service;
    }

    @GetMapping("/plans")
    public List<PlanSuivi> plans(@RequestParam(required = false) String patientId) {
        return patientId == null ? plans.findAll() : plans.findByPatientId(patientId);
    }

    @GetMapping("/plans/{id}")
    public Map<String, Object> plan(@PathVariable Long id) {
        PlanSuivi p = plans.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan introuvable"));
        Map<String, Object> r = new HashMap<>();
        r.put("plan", p);
        r.put("controles", controles.findByPlanIdOrderByDatePrevueAsc(id));
        return r;
    }

    @PostMapping("/plans")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanSuivi creer(@RequestBody PlanSuivi plan) {
        return service.creer(plan);
    }

    @PutMapping("/plans/{id}/terminer")
    public PlanSuivi terminer(@PathVariable Long id) {
        PlanSuivi p = plans.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan introuvable"));
        p.setStatut("TERMINE");
        return plans.save(p);
    }

    /** Marquer un controle comme fait. body = {"resultat":"..."} */
    @PutMapping("/controles/{id}")
    public Controle realiser(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        Controle c = controles.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Controle introuvable"));
        c.setStatut("FAIT");
        c.setResultat(body == null ? null : body.get("resultat"));
        return controles.save(c);
    }

    /** Controles non realises dont la date est depassee. */
    @GetMapping("/controles/en-retard")
    public List<Controle> enRetard() {
        return controles.findByStatutAndDatePrevueBefore("A_FAIRE", LocalDate.now());
    }

    /**
     * Utilise par l'orchestrateur : le patient est-il en suivi post-hospitalisation ?
     * Renvoie aussi ses seuils personnalises.
     */
    @GetMapping("/patients/{patientId}/statut")
    public Map<String, Object> statutPatient(@PathVariable String patientId) {
        List<PlanSuivi> actifs = plans.findByPatientIdAndStatut(patientId, "ACTIF");
        Map<String, Object> r = new HashMap<>();
        r.put("patientId", patientId);
        r.put("enSuivi", !actifs.isEmpty());
        if (!actifs.isEmpty()) {
            PlanSuivi p = actifs.get(0);
            r.put("planId", p.getId());
            r.put("motifHospitalisation", p.getMotifHospitalisation());
            r.put("joursDepuisSortie", LocalDate.now().toEpochDay() - p.getDateSortie().toEpochDay());
            r.put("fcMax", p.getFcMax());
            r.put("spo2Min", p.getSpo2Min());
        }
        return r;
    }
}
