package tn.smarthealth.orchestrateur.service;

import org.springframework.stereotype.Service;
import tn.smarthealth.orchestrateur.client.ServicesClient;
import tn.smarthealth.orchestrateur.model.EtapeWorkflow;
import tn.smarthealth.orchestrateur.model.Workflow;
import tn.smarthealth.orchestrateur.repository.EtapeRepository;
import tn.smarthealth.orchestrateur.repository.WorkflowRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Processus metier : prise en charge automatisee d'une alerte medicale a domicile.
 *
 *  1. Reception de l'alerte (envoyee par le service de telemetrie gRPC)
 *  2. Verification du dossier et des droits CNAM          -> SOAP
 *  3. Verification d'un suivi post-hospitalisation actif  -> REST (service supplementaire)
 *  4. Decision : ambulance (CRITIQUE) ou visite infirmiere urgente -> REST (service supplementaire)
 *  5. Reservation d'un rendez-vous d'urgence              -> REST (portail)
 *  6. Creation de la fiche d'intervention                 -> GraphQL (dashboard)
 *
 * Gestion des erreurs : chaque etape est isolee. Si un service est indisponible,
 * l'etape est notee ECHEC et le workflow continue (en urgence, on ne bloque pas la prise en charge).
 */
@Service
public class WorkflowAlerteService {

    private final ServicesClient services;
    private final WorkflowRepository workflows;
    private final EtapeRepository etapes;

    public WorkflowAlerteService(ServicesClient services, WorkflowRepository workflows, EtapeRepository etapes) {
        this.services = services;
        this.workflows = workflows;
        this.etapes = etapes;
    }

