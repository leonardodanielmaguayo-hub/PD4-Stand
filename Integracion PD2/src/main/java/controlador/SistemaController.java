package controlador;

import modelo.Editorial;
import modelo.EstadoStand;
import modelo.Mensaje;
import modelo.Reserva;
import modelo.Stand;
import modelo.SujetoObservado;
import persistencia.EditorialDAO;
import persistencia.ReservaDAO;
import persistencia.StandDAO;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public final class SistemaController extends SujetoObservado {
    private final EditorialDAO editoriales;
    private final StandDAO stands;
    private final ReservaDAO reservas;

    public SistemaController(EditorialDAO editoriales, StandDAO stands, ReservaDAO reservas) {
        this.editoriales = editoriales;
        this.stands = stands;
        this.reservas = reservas;
    }

    public List<Editorial> listarEditoriales() throws SQLException {
        return editoriales.listarEditoriales();
    }

    public Editorial buscarEditorial(int id) throws SQLException {
        return editoriales.buscarEditorial(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la editorial #" + id + "."));
    }

    public void crearEditorial(Editorial editorial) throws SQLException {
        editoriales.crearEditorial(editorial);
    }

    public void actualizarEditorial(Editorial editorial) throws SQLException {
        if (!editoriales.actualizarEditorial(editorial)) {
            throw new IllegalArgumentException("No existe la editorial #" + editorial.getId() + ".");
        }
    }

    public void eliminarEditorial(int id) throws SQLException {
        if (!editoriales.eliminarEditorial(id)) {
            throw new IllegalArgumentException("No existe la editorial #" + id + ".");
        }
    }

    public List<Stand> listarStands() throws SQLException {
        return stands.listarStands();
    }

    public Stand buscarStand(int id) throws SQLException {
        return stands.buscarStand(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el stand #" + id + "."));
    }

    public void crearStand(Stand stand) throws SQLException {
        stands.crearStand(stand);
    }

    public void actualizarStand(Stand stand) throws SQLException {
        EstadoStand estadoAnterior = buscarStand(stand.getId()).getEstado();
        if (!stands.actualizarStand(stand)) {
            throw new IllegalArgumentException("No existe el stand #" + stand.getId() + ".");
        }
        if (estadoAnterior != stand.getEstado()) {
            notificarObservadores(new Mensaje(LocalDateTime.now(),
                    "Estado del stand " + stand.getCodigo() + " cambió de "
                            + estadoAnterior + " a " + stand.getEstado() + "."));
        }
    }

    public void eliminarStand(int id) throws SQLException {
        if (!stands.eliminarStand(id)) {
            throw new IllegalArgumentException("No existe el stand #" + id + ".");
        }
    }

    public List<Reserva> listarReservas() throws SQLException {
        return reservas.listarReservas();
    }

    public Reserva buscarReserva(int id) throws SQLException {
        return reservas.buscarReserva(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la reserva #" + id + "."));
    }

    public Reserva reservar(int standId, int editorialId, int horas) throws SQLException {
        if (horas <= 0) {
            throw new IllegalArgumentException("La vigencia debe ser mayor que cero horas.");
        }
        Stand stand = buscarStand(standId);
        Editorial editorial = buscarEditorial(editorialId);
        if (stand.getEstado() != EstadoStand.DISPONIBLE) {
            throw new IllegalArgumentException("El stand " + stand.getCodigo() + " no está disponible.");
        }
        LocalDateTime fecha = LocalDateTime.now();
        EstadoStand estadoAnterior = stand.getEstado();
        Reserva reserva = new Reserva(0, stand, editorial, fecha, fecha.plusHours(horas),
                stand.getPrecio(), "ACTIVA");
        reservas.crearReserva(reserva);
        stand.cambiarEstado(EstadoStand.RESERVADO);
        notificarObservadores(new Mensaje(fecha,
                "Reserva #" + reserva.getId() + " para " + editorial.getNombre()
                        + " en stand " + stand.getCodigo() + ". fechaReserva: " + fecha
                        + "; fechaVencimiento: " + reserva.getFechaVencimiento()
                        + "; estado del stand: " + estadoAnterior + " -> " + stand.getEstado() + "."));
        return reserva;
    }

    public void cambiarEstadoStand(int standId, EstadoStand nuevoEstado) throws SQLException {
        Stand stand = buscarStand(standId);
        EstadoStand anterior = stand.getEstado();
        if (!stands.cambiarEstado(standId, nuevoEstado)) {
            throw new IllegalArgumentException("No existe el stand #" + standId + ".");
        }
        stand.cambiarEstado(nuevoEstado);
        if (anterior != nuevoEstado) {
            notificarObservadores(new Mensaje(LocalDateTime.now(),
                    "Estado del stand " + stand.getCodigo() + " cambió de "
                            + anterior + " a " + nuevoEstado + "."));
        }
    }

    public void actualizarReserva(int id, int editorialId, LocalDateTime vencimiento,
                                  double costoTotal) throws SQLException {
        Reserva actual = buscarReserva(id);
        Editorial editorial = buscarEditorial(editorialId);
        Reserva actualizada = new Reserva(actual.getId(), actual.getStand(), editorial,
                actual.getFechaReserva(), vencimiento, costoTotal, actual.getEstadoReserva());
        if (!reservas.actualizarReserva(actualizada)) {
            throw new IllegalArgumentException("No existe la reserva #" + id + ".");
        }
    }

    public void cerrarReserva(int id) throws SQLException {
        Reserva reserva = buscarReserva(id);
        if (!reservas.cerrarReserva(id)) {
            throw new IllegalArgumentException("La reserva #" + id + " no está activa.");
        }
        reserva.cambiarEstadoReserva("CERRADA");
        EstadoStand estadoAnterior = reserva.getStand().getEstado();
        if (estadoAnterior == EstadoStand.RESERVADO) {
            reserva.getStand().cambiarEstado(EstadoStand.DISPONIBLE);
        }
        notificarObservadores(new Mensaje(LocalDateTime.now(),
                "Reserva #" + id + " cerrada manualmente. fechaReserva: "
                        + reserva.getFechaReserva() + "; fechaVencimiento/cierre: "
                        + reserva.getFechaVencimiento() + "; estado de stand: "
                        + estadoAnterior + " -> " + reserva.getStand().getEstado() + "."));
    }

    public void cerrarReservasVencidas() throws SQLException {
        for (Reserva reserva : reservas.cerrarVencidas(LocalDateTime.now())) {
            EstadoStand estadoAnterior = reserva.getStand().getEstado();
            if (estadoAnterior == EstadoStand.RESERVADO) {
                reserva.getStand().cambiarEstado(EstadoStand.DISPONIBLE);
            }
            notificarObservadores(new Mensaje(LocalDateTime.now(),
                    "Reserva #" + reserva.getId() + " vencida y cerrada. fechaReserva: "
                            + reserva.getFechaReserva() + "; fechaVencimiento: "
                            + reserva.getFechaVencimiento() + "; estado de stand: "
                            + estadoAnterior + " -> " + reserva.getStand().getEstado() + "."));
        }
    }

    public void eliminarReserva(int id) throws SQLException {
        if (!reservas.eliminarReserva(id)) {
            throw new IllegalArgumentException("No existe la reserva #" + id + ".");
        }
    }
}
