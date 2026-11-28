package persistencia;

import modelo.EstadoStand;
import modelo.Reserva;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcReservaDAO implements ReservaDAO {
    private static final String CONSULTA_BASE =
            "SELECT r.id AS reserva_id, r.fecha_reserva, r.fecha_vencimiento, "
                    + "r.costo_total, r.estado_reserva, "
                    + "s.id AS stand_id, s.codigo, s.ubicacion, s.precio, s.area, s.estado, "
                    + "e.id AS editorial_id, e.nombre AS editorial_nombre, "
                    + "e.contacto, e.presupuesto "
                    + "FROM reservas r JOIN stands s ON s.id = r.stand_id "
                    + "JOIN editoriales e ON e.id = r.editorial_id ";

    private final ConexionBD conexion;

    public JdbcReservaDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public List<Reserva> listarReservas() throws SQLException {
        List<Reserva> reservas = new ArrayList<>();
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(
                     CONSULTA_BASE + "ORDER BY r.fecha_reserva DESC");
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                reservas.add(MapeadorJdbc.reserva(rs));
            }
        }
        return reservas;
    }

    @Override
    public Optional<Reserva> buscarReserva(int id) throws SQLException {
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(
                     CONSULTA_BASE + "WHERE r.id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(MapeadorJdbc.reserva(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public void crearReserva(Reserva reserva) throws SQLException {
        String actualizarStand = "UPDATE stands SET estado = 'RESERVADO' "
                + "WHERE id = ? AND estado = 'DISPONIBLE'";
        String insertar = "INSERT INTO reservas "
                + "(stand_id, editorial_id, fecha_reserva, fecha_vencimiento, costo_total, estado_reserva) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = conexion.abrir()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(actualizarStand)) {
                    statement.setInt(1, reserva.getStand().getId());
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("El stand ya no está disponible.");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        insertar, new String[]{"id"})) {
                    statement.setInt(1, reserva.getStand().getId());
                    statement.setInt(2, reserva.getEditorial().getId());
                    statement.setTimestamp(3, Timestamp.valueOf(reserva.getFechaReserva()));
                    statement.setTimestamp(4, Timestamp.valueOf(reserva.getFechaVencimiento()));
                    statement.setDouble(5, reserva.getCostoTotal());
                    statement.setString(6, reserva.getEstadoReserva());
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("La base de datos no devolvió el ID de la reserva.");
                        }
                        reserva.asignarId(keys.getInt(1));
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    @Override
    public boolean actualizarReserva(Reserva reserva) throws SQLException {
        String sql = "UPDATE reservas SET editorial_id = ?, fecha_vencimiento = ?, "
                + "costo_total = ?, estado_reserva = ? WHERE id = ?";
        try (Connection connection = conexion.abrir();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, reserva.getEditorial().getId());
            statement.setTimestamp(2, Timestamp.valueOf(reserva.getFechaVencimiento()));
            statement.setDouble(3, reserva.getCostoTotal());
            statement.setString(4, reserva.getEstadoReserva());
            statement.setInt(5, reserva.getId());
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public boolean cerrarReserva(int id) throws SQLException {
        try (Connection connection = conexion.abrir()) {
            connection.setAutoCommit(false);
            try {
                Integer standId = buscarStandId(connection, id);
                if (standId == null) {
                    connection.rollback();
                    return false;
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE reservas SET estado_reserva = 'CERRADA' "
                                + "WHERE id = ? AND estado_reserva = 'ACTIVA'")) {
                    statement.setInt(1, id);
                    if (statement.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }
                liberarStand(connection, standId);
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    @Override
    public List<Reserva> cerrarVencidas(LocalDateTime ahora) throws SQLException {
        List<Reserva> vencidas = new ArrayList<>();
        try (Connection connection = conexion.abrir()) {
            connection.setAutoCommit(false);
            try {
                String sql = CONSULTA_BASE
                        + "WHERE r.estado_reserva = 'ACTIVA' AND r.fecha_vencimiento <= ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setTimestamp(1, Timestamp.valueOf(ahora));
                    try (ResultSet rs = statement.executeQuery()) {
                        while (rs.next()) {
                            vencidas.add(MapeadorJdbc.reserva(rs));
                        }
                    }
                }
                for (Reserva reserva : vencidas) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE reservas SET estado_reserva = 'VENCIDA' "
                                    + "WHERE id = ? AND estado_reserva = 'ACTIVA'")) {
                        statement.setInt(1, reserva.getId());
                        statement.executeUpdate();
                    }
                    liberarStand(connection, reserva.getStand().getId());
                    reserva.cambiarEstadoReserva("VENCIDA");
                }
                connection.commit();
                return vencidas;
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    @Override
    public boolean eliminarReserva(int id) throws SQLException {
        try (Connection connection = conexion.abrir()) {
            connection.setAutoCommit(false);
            try {
                Integer standId = buscarStandId(connection, id);
                if (standId == null) {
                    connection.rollback();
                    return false;
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM reservas WHERE id = ?")) {
                    statement.setInt(1, id);
                    statement.executeUpdate();
                }
                liberarStand(connection, standId);
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    private Integer buscarStandId(Connection connection, int reservaId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT stand_id FROM reservas WHERE id = ?")) {
            statement.setInt(1, reservaId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private void liberarStand(Connection connection, int standId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE stands SET estado = ? WHERE id = ? AND estado = ?")) {
            statement.setString(1, EstadoStand.DISPONIBLE.name());
            statement.setInt(2, standId);
            statement.setString(3, EstadoStand.RESERVADO.name());
            statement.executeUpdate();
        }
    }
}
