package modelo;

@FunctionalInterface
public interface Observer {
    void actualizar(Mensaje mensaje);
}
