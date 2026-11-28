package persistencia;

import modelo.Reserva;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservaDAO {
    List<Reserva> listarReservas() throws SQLException;

    Optional<Reserva> buscarReserva(int id) throws SQLException;

    void crearReserva(Reserva reserva) throws SQLException;

    boolean actualizarReserva(Reserva reserva) throws SQLException;

    boolean cerrarReserva(int id) throws SQLException;

    List<Reserva> cerrarVencidas(LocalDateTime ahora) throws SQLException;

    boolean eliminarReserva(int id) throws SQLException;
}
