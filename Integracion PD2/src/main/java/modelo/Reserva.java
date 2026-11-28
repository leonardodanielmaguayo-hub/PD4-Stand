package modelo;

import java.time.LocalDateTime;
import java.util.Objects;

public final class Reserva {
    private int id;
    private final Stand stand;
    private final Editorial editorial;
    private final LocalDateTime fechaReserva;
    private final LocalDateTime fechaVencimiento;
    private final double costoTotal;
    private String estadoReserva;

    public Reserva(int id, Stand stand, Editorial editorial, LocalDateTime fechaReserva,
                   LocalDateTime fechaVencimiento, double costoTotal, String estadoReserva) {
        if (id < 0 || !Double.isFinite(costoTotal) || costoTotal < 0
                || fechaVencimiento == null || fechaReserva == null
                || fechaVencimiento.isBefore(fechaReserva)) {
            throw new IllegalArgumentException("Los datos de la reserva no son válidos.");
        }
        this.id = id;
        this.stand = Objects.requireNonNull(stand, "El stand es obligatorio.");
        this.editorial = Objects.requireNonNull(editorial, "La editorial es obligatoria.");
        this.fechaReserva = fechaReserva;
        this.fechaVencimiento = fechaVencimiento;
        this.costoTotal = costoTotal;
        cambiarEstadoReserva(estadoReserva);
    }

    public int getId() {
        return id;
    }

    public void asignarId(int id) {
        if (this.id != 0 || id <= 0) {
            throw new IllegalStateException("El ID de reserva solo puede asignarse una vez.");
        }
        this.id = id;
    }

    public Stand getStand() {
        return stand;
    }

    public Editorial getEditorial() {
        return editorial;
    }

    public LocalDateTime getFechaReserva() {
        return fechaReserva;
    }

    public LocalDateTime getFechaVencimiento() {
        return fechaVencimiento;
    }

    public double getCostoTotal() {
        return costoTotal;
    }

    public String getEstadoReserva() {
        return estadoReserva;
    }

    public void cambiarEstadoReserva(String estadoReserva) {
        if (!"ACTIVA".equals(estadoReserva) && !"CERRADA".equals(estadoReserva)
                && !"VENCIDA".equals(estadoReserva)) {
            throw new IllegalArgumentException("El estado de reserva no es válido.");
        }
        this.estadoReserva = estadoReserva;
    }
}
