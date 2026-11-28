package persistencia;

import modelo.Editorial;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface EditorialDAO {
    List<Editorial> listarEditoriales() throws SQLException;

    Optional<Editorial> buscarEditorial(int id) throws SQLException;

    void crearEditorial(Editorial editorial) throws SQLException;

    boolean actualizarEditorial(Editorial editorial) throws SQLException;

    boolean eliminarEditorial(int id) throws SQLException;
}
