package com.example.joyeria.db;

import com.example.joyeria.exception.JoyaException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBConnection {
    private static final String DEFAULT_URL = "jdbc:oracle:thin:@localhost:1521/XEPDB1";
    private static final String DEFAULT_USER = "joyeria";
    private static final String DEFAULT_PASSWORD = "joyeria";

    private DBConnection() {
    }

    public static Connection getConnection() throws JoyaException {
        String url = System.getProperty("db.url", System.getenv().getOrDefault("JOYERIA_DB_URL", DEFAULT_URL));
        String user = System.getProperty("db.user", System.getenv().getOrDefault("JOYERIA_DB_USER", DEFAULT_USER));
        String password = System.getProperty("db.password", System.getenv().getOrDefault("JOYERIA_DB_PASSWORD", DEFAULT_PASSWORD));

        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new JoyaException("No se pudo conectar a la base de datos Oracle. Revise la conexión/configuración.", e);
        }
    }
}
