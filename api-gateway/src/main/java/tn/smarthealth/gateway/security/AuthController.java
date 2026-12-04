package tn.smarthealth.gateway.security;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Authentification centralisee : delivre un JWT.
 * Utilisateurs de demonstration (en dur pour rester simple).
 */
@RestController
@CrossOrigin(origins = "*")
public class AuthController {

    private record Utilisateur(String motDePasse, String role, String patientId) {
    }

      public AuthController(JwtService jwt) {
        this.jwt = jwt ;
    }

    private static final Map<String, Utilisateur> UTILISATEURS = Map.of(
            "patient", new Utilisateur("patient123", "PATIENT", "P001"),
            "medecin", new Utilisateur("medecin123", "MEDECIN", ""),
            "infirmier", new Utilisateur("infirmier123", "INFIRMIER", ""),
            "admin", new Utilisateur("admin123", "ADMIN", ""));

    private final JwtService jwt;

  

    /** body = {"username":"medecin","password":"medecin123"} */
    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String nom = body.getOrDefault("username", "");
        Utilisateur u = UTILISATEURS.get(nom);
        if (u == null || !u.motDePasse().equals(body.get("password"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("erreur", "Identifiants invalides"));
        }
        Map<String, Object> r = new HashMap<>();
        r.put("token", jwt.generer(nom, u.role(), u.patientId()));
        r.put("username", nom);
        r.put("role", u.role());
        r.put("patientId", u.patientId());
        return ResponseEntity.ok(r);
    }
}
