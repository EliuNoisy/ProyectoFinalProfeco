package mx.gob.profeco.auth.model;

public class Usuario {
    private Long id;
    private String usuario;
    private String rol;  // CIUDADANO | FUNCIONARIO
    private Long ciudadanoId; // solo si rol=CIUDADANO

    public Usuario() {}

    public Usuario(Long id, String usuario, String rol, Long ciudadanoId) {
        this.id = id;
        this.usuario = usuario;
        this.rol = rol;
        this.ciudadanoId = ciudadanoId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public Long getCiudadanoId() { return ciudadanoId; }
    public void setCiudadanoId(Long ciudadanoId) { this.ciudadanoId = ciudadanoId; }
}
