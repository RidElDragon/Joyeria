package com.example.joyeria.dao;

import com.example.joyeria.dao.InicializadorOracle.Estado;
import com.example.joyeria.exception.JoyaException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InicializadorOracleTest {
    @Test
    void permiteCrearEnElEsquemaPropioConPermisoYCuota() {
        Estado libre = new Estado("ALUMNO", "ALUMNO", false, true, true);
        assertDoesNotThrow(libre::validar);
    }

    @Test
    void bloqueaNombresOcupadosAunqueElUsuarioPuedaCrear() {
        Estado ocupado = new Estado("ALUMNO", "ALUMNO", true, true, true);
        assertThrows(JoyaException.class, ocupado::validar);
    }

    @Test
    void rechazaOtroEsquema() {
        Estado ajeno = new Estado("ALUMNO", "OTRO", false, true, true);
        assertThrows(JoyaException.class, ajeno::validar);
    }

    @Test
    void informaSiFaltaElPermisoDeCreacion() {
        Estado sinPermiso = new Estado("ALUMNO", "ALUMNO", false, false, true);
        assertTrue(assertThrows(JoyaException.class, sinPermiso::validar).getMessage().contains("CREATE TABLE"));
    }

    @Test
    void informaSiFaltaCuota() {
        Estado sinCuota = new Estado("ALUMNO", "ALUMNO", false, true, false);
        assertTrue(assertThrows(JoyaException.class, sinCuota::validar).getMessage().contains("cuota"));
    }

    @Test
    void incluyeLasSentenciasParaJdbcSinComandosDeSqlPlus() throws JoyaException {
        String crear = InicializadorOracle.leerSentencia("crear_joya.sql");
        String ejemplos = InicializadorOracle.leerSentencia("ejemplos_joya.sql");
        assertTrue(crear.startsWith("CREATE TABLE joya ("));
        assertTrue(crear.contains("cantidad_eslabones"));
        assertTrue(ejemplos.startsWith("INSERT ALL"));
        assertFalse(crear.contains(";") || ejemplos.contains(";"));
        assertThrows(JoyaException.class, () -> InicializadorOracle.leerSentencia("agregar_pulseras.sql"));
    }
}
