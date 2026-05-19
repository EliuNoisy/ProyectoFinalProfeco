package mx.gob.profeco.auth.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import mx.gob.profeco.auth.model.RegistroDTO;
import mx.gob.profeco.auth.model.LoginDTO;
import mx.gob.profeco.auth.model.LoginRespuestaDTO;
import mx.gob.profeco.auth.model.Usuario;
import mx.gob.profeco.auth.repository.UsuarioRepository;
import mx.gob.profeco.auth.service.JwtService;

import java.sql.SQLException;

/**
 * Microservicio de Autenticacion (SSO) | Puerto 8084
 *
 * Implementa el concepto de Identity Provider (IdP) visto en clase
 * (Manejo_de_identidad.pptx):
 *
 *   1. El usuario se autentica UNA sola vez aqui.
 *   2. Se genera un JWT firmado con HS256 (HMAC + SHA256).
 *      - "alg: HS256 es un algoritmo HASH llamado HMAC que genera
 *         un hash con SHA256 utilizando una clave privada" (diapositiva)
 *   3. El cliente usa ese token en TODAS las peticiones a los demas
 *      microservicios via el header: Authorization: Bearer <token>
 *   4. NGINX (API Gateway) valida la presencia del header antes de
 *      enrutar a los servicios protegidos.
 *
 * Esto cumple el principio SSO: un solo inicio de sesion valido
 * para todos los servicios del sistema.
 */
@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject UsuarioRepository usuarioRepository;
    @Inject JwtService        jwtService;

    /**
     * POST /api/auth/registro
     *
     * Registra un nuevo ciudadano y devuelve JWT inmediatamente
     * (login automatico tras el registro).
     *
     * Body esperado:
     * {
     *   "nombre":    "Juan Perez",
     *   "email":     "juan@example.com",
     *   "telefono":  "5551234567",   (opcional)
     *   "usuario":   "juan123",
     *   "password":  "miClave"
     * }
     */
    @POST
    @Path("/registro")
    public Response registro(RegistroDTO dto) {
        if (dto == null
                || esVacio(dto.getNombre())
                || esVacio(dto.getEmail())
                || esVacio(dto.getUsuario())
                || esVacio(dto.getPassword())) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity("{\"error\":\"nombre, email, usuario y password son obligatorios\"}")
                .build();
        }
        try {
            Usuario u = usuarioRepository.registrar(
                dto.getNombre(), dto.getEmail(), dto.getTelefono(),
                dto.getUsuario(), dto.getPassword()
            );
            String token = jwtService.generarToken(u);
            return Response.status(Response.Status.CREATED)
                .entity(new LoginRespuestaDTO(token, u))
                .build();
        } catch (SQLException e) {
            // El error de constraint UNIQUE en postgres contiene "unique"
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) {
                return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"El nombre de usuario ya existe. Elija otro.\"}")
                    .build();
            }
            return Response.serverError()
                .entity("{\"error\":\"" + e.getMessage() + "\"}")
                .build();
        }
    }

    private boolean esVacio(String s) {
        return s == null || s.isBlank();
    }

    /**
     * POST /api/auth/login
     *
     * Valida credenciales y devuelve un JWT si son correctas.
     * Respuesta exitosa:
     * {
     *   "token":       "eyJhbGciOiJIUzI1NiJ9...",
     *   "usuario":     "juan",
     *   "rol":         "CIUDADANO",
     *   "ciudadanoId": 1,
     *   "userId":      1
     * }
     */
    @POST
    @Path("/login")
    public Response login(LoginDTO dto) {
        if (dto == null || dto.getUsuario() == null || dto.getPassword() == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity("{\"error\":\"usuario y password son obligatorios\"}")
                .build();
        }
        try {
            Usuario u = usuarioRepository.login(dto.getUsuario(), dto.getPassword());
            if (u == null) {
                return Response.status(Response.Status.UNAUTHORIZED)
                    .entity("{\"error\":\"Credenciales incorrectas\"}")
                    .build();
            }

            // Generar JWT firmado con HS256
            // HS256 = HMAC + SHA256 con clave privada (visto en clase)
            String token = jwtService.generarToken(u);

            return Response.ok(new LoginRespuestaDTO(token, u)).build();

        } catch (SQLException e) {
            return Response.serverError()
                .entity("{\"error\":\"" + e.getMessage() + "\"}")
                .build();
        }
    }
}
