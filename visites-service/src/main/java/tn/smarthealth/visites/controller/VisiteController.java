package tn.smarthealth.visites.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealth.visites.model.Infirmier;
import tn.smarthealth.visites.model.Visite;
import tn.smarthealth.visites.repository.InfirmierRepository;
import tn.smarthealth.visites.repository.VisiteRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Planification, affectation et suivi des visites infirmieres a domicile. */
@RestController
@RequestMapping("/api/visites")
public class VisiteController {

    private final VisiteRepository visites;
    private final InfirmierRepository infirmiers;

    public VisiteController(VisiteRepository visites, InfirmierRepository infirmiers) {
        this.visites = visites;
        this.infirmiers = infirmiers;
    }

    @GetMapping
    public List<Visite> lister(@RequestParam(required = false) String patientId) {
        return patientId == null ? visites.findAllByOrderByDateHeureDesc()
                : visites.findByPatientIdOrderByDateHeureDesc(patientId);
    }

    @GetMapping("/{id}")
    public Visite lire(@PathVariable Long id) {
        return visites.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Visite introuvable"));
    }

    @GetMapping("/infirmiers")
    public List<Infirmier> infirmiers() {
        return infirmiers.findAll();
    }

    /** Ajouter un infirmier : body = {"nom":"Amine Bouazizi","zone":"Sousse"} */
    @PostMapping("/infirmiers")
    @ResponseStatus(HttpStatus.CREATED)
    public Infirmier ajouterInfirmier(@RequestBody Infirmier i) {
        if (i.getNom() == null || i.getNom().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "nom obligatoire");
        }
        i.setActif(true);
        return infirmiers.save(i);
    }

    /** Planifier une visite. Si infirmierId est absent, affectation automatique. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Visite planifier(@RequestBody Visite v) {
        if (v.getDateHeure() == null) {
            v.setDateHeure(LocalDateTime.now().plusDays(1));
        }
        Infirmier inf = v.getInfirmierId() != null
                ? infirmiers.findById(v.getInfirmierId()).orElse(null)
                : moinsCharge();
        if (inf == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aucun infirmier disponible");
        }
        v.setInfirmierId(inf.getId());
        v.setInfirmierNom(inf.getNom());
        v.setStatut("PLANIFIEE");
        return visites.save(v);
    }

    /** Visite urgente (utilisee par l'orchestrateur) : body = {"patientId":"P001","motif":"..."} */
    @PostMapping("/urgence")
    @ResponseStatus(HttpStatus.CREATED)
    public Visite urgence(@RequestBody Map<String, String> body) {
        Visite v = new Visite();
        v.setPatientId(body.get("patientId"));
        v.setMotif(body.getOrDefault("motif", "Visite urgente"));
        v.setPriorite("URGENTE");
        v.setDateHeure(LocalDateTime.now().plusMinutes(30));
        return planifier(v);
    }

    /** Suivi : changement de statut + compte rendu. body = {"statut":"TERMINEE","compteRendu":"..."} */
    @PutMapping("/{id}/statut")
    public Visite changerStatut(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Visite v = lire(id);
        if (body.get("statut") != null) {
            v.setStatut(body.get("statut"));
        }
        if (body.get("compteRendu") != null) {
            v.setCompteRendu(body.get("compteRendu"));
        }
        return visites.save(v);
    }

    @DeleteMapping("/{id}")
    public Visite annuler(@PathVariable Long id) {
        Visite v = lire(id);
        v.setStatut("ANNULEE");
        return visites.save(v);
    }

    /** Affectation simple : l'infirmier actif qui a le moins de visites planifiees. */
    private Infirmier moinsCharge() {
        return infirmiers.findByActifTrue().stream()
                .min(Comparator.comparingLong(i -> visites.countByInfirmierIdAndStatut(i.getId(), "PLANIFIEE")))
                .orElse(null);
    }
}
