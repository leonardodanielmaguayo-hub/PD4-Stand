# PD4-Stand

Sistema de stands en Java con arquitectura Modelo-Controlador, persistencia JDBC para PostgreSQL y un respaldo temporal en memoria cuando no se configuran credenciales. Incluye reservas, cambio de estados y notificaciones con Observer.

## Estructura

El código fuente vive en `Integracion PD2/src/main/java`, siguiendo los paquetes solicitados:

- `codigo`: `Main` y el observador de mensajes.
- `modelo`: editoriales, stands, reservas, estados, mensajes e interfaces Observer.
- `controlador`: reglas de negocio y coordinación de operaciones.
- `persistencia`: conexión, interfaces DAO, DAOs PostgreSQL y repositorio en memoria.

`Integracion PD2/src/test/java` contiene pruebas automatizadas. `database_cloud.sql`, en la raíz del repositorio, crea las tres tablas y carga las tres editoriales y los tres stands iniciales.

## Requisitos

- JDK 25.
- Apache Maven 3.10.1.
- Cuenta PostgreSQL en Supabase, Neon u otro proveedor compatible.

El proyecto utiliza Maven para resolver el controlador oficial PostgreSQL JDBC (`org.postgresql:postgresql:42.7.7`), declarado en `Integracion PD2/pom.xml`. No es necesario descargar ni agregar el `.jar` manualmente. Si se trabaja fuera de Maven:

1. Descarga `postgresql-42.7.7.jar` desde [PostgreSQL JDBC](https://jdbc.postgresql.org/download/) y guárdalo en `Integracion PD2/lib/`.
2. Crea `Integracion PD2/.vscode/settings.json` con:

   ```json
   {
     "java.project.referencedLibraries": ["lib/postgresql-42.7.7.jar"]
   }
   ```

3. En VS Code, ejecuta **Java: Clean Java Language Server Workspace** y vuelve a cargar el proyecto.

## Configuración de PostgreSQL

1. Abre `database_cloud.sql` en el editor SQL de Supabase/Neon y ejecútalo. El script crea exactamente `editoriales`, `stands` y `reservas`, e inserta UADY, Larousse, SEP y tres stands de ejemplo.
2. Desde PowerShell, configura las variables de entorno para la sesión:

   ```powershell
   $env:STANDS_DB_URL = "jdbc:postgresql://HOST:5432/BASE?sslmode=require"
   $env:STANDS_DB_USER = "USUARIO"
   $env:STANDS_DB_PASSWORD = "CONTRASENA"
   ```

   Sustituye los valores por los datos de conexión de tu proveedor. No guardes contraseñas en el código ni en el repositorio. También se aceptan `URL`, `USER` y `PASSWORD` si no están configuradas las variables con prefijo.
3. Compila y ejecuta las pruebas:

   ```powershell
   mvn -f "Integracion PD2\pom.xml" clean verify
   ```

4. Inicia el menú:

   ```powershell
   mvn -f "Integracion PD2\pom.xml" exec:java
   ```

   En VS Code, también puedes iniciar `PD4 - Sistema de stands` desde **Run and Debug**; la configuración usa `codigo.Main` y la terminal integrada para la entrada del menú.

La aplicación valida la conexión antes de iniciar. Si hay credenciales completas pero la conexión falla, informa el error y no cambia a memoria silenciosamente. Si faltan las tres variables, avisa que usa memoria temporal y que esos cambios se perderán al salir. Una configuración parcial se considera error.

Las bases SQLite históricas `stands.db` se conservan como respaldo: la aplicación actual no las utiliza y sus contenidos no son idénticos.

## Funciones

El menú permite consultar editoriales, stands y reservas; registrar reservas; cambiar cualquiera de los cuatro estados del stand; cerrar reservas manualmente o vencidas; consultar notificaciones; y crear, actualizar o eliminar registros. La creación de una reserva cambia el stand a `RESERVADO`; cerrar o vencer la reserva lo devuelve a `DISPONIBLE` solamente si aún estaba reservado.

El `SistemaController` publica eventos Observer cuando se crea una reserva, cambia un estado o se cierra/vence una reserva. `GestorMensajes` los muestra y conserva durante la ejecución, sin acoplar la salida de consola a las entidades.
