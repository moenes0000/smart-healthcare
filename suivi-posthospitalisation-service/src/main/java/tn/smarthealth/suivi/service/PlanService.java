package tn.smarthealth.suivi.service;

import org.springframework.stereotype.Service;
import tn.smarthealth.suivi.model.Controle;
import tn.smarthealth.suivi.model.PlanSuivi;
import tn.smarthealth.suivi.repository.ControleRepository;
import tn.smarthealth.suivi.repository.PlanRepository;

import java.time.LocalDate;

@Service
public class PlanService {

    private final PlanRepository plans;
    private final ControleRepository controles;

    public PlanService(PlanRepository plans, ControleRepository controles) {
        this.plans = plans;
        this.controles = controles;
    }

    /** Cree le plan et genere automatiquement les controles a J+2, J+7, J+14 et J+30. */
    public PlanSuivi creer(PlanSuivi plan) {
        if (plan.getDateSortie() == null) {
            plan.setDateSortie(LocalDate.now());
        }
        PlanSuivi p = plans.save(plan);
        int[] jours = {2, 7, 14, 30};
        String[] types = {"Appel infirmier", "Consultation de controle", "Bilan biologique", "Consultation de fin de suivi"};
        for (int i = 0; i < jours.length; i++) {
            if (jours[i] <= p.getDureeJours()) {
                controles.save(new Controle(p.getId(), p.getPatientId(), types[i], p.getDateSortie().plusDays(jours[i])));
            }
        }
        return p;
    }
}
