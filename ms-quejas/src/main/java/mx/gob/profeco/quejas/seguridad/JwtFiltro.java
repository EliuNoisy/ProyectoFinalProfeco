package mx.gob.profeco.quejas.seguridad;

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
 * "Validacion en el nodo: el SP valida la firma del JWT
 *  con la clave publica del proveedor de identidad
 *  (sin necesidad de realizar llamadas adicionales al
 *  proveedor de identidad en cada peticion)."
 *
 * Este filtro implementa exactamente ese principio:
 *   1. Extrae el token del header Authorization: Bearer <jwt>
 *   2. Verifica la firma con la misma clave secreta que uso ms-auth
 *      para firmarlo (HS256 = HMAC + SHA256)
 *   3. Si la firma es valida -> deja pasar la peticion
 *   4. Si el token es invalido, expirado o falsificado -> 401
 *
 * Esto garantiza que NINGUN token falso puede pasar,
 * incluso si alguien evade NGINX.
 *
 * @Priority(Priorities.AUTHENTICATION) -> se ejecuta antes
 * que cualquier Resource method.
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

        // Sin header -> rechazar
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
            // Verificar la firma con la misma clave secreta de ms-auth.
            // Si el token fue alterado o firmado con otra clave -> excepcion
            SecretKey clave = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8));

            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            // Pasar los claims al contexto para que el Resource
            // pueda usarlos si los necesita (ej: auditar quien hizo qué)
            ctx.setProperty("jwt.claims", claims);
            ctx.setProperty("jwt.usuario", claims.getSubject());
            ctx.setProperty("jwt.rol",     claims.get("rol", String.class));

            LOG.info("JWT valido - usuario: " + claims.getSubject()
                   + " rol: " + claims.get("rol"));

        } catch (Exception e) {
            // Token expirado, firma incorrecta, formato invalido, etc.
            LOG.warning("JWT rechazado: " + e.getMessage());
            ctx.abortWith(Response
                .status(Response.Status.UNAUTHORIZED)
                .entity("{\"error\":\"Token invalido o expirado. " +
                        "Inicie sesion nuevamente.\"}")
                .build());
        }
    }
}
