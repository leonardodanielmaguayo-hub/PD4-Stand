package modelo;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModeloTest {
    @Test
    void standSupportsAllFourStatesAndRejectsInvalidArea() {
        Stand stand = new Stand(1, "ST-001", "Zona A", 100, 10, EstadoStand.DISPONIBLE);
        for (EstadoStand estado : EstadoStand.values()) {
            stand.cambiarEstado(estado);
            assertEquals(estado, stand.getEstado());
        }
        assertThrows(NullPointerException.class, () -> stand.cambiarEstado(null));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(0, "ST-002", "Zona B", 10, 5, EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, null, "Zona B", 10, 5, EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, " ", "Zona B", 10, 5, EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, "ST-002", null, 10, 5, EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, "ST-002", " ", 10, 5, EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, "ST-002", "Zona B", -1, 5, EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, "ST-002", "Zona B", Double.NaN, 5, EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, "ST-002", "Zona B", 10, Double.POSITIVE_INFINITY,
                        EstadoStand.DISPONIBLE));
        assertThrows(IllegalArgumentException.class,
                () -> new Stand(2, "ST-002", "Zona B", 10, 0, EstadoStand.DISPONIBLE));
        assertThrows(NullPointerException.class,
                () -> new Stand(2, "ST-002", "Zona B", 10, 5, null));
    }

    @Test
    void editorialValidatesEveryRequiredValue() {
        assertThrows(IllegalArgumentException.class, () -> new Editorial(0, "Name", "Contact", 0));
        assertThrows(IllegalArgumentException.class, () -> new Editorial(1, null, "Contact", 0));
        assertThrows(IllegalArgumentException.class, () -> new Editorial(1, " ", "Contact", 0));
        assertThrows(IllegalArgumentException.class, () -> new Editorial(1, "Name", null, 0));
        assertThrows(IllegalArgumentException.class, () -> new Editorial(1, "Name", " ", 0));
        assertThrows(IllegalArgumentException.class, () -> new Editorial(1, "Name", "Contact", -1));
        assertThrows(IllegalArgumentException.class,
                () -> new Editorial(1, "Name", "Contact", Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> new Editorial(1, "Name", "Contact", Double.POSITIVE_INFINITY));
    }

    @Test
    void reservationAndMessageValidateAndFormatTimestamps() {
        Editorial editorial = new Editorial(1, "UADY", "Contacto", 1000);
        Stand stand = new Stand(1, "ST-001", "Zona A", 100, 10, EstadoStand.DISPONIBLE);
        LocalDateTime inicio = LocalDateTime.of(2026, 1, 1, 10, 0);
        Reserva reserva = new Reserva(0, stand, editorial, inicio, inicio.plusHours(2), 100, "ACTIVA");
        Mensaje mensaje = new Mensaje(inicio, "Vence: " + reserva.getFechaVencimiento());

        assertTrue(mensaje.toString().contains("2026-01-01 10:00"));
        assertThrows(IllegalArgumentException.class,
                () -> new Reserva(0, stand, editorial, inicio, inicio.minusHours(1), 100, "ACTIVA"));
        assertThrows(IllegalArgumentException.class,
                () -> new Reserva(-1, stand, editorial, inicio, inicio, 100, "ACTIVA"));
        assertThrows(IllegalArgumentException.class,
                () -> new Reserva(0, stand, editorial, inicio, inicio, -1, "ACTIVA"));
        assertThrows(IllegalArgumentException.class,
                () -> new Reserva(0, stand, editorial, inicio, inicio, Double.NaN, "ACTIVA"));
        assertThrows(IllegalArgumentException.class,
                () -> new Reserva(0, stand, editorial, null, inicio, 100, "ACTIVA"));
        assertThrows(IllegalArgumentException.class,
                () -> new Reserva(0, stand, editorial, inicio, null, 100, "ACTIVA"));
        assertThrows(NullPointerException.class,
                () -> new Reserva(0, null, editorial, inicio, inicio, 100, "ACTIVA"));
        assertThrows(NullPointerException.class,
                () -> new Reserva(0, stand, null, inicio, inicio, 100, "ACTIVA"));
        Reserva identificada = new Reserva(5, stand, editorial, inicio, inicio, 100, "ACTIVA");
        assertThrows(IllegalStateException.class, () -> identificada.asignarId(6));
        Reserva sinId = new Reserva(0, stand, editorial, inicio, inicio, 100, "ACTIVA");
        assertThrows(IllegalStateException.class, () -> sinId.asignarId(0));
        sinId.asignarId(1);
        assertEquals(1, sinId.getId());
        assertThrows(IllegalArgumentException.class,
                () -> reserva.cambiarEstadoReserva("INVALIDO"));
        assertThrows(IllegalArgumentException.class,
                () -> reserva.cambiarEstadoReserva(null));
        assertThrows(NullPointerException.class, () -> new Mensaje(null, "Contenido"));
        assertThrows(IllegalArgumentException.class, () -> new Mensaje(inicio, " "));
    }
}
