package tn.smarthealth.portail.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.smarthealth.portail.model.Prescription;
import tn.smarthealth.portail.repository.PrescriptionRepository;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/portail/prescriptions")
public class PrescriptionController {

    private final PrescriptionRepository prescriptions;

    public PrescriptionController(PrescriptionRepository prescriptions) {
        this.prescriptions = prescriptions;
    }

    @GetMapping
    public List<Prescription> lister(@RequestParam(required = false) String patientId) {
        return patientId == null ? prescriptions.findAll() : prescriptions.findByPatientIdOrderByDateDesc(patientId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Prescription creer(@RequestBody Prescription p) {
        if (p.getDate() == null) {
            p.setDate(LocalDate.now());
        }
        return prescriptions.save(p);
    }
}
