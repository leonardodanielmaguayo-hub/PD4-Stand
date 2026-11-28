package persistencia;

import modelo.EstadoStand;
import modelo.Stand;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcStandDAO implements StandDAO {
    private static final String COLUMNAS =
            "SELECT id AS stand_id, codigo, ubicacion, precio, area, estado FROM stands ";
    private final ConexionBD conexion;

    public JdbcStandDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public List<Stand> listarStands() throws SQLException {
        List<Stand> stands = new ArrayList<>();
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(COLUMNAS + "ORDER BY id");
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                stands.add(MapeadorJdbc.stand(rs));
            }
        }
        return stands;
    }

    @Override
    public Optional<Stand> buscarStand(int id) throws SQLException {
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(COLUMNAS + "WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(MapeadorJdbc.stand(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public void crearStand(Stand stand) throws SQLException {
        String sql = "INSERT INTO stands (id, codigo, ubicacion, precio, area, estado) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            llenarParametros(statement, stand);
            statement.executeUpdate();
        }
    }

    @Override
    public boolean actualizarStand(Stand stand) throws SQLException {
        String sql = "UPDATE stands SET codigo = ?, ubicacion = ?, precio = ?, area = ?, estado = ? "
                + "WHERE id = ?";
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, stand.getCodigo());
            statement.setString(2, stand.getUbicacion());
            statement.setDouble(3, stand.getPrecio());
            statement.setDouble(4, stand.getAreaMetros());
            statement.setString(5, stand.getEstado().name());
            statement.setInt(6, stand.getId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean cambiarEstado(int id, EstadoStand estado) throws SQLException {
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE stands SET estado = ? WHERE id = ?")) {
            statement.setString(1, estado.name());
            statement.setInt(2, id);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean eliminarStand(int id) throws SQLException {
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM stands WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private void llenarParametros(PreparedStatement statement, Stand stand) throws SQLException {
        statement.setInt(1, stand.getId());
        statement.setString(2, stand.getCodigo());
        statement.setString(3, stand.getUbicacion());
        statement.setDouble(4, stand.getPrecio());
        statement.setDouble(5, stand.getAreaMetros());
        statement.setString(6, stand.getEstado().name());
    }
}
