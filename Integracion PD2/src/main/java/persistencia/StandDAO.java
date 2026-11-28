package persistencia;

import modelo.EstadoStand;
import modelo.Stand;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface StandDAO {
    List<Stand> listarStands() throws SQLException;

    Optional<Stand> buscarStand(int id) throws SQLException;

    void crearStand(Stand stand) throws SQLException;

    boolean actualizarStand(Stand stand) throws SQLException;

    boolean cambiarEstado(int id, EstadoStand estado) throws SQLException;

    boolean eliminarStand(int id) throws SQLException;
}
