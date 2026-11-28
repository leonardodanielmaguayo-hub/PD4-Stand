package modelo;

import java.util.Objects;

public final class Stand {
    private final int id;
    private final String codigo;
    private final String ubicacion;
    private final double precio;
    private final double areaMetros;
    private EstadoStand estado;

    public Stand(int id, String codigo, String ubicacion, double precio,
                 double areaMetros, EstadoStand estado) {
        if (id <= 0 || codigo == null || codigo.isBlank()
                || ubicacion == null || ubicacion.isBlank()
                || !Double.isFinite(precio) || precio < 0
                || !Double.isFinite(areaMetros) || areaMetros <= 0) {
            throw new IllegalArgumentException("Los datos del stand no son válidos.");
        }
        this.id = id;
        this.codigo = codigo.trim();
        this.ubicacion = ubicacion.trim();
        this.precio = precio;
        this.areaMetros = areaMetros;
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio.");
    }

    public int getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public double getPrecio() {
        return precio;
    }

    public double getAreaMetros() {
        return areaMetros;
    }

    public EstadoStand getEstado() {
        return estado;
    }

    public void cambiarEstado(EstadoStand nuevoEstado) {
        estado = Objects.requireNonNull(nuevoEstado, "El estado es obligatorio.");
    }
}
