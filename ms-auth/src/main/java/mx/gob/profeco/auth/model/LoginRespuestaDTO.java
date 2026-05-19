package mx.gob.profeco.auth.model;

/**
 * Respuesta del endpoint /api/auth/login.
 *
 * Devuelve el token JWT junto con la informacion
 * basica del usuario para que el frontend pueda
 * mostrar el nombre, rol y ciudadanoId sin
 * tener que decodificar el token manualmente.
 */
public class LoginRespuestaDTO {

    private String  token;
    private String  usuario;
    private String  rol;
    private Long    ciudadanoId;
    private Long    userId;

    public LoginRespuestaDTO() {}

    public LoginRespuestaDTO(String token, Usuario u) {
        this.token       = token;
        this.usuario     = u.getUsuario();
        this.rol         = u.getRol();
        this.ciudadanoId = u.getCiudadanoId();
        this.userId      = u.getId();
    }

    public String  getToken()       { return token; }
    public String  getUsuario()     { return usuario; }
    public String  getRol()         { return rol; }
    public Long    getCiudadanoId() { return ciudadanoId; }
    public Long    getUserId()      { return userId; }
}
