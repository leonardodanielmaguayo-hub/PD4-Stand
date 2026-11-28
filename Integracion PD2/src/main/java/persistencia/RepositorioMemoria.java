package persistencia;

import modelo.Editorial;
import modelo.EstadoStand;
import modelo.Reserva;
import modelo.Stand;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RepositorioMemoria implements EditorialDAO, StandDAO, ReservaDAO {
    private final Map<Integer, Editorial> editoriales = new LinkedHashMap<>();
    private final Map<Integer, Stand> stands = new LinkedHashMap<>();
    private final Map<Integer, Reserva> reservas = new LinkedHashMap<>();
    private int siguienteReservaId = 1;

    @Override
    public synchronized List<Editorial> listarEditoriales() {
        return new ArrayList<>(editoriales.values());
    }

    @Override
    public synchronized Optional<Editorial> buscarEditorial(int id) {
        return Optional.ofNullable(editoriales.get(id));
    }

    @Override
    public synchronized void crearEditorial(Editorial editorial) throws SQLException {
        if (editoriales.containsKey(editorial.getId()) || nombreEditorialExiste(editorial)) {
            throw new SQLException("El ID y el nombre de la editorial deben ser únicos.");
        }
        editoriales.put(editorial.getId(), editorial);
    }

    @Override
    public synchronized boolean actualizarEditorial(Editorial editorial) throws SQLException {
        if (!editoriales.containsKey(editorial.getId())) {
            return false;
        }
        if (nombreEditorialExiste(editorial)) {
            throw new SQLException("El nombre de la editorial debe ser único.");
        }
        editoriales.put(editorial.getId(), editorial);
        for (Reserva reserva : new ArrayList<>(reservas.values())) {
            if (reserva.getEditorial().getId() == editorial.getId()) {
                reservas.put(reserva.getId(), copiarReserva(reserva, reserva.getStand(), editorial));
            }
        }
        return true;
    }

    @Override
    public synchronized boolean eliminarEditorial(int id) throws SQLException {
        if (reservas.values().stream().anyMatch(r -> r.getEditorial().getId() == id)) {
            throw new SQLException("No se puede eliminar una editorial asociada a una reserva.");
        }
        return editoriales.remove(id) != null;
    }

    @Override
    public synchronized List<Stand> listarStands() {
        return new ArrayList<>(stands.values());
    }

    @Override
    public synchronized Optional<Stand> buscarStand(int id) {
        return Optional.ofNullable(stands.get(id));
    }

    @Override
    public synchronized void crearStand(Stand stand) throws SQLException {
        if (stands.containsKey(stand.getId()) || codigoStandExiste(stand)) {
            throw new SQLException("El ID y el código del stand deben ser únicos.");
        }
        stands.put(stand.getId(), stand);
    }

    @Override
    public synchronized boolean actualizarStand(Stand stand) throws SQLException {
        if (!stands.containsKey(stand.getId())) {
            return false;
        }
        if (codigoStandExiste(stand)) {
            throw new SQLException("El código del stand debe ser único.");
        }
        stands.put(stand.getId(), stand);
        for (Reserva reserva : new ArrayList<>(reservas.values())) {
            if (reserva.getStand().getId() == stand.getId()) {
                reservas.put(reserva.getId(), copiarReserva(reserva, stand, reserva.getEditorial()));
            }
        }
        return true;
    }

    @Override
    public synchronized boolean cambiarEstado(int id, EstadoStand estado) {
        Stand stand = stands.get(id);
        if (stand == null) {
            return false;
        }
        stand.cambiarEstado(estado);
        return true;
    }

    @Override
    public synchronized boolean eliminarStand(int id) throws SQLException {
        if (reservas.values().stream().anyMatch(r -> r.getStand().getId() == id)) {
            throw new SQLException("No se puede eliminar un stand con reservas registradas.");
        }
        return stands.remove(id) != null;
    }

    @Override
    public synchronized List<Reserva> listarReservas() {
        return new ArrayList<>(reservas.values());
    }

    @Override
    public synchronized Optional<Reserva> buscarReserva(int id) {
        return Optional.ofNullable(reservas.get(id));
    }

    @Override
    public synchronized void crearReserva(Reserva reserva) throws SQLException {
        Stand stand = stands.get(reserva.getStand().getId());
        Editorial editorial = editoriales.get(reserva.getEditorial().getId());
        if (stand == null || editorial == null) {
            throw new SQLException("El stand o la editorial asociados no existen.");
        }
        if (stand.getEstado() != EstadoStand.DISPONIBLE) {
            throw new SQLException("El stand ya no está disponible.");
        }
        reserva.asignarId(siguienteReservaId++);
        reservas.put(reserva.getId(), reserva);
        stand.cambiarEstado(EstadoStand.RESERVADO);
    }

    @Override
    public synchronized boolean actualizarReserva(Reserva reserva) throws SQLException {
        if (!reservas.containsKey(reserva.getId())) {
            return false;
        }
        if (!stands.containsKey(reserva.getStand().getId())
                || !editoriales.containsKey(reserva.getEditorial().getId())) {
            throw new SQLException("El stand o la editorial asociados no existen.");
        }
        reservas.put(reserva.getId(), reserva);
        return true;
    }

    @Override
    public synchronized boolean cerrarReserva(int id) {
        Reserva reserva = reservas.get(id);
        if (reserva == null || !"ACTIVA".equals(reserva.getEstadoReserva())) {
            return false;
        }
        reserva.cambiarEstadoReserva("CERRADA");
        liberarStandSiReservado(reserva);
        return true;
    }

    @Override
    public synchronized List<Reserva> cerrarVencidas(LocalDateTime ahora) {
        List<Reserva> vencidas = new ArrayList<>();
        for (Reserva reserva : reservas.values()) {
            if ("ACTIVA".equals(reserva.getEstadoReserva())
                    && !reserva.getFechaVencimiento().isAfter(ahora)) {
                reserva.cambiarEstadoReserva("VENCIDA");
                liberarStandSiReservado(reserva);
                vencidas.add(reserva);
            }
        }
        return vencidas;
    }

    @Override
    public synchronized boolean eliminarReserva(int id) {
        Reserva reserva = reservas.remove(id);
        if (reserva == null) {
            return false;
        }
        liberarStandSiReservado(reserva);
        return true;
    }

    private void liberarStandSiReservado(Reserva reserva) {
        Stand stand = stands.get(reserva.getStand().getId());
        if (stand != null && stand.getEstado() == EstadoStand.RESERVADO) {
            stand.cambiarEstado(EstadoStand.DISPONIBLE);
        }
    }

    private boolean nombreEditorialExiste(Editorial editorial) {
        return editoriales.values().stream()
                .anyMatch(existing -> existing.getId() != editorial.getId()
                        && existing.getNombre().equalsIgnoreCase(editorial.getNombre()));
    }

    private boolean codigoStandExiste(Stand stand) {
        return stands.values().stream()
                .anyMatch(existing -> existing.getId() != stand.getId()
                        && existing.getCodigo().equalsIgnoreCase(stand.getCodigo()));
    }

    private Reserva copiarReserva(Reserva reserva, Stand stand, Editorial editorial) {
        return new Reserva(reserva.getId(), stand, editorial, reserva.getFechaReserva(),
                reserva.getFechaVencimiento(), reserva.getCostoTotal(), reserva.getEstadoReserva());
    }
}
