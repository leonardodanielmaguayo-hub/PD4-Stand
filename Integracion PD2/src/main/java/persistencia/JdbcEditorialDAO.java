package persistencia;

import modelo.Editorial;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcEditorialDAO implements EditorialDAO {
    private final ConexionBD conexion;

    public JdbcEditorialDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public List<Editorial> listarEditoriales() throws SQLException {
        String sql = "SELECT id AS editorial_id, nombre AS editorial_nombre, contacto, presupuesto "
                + "FROM editoriales ORDER BY nombre";
        List<Editorial> editoriales = new ArrayList<>();
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                editoriales.add(MapeadorJdbc.editorial(rs));
            }
        }
        return editoriales;
    }

    @Override
    public Optional<Editorial> buscarEditorial(int id) throws SQLException {
        String sql = "SELECT id AS editorial_id, nombre AS editorial_nombre, contacto, presupuesto "
                + "FROM editoriales WHERE id = ?";
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(MapeadorJdbc.editorial(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public void crearEditorial(Editorial editorial) throws SQLException {
        String sql = "INSERT INTO editoriales (id, nombre, contacto, presupuesto) VALUES (?, ?, ?, ?)";
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, editorial.getId());
            statement.setString(2, editorial.getNombre());
            statement.setString(3, editorial.getContacto());
            statement.setDouble(4, editorial.getPresupuesto());
            statement.executeUpdate();
        }
    }

    @Override
    public boolean actualizarEditorial(Editorial editorial) throws SQLException {
        String sql = "UPDATE editoriales SET nombre = ?, contacto = ?, presupuesto = ? WHERE id = ?";
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, editorial.getNombre());
            statement.setString(2, editorial.getContacto());
            statement.setDouble(3, editorial.getPresupuesto());
            statement.setInt(4, editorial.getId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean eliminarEditorial(int id) throws SQLException {
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM editoriales WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }
}
