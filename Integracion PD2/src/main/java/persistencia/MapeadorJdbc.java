package persistencia;

import modelo.Editorial;
import modelo.EstadoStand;
import modelo.Reserva;
import modelo.Stand;

import java.sql.ResultSet;
import java.sql.SQLException;

final class MapeadorJdbc {
    private MapeadorJdbc() {
    }

    static Editorial editorial(ResultSet rs) throws SQLException {
        return new Editorial(rs.getInt("editorial_id"), rs.getString("editorial_nombre"),
                rs.getString("contacto"), rs.getDouble("presupuesto"));
    }

    static Stand stand(ResultSet rs) throws SQLException {
        return new Stand(rs.getInt("stand_id"), rs.getString("codigo"),
                rs.getString("ubicacion"), rs.getDouble("precio"),
                rs.getDouble("area"), EstadoStand.valueOf(rs.getString("estado")));
    }

    static Reserva reserva(ResultSet rs) throws SQLException {
        return new Reserva(rs.getInt("reserva_id"), stand(rs), editorial(rs),
                rs.getTimestamp("fecha_reserva").toLocalDateTime(),
                rs.getTimestamp("fecha_vencimiento").toLocalDateTime(),
                rs.getDouble("costo_total"), rs.getString("estado_reserva"));
    }
}
