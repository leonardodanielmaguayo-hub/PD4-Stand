package codigo;

import modelo.Mensaje;
import modelo.Observer;

import java.util.ArrayList;
import java.util.List;

public final class GestorMensajes implements Observer {
    private final List<Mensaje> mensajes = new ArrayList<>();

    @Override
    public synchronized void actualizar(Mensaje mensaje) {
        mensajes.add(mensaje);
        System.out.println("\n[Notificación] " + mensaje);
    }

    public synchronized List<Mensaje> obtenerMensajes() {
        return List.copyOf(mensajes);
    }
}
