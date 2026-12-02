package tn.smarthealth.portail.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealth.portail.model.Patient;
import tn.smarthealth.portail.model.Prescription;
import tn.smarthealth.portail.repository.PatientRepository;
import tn.smarthealth.portail.repository.PrescriptionRepository;

import java.util.List;

@RestController
@RequestMapping("/api/portail/patients")
public class PatientController {

    private final PatientRepository patients;
    private final PrescriptionRepository prescriptions;

    public PatientController(PatientRepository patients, PrescriptionRepository prescriptions) {
        this.patients = patients;
        this.prescriptions = prescriptions;
    }

    @GetMapping
    public List<Patient> lister() {
        return patients.findAll();
    }

    @GetMapping("/{id}")
    public Patient lire(@PathVariable String id) {
        return patients.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient introuvable"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Patient creer(@RequestBody Patient p) {
        if (p.getId() == null || p.getId().isBlank()) {
            p.setId("P" + String.format("%03d", patients.count() + 1));
        }
        return patients.save(p);
    }

    /** Mise a jour du profil et des coordonnees. */
    @PutMapping("/{id}")
    public Patient modifier(@PathVariable String id, @RequestBody Patient p) {
        lire(id);
        p.setId(id);
        return patients.save(p);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String id) {
        patients.deleteById(id);
    }

    /** Historique des prescriptions / ordonnances du patient. */
    @GetMapping("/{id}/prescriptions")
    public List<Prescription> prescriptions(@PathVariable String id) {
        return prescriptions.findByPatientIdOrderByDateDesc(id);
    }
}
