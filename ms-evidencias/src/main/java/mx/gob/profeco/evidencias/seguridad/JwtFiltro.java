package mx.gob.profeco.evidencias.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

/**
 * Filtro de seguridad JAX-RS — Verificacion de firma JWT.
 *
 * Visto en clase: Manejo_de_identidad.pptx
 *
 * Mismo principio que en ms-quejas:
 * Cada nodo (Service Provider) valida la firma del JWT
 * de forma independiente, sin llamar al IdP en cada peticion.
 * Esto es posible porque ambos comparten la misma clave secreta.
 */
@Provider
@ApplicationScoped
@Priority(Priorities.AUTHENTICATION)
public class JwtFiltro implements ContainerRequestFilter {

    private static final Logger LOG = Logger.getLogger(JwtFiltro.class.getName());
    private static final String BEARER = "Bearer ";

    @ConfigProperty(name = "profeco.jwt.secret",
                    defaultValue = "profeco-sistemas-distribuidos-clave-secreta-2024-itson")
    String secret;

    @Override
    public void filter(ContainerRequestContext ctx) {
        String authHeader = ctx.getHeaderString("Authorization");

        if (authHeader == null || !authHeader.startsWith(BEARER)) {
            ctx.abortWith(Response
                .status(Response.Status.UNAUTHORIZED)
                .entity("{\"error\":\"Token JWT requerido. " +
                        "Inicie sesion en /api/auth/login\"}")
                .build());
            return;
        }

        String token = authHeader.substring(BEARER.length()).trim();

        try {
            SecretKey clave = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8));

            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            ctx.setProperty("jwt.claims",  claims);
            ctx.setProperty("jwt.usuario", claims.getSubject());
            ctx.setProperty("jwt.rol",     claims.get("rol", String.class));

            LOG.info("JWT valido - usuario: " + claims.getSubject());

        } catch (Exception e) {
            LOG.warning("JWT rechazado: " + e.getMessage());
            ctx.abortWith(Response
                .status(Response.Status.UNAUTHORIZED)
                .entity("{\"error\":\"Token invalido o expirado. " +
                        "Inicie sesion nuevamente.\"}")
                .build());
        }
    }
}
