# Inventario de joyería

Aplicación de escritorio para registrar anillos, collares y pulseras, consultar sus características y mantener el inventario en Oracle. Cada pieza tiene un ID único, descripción, año, peso y estado del certificado. La tabla calcula un valor estimado multiplicando el peso en gramos por 65 000.

## Preparar el equipo

Se necesita un JDK 21 con `java` y `javac` disponibles, un escritorio gráfico y acceso a una instancia Oracle en ejecución. Para preparar la base puedes usar SQL Developer, SQL*Plus o SQLcl. Maven Wrapper descarga Maven, JavaFX y el controlador JDBC durante la primera ejecución, que requiere acceso a Internet. En IntelliJ, abre la carpeta que contiene `pom.xml`, importa el proyecto como Maven y selecciona JDK 21 como SDK del proyecto y del ejecutor Maven.

## Abrir Joyería en el computador de la sala

1. En IntelliJ, usa **Clone Repository** con `https://github.com/RidElDragon/Joyeria.git`. Si el repositorio es privado, inicia sesión con una cuenta autorizada. Espera a que Maven termine de importar las dependencias.
2. Abre `Launcher.java` y pulsa **▶** junto a `main`. También puedes ejecutar el objetivo Maven `javafx:run` desde IntelliJ o usar `./mvnw javafx:run` en Linux y `.\mvnw.cmd javafx:run` en Windows. Compilar por sí solo no abre la aplicación.
3. Pulsa **Detectar configuración**. Si SQL Developer tiene guardada la conexión del curso, selecciónala y pulsa **Usar datos**. Si no hay perfiles guardados, Joyería consulta el servicio local de Oracle. Si encuentra un solo destino, rellena **Servidor**, **Puerto** y **Nombre del servicio** directamente. Si encuentra varios, elige el servicio del curso.
4. Escribe tu **usuario y contraseña de Oracle**. Reemplaza el usuario sugerido `joyeria` por tu cuenta de la sala. El detector omite el usuario y la clave de SQL Developer y solo se conecta a Oracle cuando pulsas **Conectar**.
5. Para entrar directamente al inventario en las siguientes ejecuciones, marca **Recordar conexión en este equipo** y pulsa **Conectar**. Puedes dejar la casilla desmarcada para usar tus datos solo durante esta ejecución. Si hay un error, corrige los campos y vuelve a intentarlo.
6. Si aparece **Falta la tabla JOYA en tu esquema**, comprueba que sean tu usuario y el servicio del curso. Pulsa **Inicializar base de datos**. Se creará la tabla con las 14 columnas para anillos, collares y pulseras. El inventario se abrirá con dos ejemplos, un anillo y un collar. **Cancelar** deja la base intacta.

### Qué hace la inicialización

Necesitas una cuenta en un servidor Oracle activo. El botón prepara el inventario en tu propio esquema. Si la tabla ya funciona, la aplicación muestra las joyas directamente, incluso cuando el inventario está vacío.

Si la consulta del inventario falla con `ORA-00942`, el controlador pide al repositorio y al DAO que comprueben el esquema, el nombre `JOYA`, el permiso para crear tablas y la cuota de almacenamiento. Al confirmar, el DAO repite las comprobaciones en la sesión que ejecutará el SQL. Si otro proceso ya creó la tabla, se detiene sin insertar ejemplos. La aplicación no borra ni sustituye una tabla existente.

Si te faltan permisos, pide al responsable de la base `CREATE TABLE` y cuota en el espacio predeterminado de tu cuenta. Si Oracle creó la tabla pero falló la inserción de ejemplos, pulsa **Conectar** para comprobar el inventario. Oracle confirma la creación de la tabla por separado.

### Si no aparece la conexión de la sala

En SQL Developer, haz clic derecho sobre la conexión del curso y abre **Propiedades**. En Joyería, abre **Configuración de Oracle** y copia los valores de **Hostname**, **Port** y **Service name**. Si puedes entrar desde SQL Developer y solo ves un SID, puedes consultar el servicio de esa sesión con `SELECT SYS_CONTEXT('USERENV', 'SERVICE_NAME') FROM dual;`. Si el equipo no tiene una conexión configurada, confirma esos tres datos con el profesor.

El destino inicial de Joyería es `localhost`, puerto `1521`, servicio `XEPDB1`. Usa `localhost` solo si Oracle se ejecuta en ese equipo. Para la instalación local de Oracle Free descrita abajo, el servicio es `FREEPDB1`.

El detector busca perfiles básicos de Oracle con nombre de servicio en los archivos `connections.json` y `connections.xml` de SQL Developer de escritorio. Busca en `%APPDATA%\SQL Developer\system*\o.jdeveloper.db.connection` en Windows y en `~/.sqldeveloper/system*/o.jdeveloper.db.connection` en Linux. Los perfiles TNS y los que solo tienen SID requieren configuración manual.

