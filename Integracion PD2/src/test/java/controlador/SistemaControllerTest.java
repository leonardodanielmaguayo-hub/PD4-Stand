package controlador;

import modelo.Editorial;
import modelo.EstadoStand;
import modelo.Mensaje;
import modelo.Reserva;
import modelo.Stand;
import persistencia.RepositorioMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SistemaControllerTest {
    private RepositorioMemoria memoria;
    private SistemaController sistema;
    private List<Mensaje> notificaciones;

    @BeforeEach
    void preparar() throws SQLException {
        memoria = new RepositorioMemoria();
        memoria.crearEditorial(new Editorial(1, "UADY", "Sin especificar", 0));
        memoria.crearStand(new Stand(1, "ST-001", "Zona A-1", 500, 10, EstadoStand.DISPONIBLE));
        sistema = new SistemaController(memoria, memoria, memoria);
        notificaciones = new ArrayList<>();
        sistema.agregarObservador(notificaciones::add);
    }

    @Test
    void reservationAndStateChangesNotifyObserversAndMaintainStandState() throws SQLException {
        Reserva reserva = sistema.reservar(1, 1, 24);

        assertEquals(EstadoStand.RESERVADO, sistema.buscarStand(1).getEstado());
        assertTrue(notificaciones.get(0).getContenido().contains("fechaReserva:"));
        assertTrue(notificaciones.get(0).getContenido().contains("fechaVencimiento:"));
        assertTrue(notificaciones.get(0).getContenido().contains("DISPONIBLE -> RESERVADO"));

        sistema.cambiarEstadoStand(1, EstadoStand.BLOQUEADO);
        assertEquals(EstadoStand.BLOQUEADO, sistema.buscarStand(1).getEstado());
        assertTrue(notificaciones.get(1).getContenido().contains("cambió de RESERVADO a BLOQUEADO"));

        sistema.cerrarReserva(reserva.getId());
        assertEquals(EstadoStand.BLOQUEADO, sistema.buscarStand(1).getEstado());
        assertEquals("CERRADA", sistema.buscarReserva(reserva.getId()).getEstadoReserva());
        assertTrue(notificaciones.get(2).getContenido().contains("fechaVencimiento/cierre:"));
    }

    @Test
    void rejectsUnavailableStandAndInvalidReservationDuration() throws SQLException {
        sistema.cambiarEstadoStand(1, EstadoStand.OCUPADO);

        assertThrows(IllegalArgumentException.class, () -> sistema.reservar(1, 1, 4));
        assertThrows(IllegalArgumentException.class, () -> sistema.reservar(1, 1, 0));
    }

    @Test
    void closesExpiredReservationsAndEmitsExpirationMessage() throws SQLException {
        LocalDateTime fecha = LocalDateTime.now().minusHours(3);
        Reserva expirada = new Reserva(0, memoria.buscarStand(1).orElseThrow(),
                memoria.buscarEditorial(1).orElseThrow(), fecha, fecha.plusHours(1), 500, "ACTIVA");
        memoria.crearReserva(expirada);

        sistema.cerrarReservasVencidas();

        assertEquals("VENCIDA", sistema.buscarReserva(expirada.getId()).getEstadoReserva());
        assertEquals(EstadoStand.DISPONIBLE, sistema.buscarStand(1).getEstado());
        assertTrue(notificaciones.get(0).getContenido().contains("fechaVencimiento:"));
    }

    @Test
    void supportsEditorialAndStandCrud() throws SQLException {
        sistema.crearEditorial(new Editorial(2, "SEP", "Sin especificar", 1000));
        assertEquals("SEP", sistema.buscarEditorial(2).getNombre());
        sistema.actualizarEditorial(new Editorial(2, "SEP Actualizada", "Contacto", 2000));
        assertEquals("SEP Actualizada", sistema.buscarEditorial(2).getNombre());
        sistema.eliminarEditorial(2);

        sistema.crearStand(new Stand(2, "ST-002", "Zona A-2", 300, 12, EstadoStand.DISPONIBLE));
        assertEquals("ST-002", sistema.buscarStand(2).getCodigo());
        sistema.actualizarStand(new Stand(2, "ST-002", "Zona B-2", 350, 12, EstadoStand.OCUPADO));
        assertEquals("Zona B-2", sistema.buscarStand(2).getUbicacion());
        assertTrue(notificaciones.get(notificaciones.size() - 1).getContenido()
                .contains("cambió de DISPONIBLE a OCUPADO"));
        sistema.eliminarStand(2);
    }

    @Test
    void updatesAndDeletesReservationsAndReportsMissingRecords() throws SQLException {
        Reserva reserva = sistema.reservar(1, 1, 12);
        LocalDateTime nuevoVencimiento = reserva.getFechaReserva().plusHours(8);

        sistema.actualizarReserva(reserva.getId(), 1, nuevoVencimiento, 700);
        assertEquals(700, sistema.buscarReserva(reserva.getId()).getCostoTotal());
        assertEquals(nuevoVencimiento,
                sistema.buscarReserva(reserva.getId()).getFechaVencimiento());

        sistema.eliminarReserva(reserva.getId());
        assertEquals(EstadoStand.DISPONIBLE, sistema.buscarStand(1).getEstado());
        assertThrows(IllegalArgumentException.class, () -> sistema.buscarEditorial(99));
        assertThrows(IllegalArgumentException.class, () -> sistema.buscarStand(99));
        assertThrows(IllegalArgumentException.class, () -> sistema.buscarReserva(99));
        assertThrows(IllegalArgumentException.class, () -> sistema.cerrarReserva(99));
    }

    @Test
    void reportsDuplicateIdsAndNamesInMemoryPersistence() throws SQLException {
        assertThrows(SQLException.class,
                () -> memoria.crearEditorial(new Editorial(2, "UADY", "Contacto", 0)));
        memoria.crearEditorial(new Editorial(2, "SEP", "Contacto", 0));
        assertThrows(SQLException.class,
                () -> memoria.actualizarEditorial(new Editorial(2, "UADY", "Contacto", 0)));
        assertThrows(SQLException.class,
                () -> memoria.crearStand(new Stand(2, "ST-001", "Zona B", 10, 5,
                        EstadoStand.DISPONIBLE)));
    }
}
