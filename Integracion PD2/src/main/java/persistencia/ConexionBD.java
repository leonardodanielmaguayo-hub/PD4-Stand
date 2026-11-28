package persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexionBD {
    private final String url;
    private final String usuario;
    private final String contrasena;

    public ConexionBD(String url, String usuario, String contrasena) {
        if (url == null || url.isBlank() || usuario == null || usuario.isBlank()
                || contrasena == null || contrasena.isBlank()) {
            throw new IllegalArgumentException(
                    "URL, STANDS_DB_USER y STANDS_DB_PASSWORD son obligatorios.");
        }
        this.url = url;
        this.usuario = usuario;
        this.contrasena = contrasena;
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException error) {
            throw new IllegalStateException("No se encontró el controlador JDBC de PostgreSQL.", error);
        }
    }

    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, contrasena);
    }
}
