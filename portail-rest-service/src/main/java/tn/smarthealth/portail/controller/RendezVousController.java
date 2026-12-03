package tn.smarthealth.portail.controller;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealth.portail.model.Creneau;
import tn.smarthealth.portail.model.RendezVous;
import tn.smarthealth.portail.repository.CreneauRepository;
import tn.smarthealth.portail.repository.RendezVousRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/portail")
public class RendezVousController {

    private final CreneauRepository creneaux;
    private final RendezVousRepository rendezVous;

    public RendezVousController(CreneauRepository creneaux, RendezVousRepository rendezVous) {
        this.creneaux = creneaux;
        this.rendezVous = rendezVous;
    }

    /** Creneaux encore libres (a partir de maintenant). */
    @GetMapping("/creneaux")
    public List<Creneau> creneauxDisponibles() {
        return creneaux.findByDisponibleTrueAndDebutAfterOrderByDebutAsc(LocalDateTime.now());
    }

    /**
     * Un medecin publie un nouveau creneau de consultation.
     * body = {"medecin":"Dr. Haddad","specialite":"Pneumologie","debut":"2026-12-10T10:00:00"}
     */
    @PostMapping("/creneaux")
    @ResponseStatus(HttpStatus.CREATED)
    public Creneau creerCreneau(@RequestBody Creneau c) {
        if (c.getMedecin() == null || c.getMedecin().isBlank() || c.getDebut() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "medecin et debut sont obligatoires");
        }
        c.setDisponible(true);
        return creneaux.save(c);
    }

    @GetMapping("/rendez-vous")
    public List<RendezVous> lister(@RequestParam(required = false) String patientId) {
        return patientId == null ? rendezVous.findAll() : rendezVous.findByPatientIdOrderByDateHeureDesc(patientId);
    }

    @GetMapping("/rendez-vous/{id}")
    public RendezVous lire(@PathVariable Long id) {
        return rendezVous.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous introuvable"));
    }

    /** Prise de rendez-vous sur un creneau : body = {"patientId":"P001","creneauId":3,"motif":"..."} */
    @PostMapping("/rendez-vous")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RendezVous prendre(@RequestBody RendezVous demande) {
        if (demande.getCreneauId() == null || demande.getPatientId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "patientId et creneauId sont obligatoires");
        }
        Creneau c = creneaux.findById(demande.getCreneauId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Creneau introuvable"));
        if (!c.isDisponible()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Creneau deja reserve");
        }
        c.setDisponible(false);
        creneaux.save(c);
        demande.setMedecin(c.getMedecin());
        demande.setDateHeure(c.getDebut());
        demande.setStatut("CONFIRME");
        return rendezVous.save(demande);
    }

    /** Modification : changement de creneau et/ou de motif. */
    @PutMapping("/rendez-vous/{id}")
    @Transactional
    public RendezVous modifier(@PathVariable Long id, @RequestBody RendezVous maj) {
        RendezVous rdv = lire(id);
        if (maj.getCreneauId() != null && !maj.getCreneauId().equals(rdv.getCreneauId())) {
            Creneau nouveau = creneaux.findById(maj.getCreneauId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Creneau introuvable"));
            if (!nouveau.isDisponible()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Creneau deja reserve");
            }
            liberer(rdv.getCreneauId());
            nouveau.setDisponible(false);
            creneaux.save(nouveau);
            rdv.setCreneauId(nouveau.getId());
            rdv.setMedecin(nouveau.getMedecin());
            rdv.setDateHeure(nouveau.getDebut());
        }
        if (maj.getMotif() != null) {
            rdv.setMotif(maj.getMotif());
        }
        return rendezVous.save(rdv);
    }

    /** Annulation (le creneau redevient disponible). */
    @DeleteMapping("/rendez-vous/{id}")
    @Transactional
    public RendezVous annuler(@PathVariable Long id) {
        RendezVous rdv = lire(id);
        rdv.setStatut("ANNULE");
        liberer(rdv.getCreneauId());
        return rendezVous.save(rdv);
    }

    /**
     * Rendez-vous d'urgence (utilise par l'orchestrateur) :
     * prend le premier creneau libre, sinon cree un creneau dans l'heure.
     * body = {"patientId":"P001","motif":"..."}
     */
    @PostMapping("/rendez-vous/urgence")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RendezVous urgence(@RequestBody Map<String, String> body) {
        List<Creneau> libres = creneauxDisponibles();
        Creneau c = libres.isEmpty()
                ? creneaux.save(new Creneau("Medecin de garde", "Urgences", LocalDateTime.now().plusHours(1)))
                : libres.get(0);
        c.setDisponible(false);
        creneaux.save(c);

        RendezVous rdv = new RendezVous();
        rdv.setPatientId(body.get("patientId"));
        rdv.setMotif(body.getOrDefault("motif", "Urgence"));
        rdv.setCreneauId(c.getId());
        rdv.setMedecin(c.getMedecin());
        rdv.setDateHeure(c.getDebut());
        rdv.setUrgent(true);
        return rendezVous.save(rdv);
    }

    private void liberer(Long creneauId) {
        if (creneauId != null) {
            creneaux.findById(creneauId).ifPresent(c -> {
                c.setDisponible(true);
                creneaux.save(c);
            });
        }
    }
}
