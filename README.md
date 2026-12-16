# Inventario de joyería

Aplicación de escritorio para registrar anillos, collares y pulseras, consultar sus características y mantener el inventario en Oracle. Cada pieza tiene un ID único, descripción, año, peso y estado del certificado. La tabla calcula un valor estimado multiplicando el peso en gramos por 65 000.

## Preparar el equipo

Se necesita un JDK 21 con `java` y `javac` disponibles, un escritorio gráfico y acceso a una instancia Oracle en ejecución. Para preparar la base puedes usar SQL Developer, SQL*Plus o SQLcl. Maven Wrapper descarga Maven, JavaFX y el controlador JDBC durante la primera ejecución, que requiere acceso a Internet. En IntelliJ, abre la carpeta que contiene `pom.xml`, importa el proyecto como Maven y selecciona JDK 21 como SDK del proyecto y del ejecutor Maven.

## Abrir Joyería en el computador de la sala

1. En IntelliJ, usa **Clone Repository** con `https://github.com/RidElDragon/Joyeria.git`. Si el repositorio es privado, inicia sesión con una cuenta autorizada. Espera a que Maven termine de importar las dependencias.
2. En **Run → Edit Configurations → + → Maven**, elige la carpeta del proyecto, escribe `javafx:run` en **Run** y selecciona JDK 21. Ejecuta la configuración. También puedes usar `./mvnw javafx:run` en Linux o `.\mvnw.cmd javafx:run` en Windows.
3. En la ventana de Joyería, escribe tu **usuario y contraseña de Oracle** y pulsa **Conectar**. El usuario sugerido es `joyeria`. Reemplázalo por tu cuenta de la sala.
4. El destino inicial es `localhost`, puerto `1521`, servicio `XEPDB1`. Para cambiarlo abre **Configuración de Oracle** y copia los campos **Hostname**, **Port** y **Service name** de las propiedades de tu conexión en SQL Developer. Usa `FREEPDB1` para la instalación local de Oracle Free descrita abajo. Las credenciales escritas en la ventana se usan solo durante la ejecución.
5. Al conectarse, la aplicación consulta la tabla `JOYA` y abre el inventario. Si aparece un error, puedes corregir los campos y reintentar en la misma ventana.

### Preparar la tabla con SQL Developer

Si la cuenta ya tiene la tabla actualizada, basta con conectarse. Si estás preparando un esquema nuevo, abre una hoja SQL con el mismo usuario y servicio que usarás en Joyería. Ejecuta con **F5** la línea siguiente, sustituyendo la ruta por la de tu clon. El archivo principal incluye `agregar_pulseras.sql` desde su misma carpeta.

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

Espera el mensaje `DATABASE IS READY TO USE!` y sal de los logs con Ctrl+C. Ejecuta `docker exec -it joyeria-oracle sqlplus joyeria@//localhost:1521/FREEPDB1 @/scripts/joyeria_oracle.sql`, introduce la contraseña y escribe `EXIT` al terminar. Luego abre Joyería y escribe **FREEPDB1** en el campo de servicio. En usos posteriores basta con `docker start joyeria-oracle` si está detenido. [Documentación de la imagen](https://github.com/gvenzl/oci-oracle-free)

## Preparar un servidor Oracle existente

En los ejemplos, Oracle escucha en el puerto 1521 de este equipo y el servicio es XEPDB1. Sustituye el host, puerto y nombre del servicio por los de tu instalación. Para una base nueva, entra al servicio de la PDB con un administrador (por ejemplo, `sqlplus system@//localhost:1521/XEPDB1`). Crea el esquema con una contraseña propia y concede espacio en el tablespace USERS.

```sql
CREATE USER joyeria IDENTIFIED BY "SustituirPorClavePropia";
GRANT CREATE SESSION, CREATE TABLE TO joyeria;
ALTER USER joyeria QUOTA 20M ON USERS;
```

Desde la raíz del proyecto, abre `sqlplus joyeria@//localhost:1521/XEPDB1` e introduce la contraseña. Elige **un solo procedimiento** según el estado del esquema.

| Estado | Comando en SQL*Plus o SQLcl |
|---|---|
| Esquema vacío | `@src/main/resources/db/joyeria_oracle.sql` crea la tabla, carga dos piezas de ejemplo e incluye la migración. |
| Tabla JOYA de la versión original con anillos y collares | Con la aplicación cerrada, ejecuta una vez `@src/main/resources/db/agregar_pulseras.sql`. Agrega cuatro columnas y actualiza las restricciones conservando los registros. |
| Esquema ya actualizado | Verifica con `DESC joya` que estén TIPO_CIERRE, AJUSTABLE, CANTIDAD_ESLABONES y LONGITUD_CM. |

Comprueba los datos con `SELECT id, tipo_joya, descripcion FROM joya ORDER BY id;` y cierra el cliente con `EXIT`.

## Conexión automática (opcional)

Al definir las credenciales en el entorno, la aplicación intenta abrir directamente el inventario. Si falla, muestra la ventana de conexión para corregir los datos. En una terminal Bash, dentro de la carpeta del proyecto, configura la misma conexión que usaste para preparar la base. La lectura de la contraseña oculta lo que escribes.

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
4. Vuelve a seleccionar la pieza o búscala por su ID original. Actualiza la longitud, confirma y comprueba el valor con **Consultar selección**. Elimina la pieza de prueba y verifica que la búsqueda manual indique que ya no existe.

La vista `conexion-view.fxml` recoge los datos de Oracle. `ConexionController` consulta el inventario en segundo plano y entrega a `JoyaController` el repositorio de la sesión junto con las piezas recuperadas. La vista del inventario está en `joya-view.fxml`. `JoyaController` convierte y valida las entradas del formulario y muestra los errores. Los setters de `Pulsera` también validan las reglas al construir o modificar el objeto. `JoyaDAOImpl` convierte las filas de la tabla en la subclase indicada por `tipo_joya`. El filtro trabaja sobre la lista cargada en JavaFX y respeta la ordenación de la tabla.
