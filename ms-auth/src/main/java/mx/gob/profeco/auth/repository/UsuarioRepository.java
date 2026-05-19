package mx.gob.profeco.auth.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import mx.gob.profeco.auth.model.Usuario;

import javax.sql.DataSource;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;

@ApplicationScoped
public class UsuarioRepository {

    @Inject
    DataSource dataSource;

    /**
     * Registra un nuevo ciudadano en dos pasos dentro de una transaccion:
     *   1. Inserta en la tabla ciudadanos y obtiene el id generado.
     *   2. Inserta en la tabla usuarios con rol=CIUDADANO y ciudadano_id.
     *
     * @return el Usuario creado (listo para generar JWT)
     * @throws SQLException si el nombre de usuario ya existe o error de BD
     */
    public Usuario registrar(String nombre, String email, String telefono,
                             String usuario, String password) throws SQLException {
        Connection con = dataSource.getConnection();
        con.setAutoCommit(false);
        try {
            // 1. Insertar ciudadano
            String sqlCiudadano = "INSERT INTO ciudadanos (nombre, email, telefono) " +
                                  "VALUES (?, ?, ?) RETURNING id";
            long ciudadanoId;
            try (PreparedStatement ps = con.prepareStatement(sqlCiudadano)) {
                ps.setString(1, nombre);
                ps.setString(2, email);
                ps.setString(3, telefono != null ? telefono : "");
                ResultSet rs = ps.executeQuery();
                rs.next();
                ciudadanoId = rs.getLong(1);
            }

            // 2. Insertar usuario (rol CIUDADANO) con password hasheado con BCrypt
            // BCrypt.hashpw genera un hash con salt aleatorio incluido
            String hashPassword = BCrypt.hashpw(password, BCrypt.gensalt(12));
            String sqlUsuario = "INSERT INTO usuarios (usuario, password, rol, ciudadano_id) " +
                                "VALUES (?, ?, 'CIUDADANO', ?) RETURNING id";
            long userId;
            try (PreparedStatement ps = con.prepareStatement(sqlUsuario)) {
                ps.setString(1, usuario);
                ps.setString(2, hashPassword);
                ps.setLong(3, ciudadanoId);
                ResultSet rs = ps.executeQuery();
                rs.next();
                userId = rs.getLong(1);
            }

            con.commit();
            return new Usuario(userId, usuario, "CIUDADANO", ciudadanoId);

        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    /**
     * Valida credenciales usando BCrypt para comparar el hash.
     * La contrasena nunca se compara en texto plano:
     * BCrypt.checkpw(plaintext, hash) hace la comparacion segura.
     */
    public Usuario login(String usuario, String password) throws SQLException {
        // Traer el hash almacenado para comparar con BCrypt
        String sql = "SELECT id, usuario, password, rol, ciudadano_id FROM usuarios " +
                     "WHERE usuario = ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, usuario);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return null;
            // Verificar la contrasena con BCrypt (seguro contra timing attacks)
            String hashGuardado = rs.getString("password");
            if (!BCrypt.checkpw(password, hashGuardado)) return null;
            return new Usuario(
                rs.getLong("id"),
                rs.getString("usuario"),
                rs.getString("rol"),
                rs.getObject("ciudadano_id") != null ? rs.getLong("ciudadano_id") : null
            );
        }
    }
}
