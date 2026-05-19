package mx.gob.profeco.auth.model;

/**
 * DTO para el registro de un nuevo ciudadano.
 * Endpoint: POST /api/auth/registro
 *
 * Crea simultaneamente:
 *   - Un registro en la tabla ciudadanos (nombre, email, telefono)
 *   - Un registro en la tabla usuarios   (usuario, password, rol=CIUDADANO)
 */
public class RegistroDTO {

    private String nombre;
    private String email;
    private String telefono;
    private String usuario;
    private String password;

    public RegistroDTO() {}

    public String getNombre()   { return nombre; }
    public String getEmail()    { return email; }
    public String getTelefono() { return telefono; }
    public String getUsuario()  { return usuario; }
    public String getPassword() { return password; }

    public void setNombre(String nombre)     { this.nombre = nombre; }
    public void setEmail(String email)       { this.email = email; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public void setUsuario(String usuario)   { this.usuario = usuario; }
    public void setPassword(String password) { this.password = password; }
}
