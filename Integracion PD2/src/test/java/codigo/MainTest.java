package codigo;

import controlador.SistemaController;
import modelo.EstadoStand;
import org.junit.jupiter.api.Test;
import persistencia.RepositorioMemoria;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {
    @Test
    void selectsMemoryFallbackOnlyWhenAllCredentialsAreMissing() throws SQLException {
        Main.Persistencia persistencia = Main.crearPersistencia(null, null, null);

        assertTrue(persistencia.mensaje().contains("memoria temporal"));
        assertEquals(3, persistencia.editoriales().listarEditoriales().size());
        assertEquals(3, persistencia.stands().listarStands().size());
        assertThrows(IllegalArgumentException.class,
                () -> Main.crearPersistencia("jdbc:postgresql://host/db", null, null));
    }

    @Test
    void menuRunsCrudReservationStateAndMessageWorkflows() throws SQLException {
        Main.Persistencia persistencia = Main.crearPersistencia(null, null, null);
        SistemaController sistema = new SistemaController(
                persistencia.editoriales(), persistencia.stands(), persistencia.reservas());
        GestorMensajes gestor = new GestorMensajes();
        sistema.agregarObservador(gestor);
        String opciones = "x\n99\n"
                + "1\n2\n3\n"
                + "4\n1\n1\n24\n"
                + "5\n1\n4\n"
                + "6\n1\n7\n8\n"
                + "9\n4\nEditorial Test\nContacto\n100\n"
                + "10\n4\nEditorial Actualizada\nContacto nuevo\n200\n"
                + "11\n4\n"
                + "12\n4\nST-004\nZona D\n100\n8\n1\n"
                + "13\n4\nST-004\nZona D2\n120\n9\n2\n"
                + "14\n4\n"
                + "15\n1\n2\n2026-12-01T10:00\n600\n"
                + "16\n1\n0\n";
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        PrintStream salidaOriginal = System.out;
        try (PrintStream captura = new PrintStream(salida, true, StandardCharsets.UTF_8);
             Scanner entrada = new Scanner(opciones)) {
            System.setOut(captura);
            Main.ejecutarMenu(entrada, sistema, gestor);
        } finally {
            System.setOut(salidaOriginal);
        }

        RepositorioMemoria memoria = (RepositorioMemoria) persistencia.editoriales();
        assertEquals(3, memoria.listarEditoriales().size());
        assertEquals(3, memoria.listarStands().size());
        assertTrue(memoria.listarReservas().isEmpty());
        assertEquals(EstadoStand.BLOQUEADO, sistema.buscarStand(1).getEstado());
        assertEquals(4, gestor.obtenerMensajes().size());
        assertTrue(salida.toString(StandardCharsets.UTF_8).contains("[Notificación]"));
        assertTrue(salida.toString(StandardCharsets.UTF_8).contains("Hasta luego."));
    }
}
