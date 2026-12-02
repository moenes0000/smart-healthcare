package tn.smarthealth.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey cle;
    private final long expirationMs;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-minutes}") long minutes) {
        this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = minutes * 60_000;
    }

    public String generer(String utilisateur, String role, String patientId) {
        return Jwts.builder()
                .subject(utilisateur)
                .claim("role", role)
                .claim("patientId", patientId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(cle)
                .compact();
    }

    /** Leve une JwtException si le jeton est invalide ou expire. */
    public Claims verifier(String jeton) {
        return Jwts.parser().verifyWith(cle).build().parseSignedClaims(jeton).getPayload();
    }
}
