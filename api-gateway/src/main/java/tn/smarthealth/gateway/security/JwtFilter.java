package tn.smarthealth.gateway.security;

import io.jsonwebtoken.Claims;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtre applique a TOUTES les routes de la Gateway :
 *  - verifie le JWT (en-tete Authorization: Bearer ...)
 *  - controle d'acces simple par role
 *  - transmet l'utilisateur et son role aux services (X-User, X-Role)
 */
@Component
public class JwtFilter implements GlobalFilter, Ordered {

    private final JwtService jwt;

    public JwtFilter(JwtService jwt) {
        this.jwt = jwt;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest req = exchange.getRequest();
        String chemin = req.getURI().getPath();

        // Le WSDL reste consultable sans jeton (documentation publique)
        boolean wsdl = req.getMethod() == HttpMethod.GET && req.getURI().getQuery() != null
                && req.getURI().getQuery().toLowerCase().contains("wsdl");
        if (req.getMethod() == HttpMethod.OPTIONS || wsdl) {
            return chain.filter(exchange);
        }

        String entete = req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (entete == null || !entete.startsWith("Bearer ")) {
            return refuser(exchange, HttpStatus.UNAUTHORIZED);
        }
        try {
            Claims claims = jwt.verifier(entete.substring(7));
            String role = claims.get("role", String.class);
            if (!autorise(role, chemin)) {
                return refuser(exchange, HttpStatus.FORBIDDEN);
            }
            ServerHttpRequest requete = req.mutate()
                    .header("X-User", claims.getSubject())
                    .header("X-Role", role)
                    .build();
            return chain.filter(exchange.mutate().request(requete).build());
        } catch (Exception e) {
            return refuser(exchange, HttpStatus.UNAUTHORIZED);
        }
    }

    /** Un patient n'accede qu'a son portail et a son dossier ; les soignants accedent a tout. */
    private boolean autorise(String role, String chemin) {
        if ("PATIENT".equals(role)) {
            return chemin.startsWith("/api/portail") || chemin.startsWith("/ws");
        }
        return role != null;
    }

    private Mono<Void> refuser(ServerWebExchange exchange, HttpStatus statut) {
        exchange.getResponse().setStatusCode(statut);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