Para Oracle local, la detección usa `lsnrctl status` desde `ORACLE_HOME/bin` o el `PATH`. También reconoce el contenedor `joyeria-oracle` en Podman o Docker cuando su puerto de Oracle está publicado. La detección no usa tu contraseña. Si el servidor del curso está en otro equipo y no hay un perfil guardado, o si la herramienta local no está disponible, introduce el destino manualmente.

### Reabrir el inventario y olvidar la conexión

La aplicación solo guarda los datos después de poder consultar la tabla `JOYA`. Al volver a ejecutar el programa recupera la conexión y consulta Oracle de nuevo. Si falla, aparece el formulario para corregir los datos o borrar el acceso. Se recuerda una sola conexión por cuenta del sistema operativo.

**En un equipo compartido**, cualquier persona que use la misma cuenta del sistema podría entrar al inventario. Al terminar, pulsa **Olvidar conexión** en la parte superior derecha y confirma. Volverás al formulario y las piezas seguirán en Oracle. Cerrar la ventana con la X mantiene el acceso guardado.

- En Windows, la aplicación usa DPAPI con la cuenta actual y guarda los datos cifrados en `%USERPROFILE%\.joyeria\conexion.dat`. Maven descarga JNA para acceder a DPAPI.
- En Linux se necesita `/usr/bin/secret-tool` (paquete `libsecret` en Arch o `libsecret-tools` en Ubuntu) y un llavero desbloqueado compatible con Secret Service. La entrada se llama «Joyería · Conexión a Oracle».
- Si el almacenamiento protegido no está disponible, puedes conectarte manualmente. El programa avisa si no pudo guardar los datos. Las credenciales quedan fuera del repositorio.

### Alternativa manual con SQL Developer

Si usaste el botón de inicialización, omite esta sección. Para preparar un esquema vacío a mano, abre una hoja SQL con el mismo usuario y servicio que usarás en Joyería. Ejecuta con **F5** la línea siguiente, sustituyendo la ruta por la de tu clon. Mantén `crear_joya.sql` y `ejemplos_joya.sql` en la misma carpeta que el archivo principal. Joyería usa esos mismos dos archivos para inicializar desde la aplicación.

```sql
@"C:\proyectos\Joyeria\src\main\resources\db\joyeria_oracle.sql"
```

Si ya tienes la tabla de la versión original con anillos y collares, ejecuta únicamente `agregar_pulseras.sql` una vez. Para comprobar el acceso, ejecuta `SELECT id, tipo_joya, descripcion FROM joya ORDER BY id;`. Un esquema recién creado incluye un anillo y un collar.

| Mensaje | Qué revisar |
|---|---|
| ORA-01017 | Vuelve a escribir el usuario y la contraseña de Oracle. |
| ORA-12541 | Comprueba el servidor, el puerto y que el servicio de Oracle esté encendido. |
| ORA-12514 | Comprueba el nombre de servicio que aparece en SQL Developer. |
| ORA-00942 | Revisa que el usuario tenga acceso a JOYA y que estés en el esquema correcto. |
| ORA-00904 | Comprueba que JOYA tenga las cuatro columnas de pulsera antes de aplicar una migración. |
| ORA-01031 | Comprueba los permisos del usuario con el administrador. |
| ORA-01950 o ORA-01536 | Revisa la cuota asignada en el espacio de almacenamiento predeterminado. |

## Oracle local con Docker (opcional)

Si tienes Docker en ejecución, puedes preparar una instancia de desarrollo sin instalar Oracle en el sistema. Desde la raíz del proyecto, usa Bash para iniciar el contenedor con un volumen persistente y una contraseña de desarrollo de tu elección.

```bash
read -rs -p 'Contraseña del usuario joyeria: ' APP_USER_PASSWORD
echo
export APP_USER_PASSWORD
docker run -d --name joyeria-oracle -p 127.0.0.1:1521:1521 \
  -e ORACLE_RANDOM_PASSWORD=yes -e APP_USER=joyeria -e APP_USER_PASSWORD \
  -v joyeria-datos:/opt/oracle/oradata -v "$PWD/src/main/resources/db:/scripts:ro" \
  gvenzl/oracle-free:23-slim
docker logs -f joyeria-oracle
```

