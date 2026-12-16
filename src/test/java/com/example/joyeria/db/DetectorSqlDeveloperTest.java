package com.example.joyeria.db;

import com.example.joyeria.db.DetectorSqlDeveloper.Perfil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DetectorSqlDeveloperTest {
    @TempDir Path carpeta;

    private Path version(String numero) throws IOException {
        return Files.createDirectories(carpeta.resolve("system" + numero).resolve("o.jdeveloper.db.connection"));
    }

    @Test
    void sinPerfilesPermiteSeguirManualmente() throws IOException {
        assertTrue(DetectorSqlDeveloper.buscarEn(carpeta.resolve("ausente")).isEmpty());
        version("26.2");
        Files.writeString(carpeta.resolve("connections.json"), "{}");
        assertTrue(DetectorSqlDeveloper.buscarEn(carpeta).isEmpty());
    }

    @Test
    void leeSoloDestinosValidosYNoModificaElArchivo() throws IOException {
        String json = """
                {"connections":[
                  {"name":"Sala Ñ","info":{"OracleConnectionType":"BASIC","RaptorConnectionType":"Oracle",
                    "hostname":"aula.example","port":1522,"serviceName":"CURSO.PDB",
                    "user":"omitido","password":"omitida","customUrl":"ignorada"}},
                  {"name":"SID","info":{"hostname":"localhost","port":"1521","sid":"XE"}},
                  {"name":"TNS","info":{"OracleConnectionType":"TNS","hostname":"equipo","port":1521,"serviceName":"T"}},
                  {"name":"Otra BD","info":{"RaptorConnectionType":"MySQL","hostname":"equipo","port":3306,"serviceName":"M"}},
                  {"info":{"hostname":"equipo","port":70000,"serviceName":"FUERA"}},
                  {"info":{"hostname":"equipo","port":1521,"serviceName":"A/B"}},
                  {"info":null},null
                ]}
                """;
        Path archivo = version("23.1.0").resolve("connections.json");
        Files.writeString(archivo, json);
        var perfiles = DetectorSqlDeveloper.buscarEn(carpeta);
        assertEquals(List.of(new Perfil("Sala Ñ", "aula.example", "1522", "CURSO.PDB")), perfiles);
        assertFalse(perfiles.toString().contains("omitid"));
        assertEquals(json, Files.readString(archivo));
    }

    @Test
    void combinaVersionesSinDuplicarNiConfundirDestinos() throws IOException {
        String json = """
                {"connections":[
                  {"info":{"port":"1521","serviceName":"XEPDB1","hostname":"otro"},"name":"Sala"},
                  {"name":"Sala","info":{"hostname":"local","serviceName":"FREEPDB1","port":"1521"}}
                ]}
                """;
        Files.writeString(version("24.3").resolve("connections.json"), json);
        Files.writeString(version("26.2").resolve("connections.json"), json);
        Files.writeString(version("19.2").resolve("connections.json"), "{archivo incompleto");
        assertEquals(List.of(new Perfil("Sala", "local", "1521", "FREEPDB1"),
                new Perfil("Sala", "otro", "1521", "XEPDB1")), DetectorSqlDeveloper.buscarEn(carpeta));
    }

    @Test
    void admitePerfilesXmlAntiguosConNombreDeServicio() throws IOException {
        String xml = """
                <References xmlns="http://xmlns.oracle.com/adf/jndi">
                  <Reference name="Curso"><RefAddresses>
                    <StringRefAddr addrType="hostname"><Contents>db.sala</Contents></StringRefAddr>
                    <StringRefAddr addrType="port"><Contents>1521</Contents></StringRefAddr>
                    <StringRefAddr addrType="serviceName"><Contents>CLASE</Contents></StringRefAddr>
                    <StringRefAddr addrType="user"><Contents>omitido</Contents></StringRefAddr>
                  </RefAddresses></Reference>
                  <Reference name="Incompleta"><RefAddresses>
                    <StringRefAddr addrType="hostname"><Contents>otro</Contents></StringRefAddr>
                  </RefAddresses></Reference>
                </References>
                """;
        Files.writeString(version("17.2").resolve("connections.xml"), xml);
        assertEquals(List.of(new Perfil("Curso", "db.sala", "1521", "CLASE")), DetectorSqlDeveloper.buscarEn(carpeta));
    }

    @Test
    void descartaXmlConDtd() throws IOException {
        String xml = """
                <!DOCTYPE References [<!ENTITY ejemplo "externo">]>
                <References><Reference name="Prueba"><RefAddresses>
                    <StringRefAddr addrType="hostname"><Contents>&ejemplo;</Contents></StringRefAddr>
                    <StringRefAddr addrType="port"><Contents>1521</Contents></StringRefAddr>
                    <StringRefAddr addrType="serviceName"><Contents>PRUEBA</Contents></StringRefAddr>
                </RefAddresses></Reference></References>
                """;
        Files.writeString(version("18").resolve("connections.xml"), xml);
        assertTrue(DetectorSqlDeveloper.buscarEn(carpeta).isEmpty());
    }
}
