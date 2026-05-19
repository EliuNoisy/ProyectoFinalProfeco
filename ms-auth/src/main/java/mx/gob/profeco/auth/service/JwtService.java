package mx.gob.profeco.auth.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.enterprise.context.ApplicationScoped;
import mx.gob.profeco.auth.model.Usuario;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Servicio de generacion de JWT.
 *
 * Visto en clase: Manejo_de_identidad.pptx
 *
 * Flujo SSO implementado:
 *   1. El usuario se autentica UNA sola vez en /api/auth/login
 *   2. Este servicio genera un JWT firmado con HMAC-SHA256 (HS256)
 *      - igual al algoritmo explicado en la presentacion (alg: HS256)
 *   3. El token contiene claims: sub (usuario), rol, ciudadanoId
 *   4. El cliente adjunta el token en cada peticion:
 *      Authorization: Bearer <token>
 *   5. NGINX valida que el header exista antes de enrutar
 *      a los microservicios protegidos
 *
 * El uso de HS256 corresponde exactamente a lo explicado en clase:
 * "HMAC que genera un hash con SHA256 utilizando una clave privada"
 */
@ApplicationScoped
public class JwtService {

    // Clave secreta compartida - se configura en application.properties
    // En produccion usaria RS256 con clave publica/privada (como Keycloak)
    @ConfigProperty(name = "profeco.jwt.secret",
                    defaultValue = "profeco-sistemas-distribuidos-clave-secreta-2024")
    String secret;

    // Tiempo de vida del token: 8 horas (en ms)
    @ConfigProperty(name = "profeco.jwt.expiracion-ms", defaultValue = "28800000")
    long expiracionMs;

    /**
     * Genera un JWT firmado para el usuario autenticado.
     *
     * Claims incluidos (payload del token):
     *   - sub       : nombre de usuario (subject)
     *   - rol       : CIUDADANO | FUNCIONARIO
     *   - ciudadanoId: id del ciudadano (solo si rol=CIUDADANO)
     *   - userId    : id del usuario en la BD
     *   - iat       : issued at (fecha de emision)
     *   - exp       : expiration (fecha de expiracion)
     */
    public String generarToken(Usuario usuario) {
        SecretKey clave = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
                .subject(usuario.getUsuario())
                .claim("rol",         usuario.getRol())
                .claim("userId",      usuario.getId())
                .claim("ciudadanoId", usuario.getCiudadanoId())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiracionMs))
                .signWith(clave)
                .compact();
    }
}
