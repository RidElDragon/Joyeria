package com.example.joyeria.db;

import com.example.joyeria.exception.JoyaException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class DBConnectionTest {
    @Test
    void recuperaElDestinoCompletoYRespetaCaracteresEspeciales() throws Exception {
        String ejemplo = " á=\\#☀! ";
        DBConnection original = DBConnection.desdeFormulario("prueba", ejemplo, "db.sala", "1522", "CURSO_1");
        DBConnection leida = DBConnection.recuperar(original.serializar());

        assertEquals("prueba", leida.getUsuario());
        assertEquals("jdbc:oracle:thin:@//db.sala:1522/CURSO_1", leida.getUrl());
        assertEquals(ejemplo, propiedades(leida).getProperty("clave"));
    }

    @Test
    void rechazaUnaConexionIncompleta() {
        byte[] datos = "url=jdbc:oracle:thin:@//localhost:1521/XEPDB1\nusuario=prueba".getBytes(StandardCharsets.UTF_8);
        assertThrows(JoyaException.class, () -> DBConnection.recuperar(datos));
    }

    @Test
    void validaElPuertoTambienAlReabrir() {
        byte[] datos = "url=jdbc:oracle:thin:@//localhost:99999/XEPDB1\nusuario=a\nclave=b".getBytes(StandardCharsets.UTF_8);
        assertThrows(JoyaException.class, () -> DBConnection.recuperar(datos));
    }

    @Test
    void rechazaUnArchivoIlegible() {
        assertThrows(JoyaException.class, () -> DBConnection.recuperar(new byte[]{1, 2, 3}));
    }

    private Properties propiedades(DBConnection conexion) throws IOException {
        Properties datos = new Properties();
        datos.load(new ByteArrayInputStream(conexion.serializar()));
        return datos;
    }
}
