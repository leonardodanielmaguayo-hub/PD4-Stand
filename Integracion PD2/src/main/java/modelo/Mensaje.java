package modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class Mensaje {
    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final LocalDateTime fecha;
    private final String contenido;

    public Mensaje(LocalDateTime fecha, String contenido) {
        this.fecha = Objects.requireNonNull(fecha, "La fecha del mensaje es obligatoria.");
        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException("El contenido del mensaje es obligatorio.");
        }
        this.contenido = contenido;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getContenido() {
        return contenido;
    }

    @Override
    public String toString() {
        return "[" + fecha.format(FORMATO) + "] " + contenido;
    }
}
