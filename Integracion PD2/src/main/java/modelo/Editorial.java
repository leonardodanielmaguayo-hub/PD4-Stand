package modelo;

public final class Editorial {
    private final int id;
    private final String nombre;
    private final String contacto;
    private final double presupuesto;

    public Editorial(int id, String nombre, String contacto, double presupuesto) {
        if (id <= 0 || nombre == null || nombre.isBlank()
                || contacto == null || contacto.isBlank()
                || !Double.isFinite(presupuesto) || presupuesto < 0) {
            throw new IllegalArgumentException("Los datos de la editorial no son válidos.");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.contacto = contacto.trim();
        this.presupuesto = presupuesto;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getContacto() {
        return contacto;
    }

    public double getPresupuesto() {
        return presupuesto;
    }
}
