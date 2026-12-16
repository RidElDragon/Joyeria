package com.example.joyeria.db;

import com.example.joyeria.exception.JoyaException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DBConnection {
    private static final String DEFAULT_URL = "jdbc:oracle:thin:@//localhost:1521/XEPDB1";
    private static final Pattern URL_BASICA = Pattern.compile(
            "jdbc:oracle:thin:@(?://)?([^/]+):(\\d+)/([\\w.$#-]+)");

    private final String url;
    private final String usuario;
    private final String clave;

    private DBConnection(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    public static DBConnection desdeEntorno() {
        String url = System.getProperty("db.url", System.getenv().getOrDefault("JOYERIA_DB_URL", DEFAULT_URL));
        String usuario = System.getProperty("db.user", System.getenv().getOrDefault("JOYERIA_DB_USER", "joyeria"));
        String clave = System.getProperty("db.password", System.getenv().getOrDefault("JOYERIA_DB_PASSWORD", ""));
        return new DBConnection(url, usuario, clave);
    }

    public static DBConnection desdeFormulario(String usuario, String clave, String servidor, String puerto,
                                                String servicio) throws JoyaException {
        if (usuario.isBlank()) {
            throw new JoyaException("Escribe tu usuario de Oracle.");
        }
        if (clave.isEmpty()) {
            throw new JoyaException("Escribe tu contraseña de Oracle.");
        }
        int numeroPuerto = validarDestino(servidor, puerto, servicio);
        String url = "jdbc:oracle:thin:@//" + servidor + ":" + numeroPuerto + "/" + servicio;
        return new DBConnection(url, usuario, clave);
    }

    static int validarDestino(String servidor, String puerto, String servicio) throws JoyaException {
        if (!servidor.matches("[a-zA-Z0-9_.-]+|\\[[0-9a-fA-F:]+\\]")) {
            throw new JoyaException("Escribe el nombre o la dirección IP del servidor.");
        }
        int numeroPuerto = puerto.matches("[0-9]{1,5}") ? Integer.parseInt(puerto) : 0;
        if (numeroPuerto < 1 || numeroPuerto > 65535) {
            throw new JoyaException("El puerto debe ser un número entre 1 y 65535.");
        }
        if (!servicio.matches("[a-zA-Z0-9_.$#-]+")) {
            throw new JoyaException("Escribe el nombre del servicio de Oracle, por ejemplo XEPDB1.");
        }
        return numeroPuerto;
    }

    public Matcher datosUrl() {
        return URL_BASICA.matcher(url);
    }

    // Solo se serializa en memoria. ConexionGuardada protege el contenido antes de persistirlo.
    byte[] serializar() throws IOException {
        Properties datos = new Properties();
        datos.setProperty("url", url);
        datos.setProperty("usuario", usuario);
        datos.setProperty("clave", clave);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        datos.store(salida, null);
        return salida.toByteArray();
    }

    static DBConnection recuperar(byte[] contenido) throws IOException, JoyaException {
        Properties datos = new Properties();
        datos.load(new ByteArrayInputStream(contenido));
        Matcher destino = URL_BASICA.matcher(datos.getProperty("url", ""));
        if (!destino.matches()) {
            throw new JoyaException("El destino guardado no es válido.");
        }
        return desdeFormulario(datos.getProperty("usuario", ""), datos.getProperty("clave", ""),
                destino.group(1), destino.group(2), destino.group(3));
    }

    public String getUrl() {
        return url;
    }

    public String getUsuario() {
        return usuario;
    }

    public boolean tieneCredenciales() {
        return !usuario.isBlank() && !clave.isEmpty();
    }

    public static Connection getConnection() throws JoyaException {
        return desdeEntorno().abrir();
    }

    public Connection abrir() throws JoyaException {
        Properties propiedades = new Properties();
        propiedades.setProperty("user", usuario);
        propiedades.setProperty("password", clave);
        propiedades.setProperty("oracle.net.CONNECT_TIMEOUT", "5000");
        propiedades.setProperty("oracle.net.OUTBOUND_CONNECT_TIMEOUT", "10");
        try {
            return DriverManager.getConnection(url, propiedades);
        } catch (SQLException e) {
            throw new JoyaException("No se pudo conectar a Oracle. Revisa los datos de conexión.", e);
        }
    }
}
