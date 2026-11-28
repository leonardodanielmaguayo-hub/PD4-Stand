package modelo;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Objects;

public abstract class SujetoObservado {
    private final CopyOnWriteArrayList<Observer> observadores = new CopyOnWriteArrayList<>();

    // Observer lets reservation and state-change events reach message subscribers without coupling entities to output.
    public final void agregarObservador(Observer observador) {
        observadores.addIfAbsent(Objects.requireNonNull(observador, "El observador es obligatorio."));
    }

    public final void quitarObservador(Observer observador) {
        observadores.remove(observador);
    }

    protected final void notificarObservadores(Mensaje mensaje) {
        for (Observer observador : observadores) {
            observador.actualizar(mensaje);
        }
    }
}
