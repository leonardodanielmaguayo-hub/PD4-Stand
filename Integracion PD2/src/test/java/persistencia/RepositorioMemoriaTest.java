package persistencia;

import modelo.Editorial;
import modelo.EstadoStand;
import modelo.Reserva;
import modelo.Stand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepositorioMemoriaTest {
    private RepositorioMemoria memoria;
    private Editorial editorial;
    private Stand stand;

    @BeforeEach
    void inicializar() throws SQLException {
        memoria = new RepositorioMemoria();
        editorial = new Editorial(1, "UADY", "Contacto", 1000);
        stand = new Stand(1, "ST-001", "Zona A", 100, 10, EstadoStand.DISPONIBLE);
        memoria.crearEditorial(editorial);
        memoria.crearStand(stand);
    }

    @Test
    void handlesMissingAndExistingEditorialAndStandRecords() throws SQLException {
        assertTrue(memoria.buscarEditorial(90).isEmpty());
        assertFalse(memoria.actualizarEditorial(new Editorial(90, "Absent", "Contacto", 0)));
        assertFalse(memoria.eliminarEditorial(90));
        assertTrue(memoria.buscarStand(90).isEmpty());
        assertFalse(memoria.actualizarStand(
                new Stand(90, "ST-090", "Zona Z", 10, 2, EstadoStand.DISPONIBLE)));
        assertFalse(memoria.cambiarEstado(90, EstadoStand.OCUPADO));
        assertFalse(memoria.eliminarStand(90));
        assertEquals(1, memoria.listarEditoriales().size());
        assertEquals(1, memoria.listarStands().size());
    }

    @Test
    void enforcesUniqueIdsAndCodesAndProtectsReservedEntities() throws SQLException {
        assertThrows(SQLException.class,
                () -> memoria.crearEditorial(new Editorial(1, "Otra", "Contacto", 0)));
        assertThrows(SQLException.class,
                () -> memoria.crearStand(new Stand(2, "ST-001", "Zona B", 10, 2,
                        EstadoStand.DISPONIBLE)));

        Reserva reserva = crearReserva(LocalDateTime.now(), LocalDateTime.now().plusHours(1));
        memoria.crearReserva(reserva);
        memoria.actualizarEditorial(new Editorial(1, "UADY Actualizada", "Contacto", 1000));
        memoria.actualizarStand(
                new Stand(1, "ST-001", "Zona A actualizada", 150, 12, EstadoStand.RESERVADO));
        Reserva sincronizada = memoria.buscarReserva(reserva.getId()).orElseThrow();
        assertEquals("UADY Actualizada", sincronizada.getEditorial().getNombre());
        assertEquals("Zona A actualizada", sincronizada.getStand().getUbicacion());
        assertThrows(SQLException.class, () -> memoria.eliminarEditorial(1));
        assertThrows(SQLException.class, () -> memoria.eliminarStand(1));
        assertFalse(memoria.eliminarReserva(100));
        assertTrue(memoria.buscarReserva(100).isEmpty());
    }

    @Test
    void validatesReservationReferencesAvailabilityAndLifecycle() throws SQLException {
        LocalDateTime ahora = LocalDateTime.now();
        Reserva reserva = crearReserva(ahora, ahora.plusHours(1));
        memoria.crearReserva(reserva);
        assertEquals(1, reserva.getId());
        assertEquals(EstadoStand.RESERVADO, stand.getEstado());
        assertFalse(memoria.actualizarReserva(
                new Reserva(99, stand, editorial, ahora, ahora.plusHours(1), 100, "ACTIVA")));
        assertTrue(memoria.actualizarReserva(new Reserva(
                reserva.getId(), stand, editorial, ahora, ahora.plusHours(2), 150, "ACTIVA")));
        assertFalse(memoria.cerrarReserva(100));
        assertTrue(memoria.cerrarReserva(reserva.getId()));
        assertFalse(memoria.cerrarReserva(reserva.getId()));
        assertEquals(EstadoStand.DISPONIBLE, stand.getEstado());
        assertTrue(memoria.cerrarVencidas(ahora.plusDays(1)).isEmpty());

        memoria.cambiarEstado(1, EstadoStand.BLOQUEADO);
        Reserva bloqueada = crearReserva(ahora, ahora.plusHours(1));
        assertThrows(SQLException.class, () -> memoria.crearReserva(bloqueada));
        assertEquals(EstadoStand.BLOQUEADO, stand.getEstado());
    }

    @Test
    void expiresActiveReservationsAndOnlyFreesReservedStands() throws SQLException {
        LocalDateTime ahora = LocalDateTime.now();
        Reserva vencida = crearReserva(ahora.minusHours(2), ahora.minusHours(1));
        memoria.crearReserva(vencida);

        assertEquals(1, memoria.cerrarVencidas(ahora).size());
        assertEquals("VENCIDA", memoria.buscarReserva(vencida.getId()).orElseThrow().getEstadoReserva());
        assertEquals(EstadoStand.DISPONIBLE, stand.getEstado());

        memoria.cambiarEstado(1, EstadoStand.DISPONIBLE);
        Reserva vigente = crearReserva(ahora, ahora.plusHours(1));
        memoria.crearReserva(vigente);
        memoria.cambiarEstado(1, EstadoStand.BLOQUEADO);
        stand.cambiarEstado(EstadoStand.BLOQUEADO);
        assertTrue(memoria.eliminarReserva(vigente.getId()));
        assertEquals(EstadoStand.BLOQUEADO, stand.getEstado());
    }

    private Reserva crearReserva(LocalDateTime fecha, LocalDateTime vencimiento) {
        return new Reserva(0, stand, editorial, fecha, vencimiento, 100, "ACTIVA");
    }
}
