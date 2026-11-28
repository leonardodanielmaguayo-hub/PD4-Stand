package codigo;

import controlador.SistemaController;
import modelo.Editorial;
import modelo.EstadoStand;
import modelo.Mensaje;
import modelo.Reserva;
import modelo.Stand;
import persistencia.ConexionBD;
import persistencia.EditorialDAO;
import persistencia.JdbcEditorialDAO;
import persistencia.JdbcReservaDAO;
import persistencia.JdbcStandDAO;
import persistencia.ReservaDAO;
import persistencia.RepositorioMemoria;
import persistencia.StandDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Scanner;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        int resultado = ejecutar();
        if (resultado != 0) {
            System.exit(resultado);
        }
    }

    static int ejecutar() {
        try (Scanner entrada = new Scanner(System.in)) {
            Persistencia persistencia = crearPersistencia();
            SistemaController sistema = new SistemaController(
                    persistencia.editoriales(), persistencia.stands(), persistencia.reservas());
            GestorMensajes gestor = new GestorMensajes();
            sistema.agregarObservador(gestor);

            System.out.println(persistencia.mensaje());
            sistema.cerrarReservasVencidas();
            ejecutarMenu(entrada, sistema, gestor);
            return 0;
        } catch (SQLException | IllegalArgumentException | IllegalStateException error) {
            System.err.println("No se pudo iniciar o ejecutar el sistema: " + error.getMessage());
            return 1;
        }
    }

    private static Persistencia crearPersistencia() throws SQLException {
        return crearPersistencia(
                variable("STANDS_DB_URL", "URL"),
                variable("STANDS_DB_USER", "USER"),
                variable("STANDS_DB_PASSWORD", "PASSWORD"));
    }

    static Persistencia crearPersistencia(String url, String usuario, String contrasena)
            throws SQLException {

        boolean sinCredenciales = vacia(url) && vacia(usuario) && vacia(contrasena);
        if (sinCredenciales) {
            RepositorioMemoria memoria = new RepositorioMemoria();
            cargarDatosIniciales(memoria);
            return new Persistencia(memoria, memoria, memoria,
                    "AVISO: no hay credenciales de nube; se usa memoria temporal. Los cambios se perderán al salir.");
        }
        if (vacia(url) || vacia(usuario) || vacia(contrasena)) {
            throw new IllegalArgumentException(
                    "Configura juntas STANDS_DB_URL, STANDS_DB_USER y STANDS_DB_PASSWORD.");
        }

        ConexionBD conexion = new ConexionBD(url, usuario, contrasena);
        try (Connection connection = conexion.abrir()) {
            if (!connection.isValid(5)) {
                throw new SQLException("La conexión JDBC no pasó la validación.");
            }
        }
        return new Persistencia(
                new JdbcEditorialDAO(conexion),
                new JdbcStandDAO(conexion),
                new JdbcReservaDAO(conexion),
                "Conexión PostgreSQL en la nube establecida.");
    }

    private static void cargarDatosIniciales(RepositorioMemoria memoria) throws SQLException {
        memoria.crearEditorial(new Editorial(1, "UADY", "Sin especificar", 0));
        memoria.crearEditorial(new Editorial(2, "Larousse", "Sin especificar", 0));
        memoria.crearEditorial(new Editorial(3, "SEP", "Sin especificar", 0));
        memoria.crearStand(new Stand(1, "ST-001", "Zona A-1", 500, 10, EstadoStand.DISPONIBLE));
        memoria.crearStand(new Stand(2, "ST-002", "Zona A-2", 500, 15, EstadoStand.DISPONIBLE));
        memoria.crearStand(new Stand(3, "ST-003", "Zona B-1", 450, 20, EstadoStand.DISPONIBLE));
    }

    static void ejecutarMenu(Scanner entrada, SistemaController sistema, GestorMensajes gestor) {
        boolean continuar = true;
        while (continuar && entrada.hasNextLine()) {
            mostrarMenu();
            String opcion = entrada.nextLine().trim();
            try {
                switch (opcion) {
                    case "1" -> mostrarEditoriales(sistema);
                    case "2" -> mostrarStands(sistema);
                    case "3" -> mostrarReservas(sistema);
                    case "4" -> registrarReserva(entrada, sistema);
                    case "5" -> cambiarEstado(entrada, sistema);
                    case "6" -> sistema.cerrarReserva(leerEntero(entrada, "ID de la reserva: "));
                    case "7" -> sistema.cerrarReservasVencidas();
                    case "8" -> mostrarMensajes(gestor.obtenerMensajes());
                    case "9" -> crearEditorial(entrada, sistema);
                    case "10" -> actualizarEditorial(entrada, sistema);
                    case "11" -> sistema.eliminarEditorial(leerEntero(entrada, "ID editorial: "));
                    case "12" -> crearStand(entrada, sistema);
                    case "13" -> actualizarStand(entrada, sistema);
                    case "14" -> sistema.eliminarStand(leerEntero(entrada, "ID stand: "));
                    case "15" -> actualizarReserva(entrada, sistema);
                    case "16" -> sistema.eliminarReserva(leerEntero(entrada, "ID reserva: "));
                    case "0" -> continuar = false;
                    default -> System.out.println("Opción no válida.");
                }
            } catch (SQLException | IllegalArgumentException error) {
                System.out.println("Error: " + error.getMessage());
            }
        }
        System.out.println("Hasta luego.");
    }

    private static void mostrarMenu() {
        System.out.println("\n--- Sistema de stands ---");
        System.out.println("1. Consultar editoriales");
        System.out.println("2. Consultar stands");
        System.out.println("3. Consultar reservas");
        System.out.println("4. Registrar reserva");
        System.out.println("5. Cambiar estado de stand");
        System.out.println("6. Cerrar reserva");
        System.out.println("7. Cerrar reservas vencidas");
        System.out.println("8. Ver mensajes/notificaciones");
        System.out.println("9. Crear editorial");
        System.out.println("10. Actualizar editorial");
        System.out.println("11. Eliminar editorial");
        System.out.println("12. Crear stand");
        System.out.println("13. Actualizar stand");
        System.out.println("14. Eliminar stand");
        System.out.println("15. Actualizar reserva");
        System.out.println("16. Eliminar reserva");
        System.out.println("0. Salir");
        System.out.print("Elige una opción: ");
    }

    private static void mostrarEditoriales(SistemaController sistema) throws SQLException {
        List<Editorial> editoriales = sistema.listarEditoriales();
        System.out.println("\nEditoriales:");
        editoriales.forEach(e -> System.out.printf("#%d %s | Contacto: %s | Presupuesto: %.2f%n",
                e.getId(), e.getNombre(), e.getContacto(), e.getPresupuesto()));
        if (editoriales.isEmpty()) {
            System.out.println("No hay editoriales. En la nube, ejecuta database_cloud.sql.");
        }
    }

    private static void mostrarStands(SistemaController sistema) throws SQLException {
        List<Stand> stands = sistema.listarStands();
        System.out.println("\nStands:");
        stands.forEach(s -> imprimirStand(s));
        if (stands.isEmpty()) {
            System.out.println("No hay stands. En la nube, ejecuta database_cloud.sql.");
        }
    }

    private static void mostrarReservas(SistemaController sistema) throws SQLException {
        List<Reserva> reservas = sistema.listarReservas();
        System.out.println("\nReservas:");
        reservas.forEach(r -> System.out.printf(
                "#%d | %s | Stand %s | Editorial %s | Reserva: %s | Vence: %s | Costo: %.2f%n",
                r.getId(), r.getEstadoReserva(), r.getStand().getCodigo(),
                r.getEditorial().getNombre(), r.getFechaReserva(), r.getFechaVencimiento(),
                r.getCostoTotal()));
        if (reservas.isEmpty()) {
            System.out.println("No hay reservas registradas.");
        }
    }

    private static void imprimirStand(Stand stand) {
        System.out.printf("#%d %s | %s | Precio: %.2f | Área: %.2f m² | Estado: %s%n",
                stand.getId(), stand.getCodigo(), stand.getUbicacion(), stand.getPrecio(),
                stand.getAreaMetros(), stand.getEstado());
    }

    private static void registrarReserva(Scanner entrada, SistemaController sistema)
            throws SQLException {
        mostrarStands(sistema);
        int standId = leerEntero(entrada, "ID del stand disponible: ");
        mostrarEditoriales(sistema);
        int editorialId = leerEntero(entrada, "ID de la editorial: ");
        int horas = leerEntero(entrada, "Vigencia en horas: ");
        sistema.reservar(standId, editorialId, horas);
    }

    private static void cambiarEstado(Scanner entrada, SistemaController sistema)
            throws SQLException {
        mostrarStands(sistema);
        int standId = leerEntero(entrada, "ID del stand: ");
        System.out.println("1. DISPONIBLE  2. RESERVADO  3. OCUPADO  4. BLOQUEADO");
        int opcion = leerEntero(entrada, "Nuevo estado: ");
        if (opcion < 1 || opcion > EstadoStand.values().length) {
            throw new IllegalArgumentException("Selecciona un estado entre 1 y 4.");
        }
        sistema.cambiarEstadoStand(standId, EstadoStand.values()[opcion - 1]);
    }

    private static void crearEditorial(Scanner entrada, SistemaController sistema)
            throws SQLException {
        int id = leerEntero(entrada, "ID: ");
        String nombre = leerTexto(entrada, "Nombre: ");
        String contacto = leerTexto(entrada, "Contacto: ");
        double presupuesto = leerDouble(entrada, "Presupuesto: ");
        sistema.crearEditorial(new Editorial(id, nombre, contacto, presupuesto));
    }

    private static void actualizarEditorial(Scanner entrada, SistemaController sistema)
            throws SQLException {
        int id = leerEntero(entrada, "ID editorial: ");
        sistema.actualizarEditorial(new Editorial(id, leerTexto(entrada, "Nombre: "),
                leerTexto(entrada, "Contacto: "), leerDouble(entrada, "Presupuesto: ")));
    }

    private static void crearStand(Scanner entrada, SistemaController sistema) throws SQLException {
        sistema.crearStand(leerStand(entrada));
    }

    private static void actualizarStand(Scanner entrada, SistemaController sistema)
            throws SQLException {
        sistema.actualizarStand(leerStand(entrada));
    }

    private static Stand leerStand(Scanner entrada) {
        int id = leerEntero(entrada, "ID: ");
        String codigo = leerTexto(entrada, "Código: ");
        String ubicacion = leerTexto(entrada, "Ubicación: ");
        double precio = leerDouble(entrada, "Precio: ");
        double area = leerDouble(entrada, "Área (m²): ");
        System.out.println("1. DISPONIBLE  2. RESERVADO  3. OCUPADO  4. BLOQUEADO");
        int estado = leerEntero(entrada, "Estado: ");
        if (estado < 1 || estado > EstadoStand.values().length) {
            throw new IllegalArgumentException("Selecciona un estado entre 1 y 4.");
        }
        return new Stand(id, codigo, ubicacion, precio, area, EstadoStand.values()[estado - 1]);
    }

    private static void actualizarReserva(Scanner entrada, SistemaController sistema)
            throws SQLException {
        int id = leerEntero(entrada, "ID reserva: ");
        int editorialId = leerEntero(entrada, "ID de la nueva editorial: ");
        LocalDateTime vencimiento = LocalDateTime.parse(
                leerTexto(entrada, "Vencimiento (yyyy-MM-ddTHH:mm): "));
        double costo = leerDouble(entrada, "Costo total: ");
        sistema.actualizarReserva(id, editorialId, vencimiento, costo);
    }

    private static void mostrarMensajes(List<Mensaje> mensajes) {
        if (mensajes.isEmpty()) {
            System.out.println("No se han generado mensajes.");
            return;
        }
        mensajes.forEach(System.out::println);
    }

    private static int leerEntero(Scanner entrada, String mensaje) {
        try {
            return Integer.parseInt(leerTexto(entrada, mensaje));
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Ingresa un número entero válido.");
        }
    }

    private static double leerDouble(Scanner entrada, String mensaje) {
        try {
            double valor = Double.parseDouble(leerTexto(entrada, mensaje));
            if (!Double.isFinite(valor)) {
                throw new NumberFormatException();
            }
            return valor;
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException("Ingresa un número decimal válido.");
        }
    }

    private static String leerTexto(Scanner entrada, String mensaje) {
        System.out.print(mensaje);
        if (!entrada.hasNextLine()) {
            throw new IllegalArgumentException("La entrada terminó inesperadamente.");
        }
        return entrada.nextLine().trim();
    }

    private static String variable(String principal, String alternativa) {
        String valor = System.getenv(principal);
        return vacia(valor) ? System.getenv(alternativa) : valor;
    }

    private static boolean vacia(String valor) {
        return valor == null || valor.isBlank();
    }

    record Persistencia(EditorialDAO editoriales, StandDAO stands,
                        ReservaDAO reservas, String mensaje) {
    }
}
