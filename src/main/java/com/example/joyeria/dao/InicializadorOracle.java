package com.example.joyeria.dao;

import com.example.joyeria.exception.JoyaException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

final class InicializadorOracle {
    // ORA-00942 por sí solo también puede indicar falta de acceso a un objeto existente.
    private static final String ESTADO = """
            SELECT SYS_CONTEXT('USERENV', 'SESSION_USER') usuario,
                   SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA') esquema,
                   (SELECT COUNT(*) FROM sys.user_objects WHERE object_name = 'JOYA')
                     + (SELECT COUNT(*) FROM sys.all_synonyms
                        WHERE owner = 'PUBLIC' AND synonym_name = 'JOYA') objetos,
                   (SELECT COUNT(*) FROM sys.session_privs
                     WHERE privilege IN ('CREATE TABLE', 'CREATE ANY TABLE')) puede_crear,
                   (SELECT COUNT(*) FROM sys.session_privs WHERE privilege = 'UNLIMITED TABLESPACE')
                     + (SELECT COUNT(*) FROM sys.user_ts_quotas
                        WHERE tablespace_name = (SELECT default_tablespace FROM sys.user_users)
                          AND (max_bytes = -1 OR max_bytes > bytes)) tiene_espacio
            FROM sys.dual
            """;

    private InicializadorOracle() {}

    record Estado(String usuario, String esquema, boolean ocupado, boolean puedeCrear, boolean tieneEspacio) {
        void validar() throws JoyaException {
            if (usuario == null || !usuario.equals(esquema)) {
                throw new JoyaException("Para inicializar JOYA conéctate con el propietario del esquema.");
            }
            if (ocupado) {
                throw new JoyaException("Ya existe un objeto llamado JOYA. Revisa el acceso y vuelve a conectar.");
            }
            if (!puedeCrear) {
                throw new JoyaException("Falta JOYA. Solicita al administrador el permiso CREATE TABLE para tu usuario.");
            }
            if (!tieneEspacio) {
                throw new JoyaException("Falta espacio asignado. Solicita cuota en tu tablespace predeterminado.");
            }
        }
    }

    static String verificar(Connection conexion) throws SQLException, JoyaException {
        try (var consulta = conexion.prepareStatement(ESTADO);
             var datos = consulta.executeQuery()) {
            if (!datos.next()) throw new JoyaException("No se pudo identificar el esquema de Oracle.");
            Estado estado = new Estado(datos.getString("usuario"), datos.getString("esquema"),
                    datos.getInt("objetos") > 0, datos.getInt("puede_crear") > 0, datos.getInt("tiene_espacio") > 0);
            estado.validar();
            return estado.esquema();
        }
    }

    static void inicializar(Connection conexion) throws SQLException, JoyaException {
        String crear = leerSentencia("crear_joya.sql");
        String ejemplos = leerSentencia("ejemplos_joya.sql");
        // Volver a comprobar después de la confirmación, en la misma sesión que crea la tabla.
        verificar(conexion);
        conexion.setAutoCommit(false);
        try (var sentencia = conexion.createStatement()) {
            sentencia.executeUpdate(crear);
            // Oracle confirma el DDL por separado. Los dos ejemplos forman una sola inserción.
            try {
                sentencia.executeUpdate(ejemplos);
                conexion.commit();
            } catch (SQLException e) {
                conexion.rollback();
                throw new JoyaException("JOYA ya se creó. No se pudo confirmar la carga de ejemplos. " +
                        "Pulsa Conectar para revisar el inventario.", e);
            }
        }
    }

    static String leerSentencia(String recurso) throws JoyaException {
        try (var entrada = InicializadorOracle.class.getResourceAsStream("/db/" + recurso)) {
            if (entrada == null) throw new JoyaException("Falta el recurso de instalación " + recurso);
            String sql = new String(entrada.readAllBytes(), StandardCharsets.UTF_8).strip();
            if (sql.length() < 2 || sql.indexOf(';') != sql.length() - 1) {
                throw new JoyaException("Se esperaba una sola sentencia en " + recurso);
            }
            return sql.substring(0, sql.length() - 1);
        } catch (IOException e) {
            throw new JoyaException("No se pudo leer " + recurso, e);
        }
    }
}
