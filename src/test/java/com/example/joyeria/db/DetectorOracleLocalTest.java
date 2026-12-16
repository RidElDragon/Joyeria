package com.example.joyeria.db;

import com.example.joyeria.db.DetectorSqlDeveloper.Perfil;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DetectorOracleLocalTest {
    private static final String ESTADO = """
            Connecting to (DESCRIPTION=(ADDRESS=(PROTOCOL=TCP)(HOST=otro)(PORT=1999)))
            Listening Endpoints Summary...
              (DESCRIPTION=(ADDRESS=(PROTOCOL=tcp)(HOST=0.0.0.0)(PORT=1521)))
              (DESCRIPTION=(ADDRESS=(PROTOCOL=tcps)(HOST=aula)(PORT=2484)))
            Services Summary...
            Service "FREE" has 1 instance(s).
              Instance "FREE", status READY, has 1 handler(s) for this service...
            Service "FREEXDB" has 1 instance(s).
              Instance "FREE", status READY, has 1 handler(s) for this service...
            Service "d29e70b16ab7aae3e053c681c890fd55" has 1 instance(s).
              Instance "FREE", status READY, has 1 handler(s) for this service...
            Service "XEPDB1" has 1 instance(s).
              Instance "XE", status BLOCKED, has 1 handler(s) for this service...
            Service "freepdb1" has 1 instance(s).
              Instance "FREE", status READY, has 1 handler(s) for this service...
            """;

    @Test
    void detectaElServicioListoYElPuertoDeEscucha() {
        assertEquals(List.of(new Perfil("Servidor de Oracle", "127.0.0.1", "1521", "freepdb1")),
                DetectorOracleLocal.perfilesDe(ESTADO, null));
    }

    @Test
    void usaElPuertoPublicadoCuandoOracleEstaEnUnContenedor() {
        assertEquals(List.of(new Perfil("Servidor de Oracle", "127.0.0.1", "11521", "freepdb1")),
                DetectorOracleLocal.perfilesDe(ESTADO, "11521"));
    }

    @Test
    void permiteIdentificarVariosServiciosDisponibles() {
        String varios = ESTADO.replace("status BLOCKED", "status READY");
        assertEquals(List.of("XEPDB1", "freepdb1"),
                DetectorOracleLocal.perfilesDe(varios, null).stream().map(Perfil::servicio).toList());
    }

    @Test
    void dejaLaConfiguracionManualSiElListenerNoResponde() {
        assertTrue(DetectorOracleLocal.perfilesDe("TNS-12541: no listener", null).isEmpty());
    }
}
