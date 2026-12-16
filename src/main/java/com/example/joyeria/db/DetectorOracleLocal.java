package com.example.joyeria.db;

import com.example.joyeria.db.DetectorSqlDeveloper.Perfil;
import com.example.joyeria.exception.JoyaException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

public final class DetectorOracleLocal {
    private static final String CONTENEDOR = "joyeria-oracle";
    private static final String IDIOMA = "NLS_LANG=AMERICAN_AMERICA.AL32UTF8";
    private static final Pattern TCP = Pattern.compile(
            "\\(PROTOCOL\\s*=\\s*tcp\\)\\s*\\(HOST\\s*=\\s*([^()]+)\\)\\s*\\(PORT\\s*=\\s*(\\d+)\\)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SERVICIO = Pattern.compile("^\\s*Service \"([^\"]+)\".*$");
    private static final Pattern INSTANCIA_LISTA = Pattern.compile("^\\s*Instance \"[^\"]+\", status READY,.*$");
    private static final Pattern PUERTO_PUBLICADO = Pattern.compile("(?m)^(?:127\\.0\\.0\\.1|0\\.0\\.0\\.0):(\\d+)\\s*$");
    private static final Set<String> SERVICIOS_INTERNOS = Set.of("FREE", "XE", "FREEXDB", "XEXDB", "PLSEXTPROC");

    private DetectorOracleLocal() {}

    public static List<Perfil> buscar() {
        String oracleHome = System.getenv("ORACLE_HOME");
        String ejecutable = System.getProperty("os.name").startsWith("Windows") ? "lsnrctl.exe" : "lsnrctl";
        if (oracleHome != null && !oracleHome.isBlank()) {
            var perfiles = perfilesDe(consultar(Path.of(oracleHome, "bin", ejecutable).toString(), "status"), null);
            if (!perfiles.isEmpty()) return perfiles;
        }
        var perfiles = perfilesDe(consultar(ejecutable, "status"), null);
        if (!perfiles.isEmpty()) return perfiles;

        for (String motor : List.of("podman", "docker")) {
            var puerto = PUERTO_PUBLICADO.matcher(consultar(motor, "port", CONTENEDOR, "1521/tcp"));
            if (puerto.find()) {
                String estado = consultar(motor, "exec", "--env", IDIOMA, CONTENEDOR, "lsnrctl", "status");
                perfiles = perfilesDe(estado, puerto.group(1));
                if (!perfiles.isEmpty()) return perfiles;
            }
        }
        return List.of();
    }

    static List<Perfil> perfilesDe(String estado, String puertoPublicado) {
        int inicio = estado.indexOf("Listening Endpoints Summary");
        int fin = estado.indexOf("Services Summary", Math.max(0, inicio));
        if (inicio < 0 || fin < 0) return List.of();

        var servicios = serviciosListos(estado.substring(fin));
        Set<Perfil> perfiles = new LinkedHashSet<>();
        var tcp = TCP.matcher(estado.substring(inicio, fin));
        while (tcp.find()) {
            if (puertoPublicado != null && !tcp.group(2).equals("1521")) continue;
            String servidor = puertoPublicado != null ? "127.0.0.1" : tcp.group(1).strip();
            if (servidor.equals("0.0.0.0")) servidor = "127.0.0.1";
            if (servidor.equals("::") || servidor.equals("[::]")) servidor = "[::1]";
            else if (servidor.contains(":") && !servidor.startsWith("[")) servidor = "[" + servidor + "]";
            String puerto = puertoPublicado != null ? puertoPublicado : tcp.group(2);
            for (String servicio : servicios) {
                try {
                    DBConnection.validarDestino(servidor, puerto, servicio);
                    perfiles.add(new Perfil("Servidor de Oracle", servidor, puerto, servicio));
                } catch (JoyaException e) {
                    // El formulario no admite este destino.
                }
            }
        }
        return List.copyOf(perfiles);
    }

    private static List<String> serviciosListos(String estado) {
        String nombre = null;
        List<String> servicios = new ArrayList<>();
        for (String linea : estado.lines().toList()) {
            var servicio = SERVICIO.matcher(linea);
            if (servicio.matches()) {
                nombre = servicio.group(1);
            } else if (nombre != null && INSTANCIA_LISTA.matcher(linea).matches()) {
                String base = nombre.split("\\.", 2)[0].toUpperCase(Locale.ROOT);
                if (!SERVICIOS_INTERNOS.contains(base) && !base.matches("[A-F0-9]{32}")) servicios.add(nombre);
                nombre = null;
            }
        }
        return servicios;
    }

    private static String consultar(String... comando) {
        Process proceso;
        try {
            var procesoLocal = new ProcessBuilder(comando).redirectErrorStream(true);
            procesoLocal.environment().put("NLS_LANG", IDIOMA.substring("NLS_LANG=".length()));
            proceso = procesoLocal.start();
        } catch (IOException e) {
            return "";
        }
        try {
            var lectura = new FutureTask<>(() -> proceso.getInputStream().readNBytes(256 * 1024));
            Thread.ofPlatform().daemon().start(lectura);
            if (!proceso.waitFor(3, TimeUnit.SECONDS) || proceso.exitValue() != 0) return "";
            return new String(lectura.get(1, TimeUnit.SECONDS), StandardCharsets.UTF_8);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "";
        } catch (ExecutionException | TimeoutException e) {
            return "";
        } finally {
            proceso.destroyForcibly();
        }
    }
}