    public Map<String, Object> traiterAlerte(Map<String, Object> alerte) {
        String patientId = String.valueOf(alerte.get("patientId"));
        String niveau = String.valueOf(alerte.getOrDefault("niveau", "ELEVE")).toUpperCase();
        String type = String.valueOf(alerte.getOrDefault("type", "CONSTANTE_CRITIQUE"));
        String message = String.valueOf(alerte.getOrDefault("message", ""));

        // ---- 1. Enregistrement du workflow
        Workflow wf = new Workflow();
        wf.setId("WF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        wf.setPatientId(patientId);
        wf.setTypeAlerte(type);
        wf.setNiveau(niveau);
        wf.setMessage(message);
        wf.setStatut("EN_COURS");
        workflows.save(wf);
        Compteur c = new Compteur(wf.getId());
        c.etape("Réception de l'alerte", "gRPC -> REST", "SUCCES", libelle(type) + " : " + message);

        // ---- 2. SOAP : dossier + droits CNAM (lettre-cle V = visite a domicile)
        String couverture = "Inconnue";
        try {
            Map<String, String> droits = services.verifierDroitsCNAM(patientId, "V");
            couverture = "true".equals(droits.get("couvert"))
                    ? "Couvert CNAM à " + droits.get("tauxRemboursement") + " % (n° " + droits.get("codeVignetteCNAM") + ")"
                    : "Non couvert (affiliation CNAM inactive)";
            c.etape("Vérification du dossier et des droits CNAM", "SOAP", "SUCCES",
                    droits.get("nomComplet") + " - " + couverture);
        } catch (Exception e) {
            c.etape("Vérification du dossier et des droits CNAM", "SOAP", "ECHEC",
                    "Dossier inaccessible (service indisponible ou patient inconnu) : " + court(e));
        }

        // ---- 3. REST : suivi post-hospitalisation ? (augmente la priorite)
        String suivi = "Non";
        try {
            Map<String, Object> s = services.statutPostHospitalisation(patientId);
            if (Boolean.TRUE.equals(s.get("enSuivi"))) {
                suivi = "Oui : " + s.get("motifHospitalisation") + ", sortie il y a " + s.get("joursDepuisSortie") + " jours";
                if (!"CRITIQUE".equals(niveau)) {
                    niveau = "CRITIQUE";
                    suivi += " (priorité relevée à CRITIQUE)";
                }
            }
            c.etape("Vérification du suivi après hospitalisation", "REST", "SUCCES", suivi);
        } catch (Exception e) {
            c.etape("Vérification du suivi après hospitalisation", "REST", "ECHEC", court(e));
        }

        // ---- 4. Decision de prise en charge
        List<String> actions = new ArrayList<>();
        String visite = null;
        if ("CRITIQUE".equals(niveau)) {
            actions.add("Ambulance envoyée (SAMU 190, simulation)");
            c.etape("Envoi d'une ambulance", "interne", "SUCCES", "Demande transmise au SAMU (simulation)");
        } else {
            try {
                Map<String, Object> v = services.visiteUrgente(patientId, "Urgence : " + libelle(type));
                visite = v.get("infirmierNom") + ", " + date(v.get("dateHeure"));
                actions.add("Visite infirmière urgente");
                c.etape("Visite infirmière urgente", "REST", "SUCCES", visite);
            } catch (Exception e) {
                c.etape("Visite infirmière urgente", "REST", "ECHEC", court(e));
            }
        }

        // ---- 5. REST : rendez-vous d'urgence
        String rdv = null;
        try {
            Map<String, Object> r = services.rendezVousUrgence(patientId, "Urgence : " + libelle(type));
            rdv = r.get("medecin") + ", " + date(r.get("dateHeure"));
            actions.add("Consultation d'urgence réservée");
            c.etape("Réservation d'une consultation d'urgence", "REST", "SUCCES", rdv);
        } catch (Exception e) {
            c.etape("Réservation d'une consultation d'urgence", "REST", "ECHEC", court(e));
        }

        // ---- 6. GraphQL : fiche d'intervention sur le dashboard du medecin
        try {
            Map<String, Object> input = new HashMap<>();
            input.put("patientId", patientId);
            input.put("typeAlerte", type);
            input.put("niveau", niveau);
            input.put("message", message);
            input.put("actions", String.join(" · ", actions));
            input.put("couverture", couverture);
            input.put("rendezVous", rdv);
            input.put("visite", visite);
            input.put("suiviPostHospitalisation", suivi);
            input.put("workflowId", wf.getId());
            Map<String, Object> fiche = services.creerIntervention(input);
            c.etape("Fiche d'intervention envoyée au médecin", "GraphQL", "SUCCES", "Fiche n° " + fiche.get("id"));
        } catch (Exception e) {
            c.etape("Fiche d'intervention envoyée au médecin", "GraphQL", "ECHEC", court(e));
        }

        // ---- Fin
        wf.setNiveau(niveau);
        wf.setStatut(c.echecs == 0 ? "TERMINE" : "TERMINE_AVEC_ERREURS");
        wf.setResume(String.join(" · ", actions) + " · " + couverture);
        wf.setDateFin(LocalDateTime.now());
        workflows.save(wf);
        return details(wf.getId());
    }

    public Map<String, Object> details(String workflowId) {
        Map<String, Object> r = new HashMap<>();
        r.put("workflow", workflows.findById(workflowId).orElse(null));
        r.put("etapes", etapes.findByWorkflowIdOrderByOrdreAsc(workflowId));
        return r;
    }

    /** Nom lisible d'un type d'alerte. */
    private static String libelle(String type) {
        return switch (type) {
            case "TACHYCARDIE" -> "rythme cardiaque trop rapide";
            case "BRADYCARDIE" -> "rythme cardiaque trop lent";
            case "DETRESSE_RESPIRATOIRE" -> "détresse respiratoire";
            case "HYPOTENSION" -> "tension trop basse";
            case "HYPERTENSION" -> "tension trop élevée";
            case "HYPERTHERMIE" -> "forte fièvre";
            case "CHUTE" -> "chute détectée";
            case "SCORE_NEWS2" -> "dégradation de l'état général";
            case "TEST_MANUEL" -> "déclenchement manuel";
            default -> type.toLowerCase().replace('_', ' ');
        };
    }

    /** "2026-12-04T09:30:00" -> "04/12/2026 à 09:30" */
    private static String date(Object iso) {
        String s = String.valueOf(iso);
        if (s.length() < 16) {
            return s;
        }
        return s.substring(8, 10) + "/" + s.substring(5, 7) + "/" + s.substring(0, 4) + " à " + s.substring(11, 16);
    }

    private static String sansAccents(String texte) {
        return java.text.Normalizer.normalize(texte, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    private static String court(Exception e) {
        String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        return m.length() > 300 ? m.substring(0, 300) : m;
    }

    /** Petit outil pour numeroter et enregistrer les etapes. */
    private class Compteur {
        private final String workflowId;
        private int ordre = 0;
        private int echecs = 0;

        Compteur(String workflowId) {
            this.workflowId = workflowId;
        }

        void etape(String nom, String protocole, String statut, String detail) {
            if ("ECHEC".equals(statut)) {
                echecs++;
            }
            etapes.save(new EtapeWorkflow(workflowId, ++ordre, nom, protocole, statut, detail));
            // sans accents dans la console (affichage correct dans tous les terminaux Windows)
            System.out.println(sansAccents("[" + workflowId + "] " + ordre + ". " + nom + " (" + protocole + ") : " + statut + " - " + detail));
        }
    }
}