Espera el mensaje `DATABASE IS READY TO USE!` y sal de los logs con Ctrl+C. Abre Joyería, usa el usuario `joyeria`, la contraseña elegida y el servicio **FREEPDB1**. Pulsa **Conectar** y confirma **Inicializar base de datos** si se ofrece. En usos posteriores basta con `docker start joyeria-oracle` si está detenido. [Documentación de la imagen](https://github.com/gvenzl/oci-oracle-free)

## Preparar un servidor Oracle existente

En los ejemplos, Oracle escucha en el puerto 1521 de este equipo y el servicio es XEPDB1. Sustituye el host, puerto y nombre del servicio por los de tu instalación. Si ya tienes una cuenta del curso, omite la creación de usuario. Para preparar una cuenta nueva, entra al servicio de la PDB con un administrador (por ejemplo, `sqlplus system@//localhost:1521/XEPDB1`). Sustituye `USERS` por un tablespace existente destinado a la aplicación si tu instalación usa otro nombre.

```sql
CREATE USER joyeria IDENTIFIED BY "SustituirPorClavePropia" DEFAULT TABLESPACE USERS;
GRANT CREATE SESSION, CREATE TABLE TO joyeria;
ALTER USER joyeria QUOTA 20M ON USERS;
```

Puedes abrir Joyería e inicializar el inventario desde el formulario. Si prefieres hacerlo manualmente, desde la raíz del proyecto abre `sqlplus joyeria@//localhost:1521/XEPDB1` e introduce la contraseña. Elige **un solo procedimiento** según el estado del esquema.

| Estado | Comando en SQL*Plus o SQLcl |
|---|---|
| Esquema vacío | `@src/main/resources/db/joyeria_oracle.sql` crea la tabla completa y carga dos piezas de ejemplo. |
| Tabla JOYA de la versión original con anillos y collares | Con la aplicación cerrada, ejecuta una vez `@src/main/resources/db/agregar_pulseras.sql`. Agrega cuatro columnas y actualiza las restricciones conservando los registros. |
| Esquema ya actualizado | Verifica con `DESC joya` que estén TIPO_CIERRE, AJUSTABLE, CANTIDAD_ESLABONES y LONGITUD_CM. |

Comprueba los datos con `SELECT id, tipo_joya, descripcion FROM joya ORDER BY id;` y cierra el cliente con `EXIT`.

## Alternativa con variables de entorno

Puedes omitir esta sección si usas **Recordar conexión en este equipo**. Si proporcionas credenciales completas por propiedades JVM o variables de entorno, tienen prioridad sobre el acceso guardado. **Olvidar conexión** solo borra el acceso que guardaste desde Joyería. En una terminal Bash, dentro de la carpeta del proyecto, configura la misma conexión que usaste para preparar la base. La lectura de la contraseña oculta lo que escribes.

```bash
export JOYERIA_DB_URL='jdbc:oracle:thin:@//localhost:1521/XEPDB1'
export JOYERIA_DB_USER='joyeria'
read -rs -p 'Contraseña Oracle: ' JOYERIA_DB_PASSWORD
echo
export JOYERIA_DB_PASSWORD
./mvnw clean compile
./mvnw javafx:run
```

En IntelliJ también puedes crear una configuración **Maven**, escribir `javafx:run` en el campo de ejecución y definir esas tres variables en **Environment variables**. En Windows, los mismos objetivos se ejecutan con `.\mvnw.cmd` y las variables pueden configurarse en IntelliJ. Las propiedades JVM `db.url`, `db.user` y `db.password` tienen prioridad sobre las variables de entorno.

Si aparece un error al conectar, prueba el mismo usuario y servicio con SQL*Plus y comprueba que el listener esté activo. Si conecta pero falla al listar, usa `DESC joya` con ese usuario para verificar la tabla y las cuatro columnas de la migración.

## Demostración

1. Crea una pulsera con un ID disponible, descripción «Pulsera de plata», año 2024, peso 12,5 g, cierre «Mosquetón», ajustable «Sí», 18 eslabones y longitud 17,5 cm. Prueba primero con cero eslabones para ver el mensaje de validación. Corrige el dato y guarda.
2. Escribe «PLATA» en el filtro. La tabla y el contador se actualizan mientras escribes. Vacía el filtro para recuperar el listado completo. Puedes ordenar las filas pulsando una cabecera.
3. Selecciona la pulsera y cambia el texto del ID en el formulario sin guardar. Pulsa **Consultar selección**. El Controller usa el ID de la fila, el Repository delega en el DAO y el DAO consulta Oracle con un parámetro JDBC. La alerta muestra los datos recuperados.
4. Vuelve a seleccionar la pieza o búscala por su ID original. Actualiza la longitud y confirma. Cierra Joyería con la X y vuelve a ejecutarla. Busca el ID y comprueba la longitud con **Consultar selección**. Elimina la pieza de prueba y verifica que la búsqueda manual indique que ya no existe.
5. Si guardaste la conexión en el computador de la sala, pulsa **Olvidar conexión** y confirma antes de irte.

La vista `conexion-view.fxml` recoge los datos de Oracle. `ConexionController` consulta el inventario en segundo plano y entrega a `JoyaController` el repositorio de la sesión junto con las piezas recuperadas. La vista del inventario está en `joya-view.fxml`. `JoyaController` convierte y valida las entradas del formulario y muestra los errores. Los setters de `Pulsera` también validan las reglas al construir o modificar el objeto. `JoyaDAOImpl` convierte las filas de la tabla en la subclase indicada por `tipo_joya`. El filtro trabaja sobre la lista cargada en JavaFX y respeta la ordenación de la tabla.
