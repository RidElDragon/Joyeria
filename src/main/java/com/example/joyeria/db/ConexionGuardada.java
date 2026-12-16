package com.example.joyeria.db;

import com.example.joyeria.exception.JoyaException;
import com.sun.jna.platform.win32.Crypt32Util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public final class ConexionGuardada {
    private static final boolean WINDOWS = System.getProperty("os.name").startsWith("Windows");
    private static final Path ARCHIVO = Path.of(System.getProperty("user.home"), ".joyeria", "conexion.dat");
    private static final String SECRET_TOOL = "/usr/bin/secret-tool";

    private ConexionGuardada() {}

    public static Optional<DBConnection> cargar() throws IOException, JoyaException {
        byte[] datos;
        if (WINDOWS) {
            if (Files.notExists(ARCHIVO)) return Optional.empty();
            datos = Crypt32Util.cryptUnprotectData(Files.readAllBytes(ARCHIVO));
        } else {
            if (!Files.isExecutable(Path.of(SECRET_TOOL))) return Optional.empty();
            datos = llavero("lookup", null);
            if (datos.length == 0) return Optional.empty();
        }
        try {
            return Optional.of(DBConnection.recuperar(datos));
        } finally {
            Arrays.fill(datos, (byte) 0);
        }
    }

    public static void guardar(DBConnection conexion) throws IOException {
        byte[] datos = conexion.serializar();
        try {
            if (WINDOWS) {
                // DPAPI usa la cuenta actual de Windows. El archivo solo recibe datos cifrados.
                byte[] cifrado = Crypt32Util.cryptProtectData(datos);
                Files.createDirectories(ARCHIVO.getParent());
                Path temporal = Files.createTempFile(ARCHIVO.getParent(), "conexion", ".tmp");
                try {
                    Files.write(temporal, cifrado);
                    Files.move(temporal, ARCHIVO, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(temporal);
                }
            } else {
                llavero("store", datos);
            }
        } finally {
            Arrays.fill(datos, (byte) 0);
        }
    }

    public static void olvidar() throws IOException {
        if (WINDOWS) {
            Files.deleteIfExists(ARCHIVO);
        } else {
            llavero("clear", null);
        }
    }

    // En Linux, secret-tool recibe el secreto por la entrada estándar, fuera de los argumentos.
    private static byte[] llavero(String accion, byte[] datos) throws IOException {
        List<String> comando = new ArrayList<>(List.of(SECRET_TOOL, accion));
        if (datos != null) comando.add("--label=Joyería · Conexión a Oracle");
        comando.addAll(List.of("application", "com.rideldragon.joyeria", "cuenta", "oracle"));
        Process proceso = new ProcessBuilder(comando).start();
        try {
            try (var entrada = proceso.getOutputStream()) {
                if (datos != null) entrada.write(datos);
            }
            if (!proceso.waitFor(8, TimeUnit.SECONDS)) {
                throw new IOException("El llavero no responde.");
            }
            if (proceso.exitValue() == 0) return proceso.getInputStream().readAllBytes();
            if (proceso.exitValue() == 1 && accion.equals("lookup") && proceso.getErrorStream().read() == -1) {
                return new byte[0]; // No hay una entrada guardada.
            }
            throw new IOException("El llavero no está disponible.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Se interrumpió el acceso al llavero.", e);
        } finally {
            proceso.destroyForcibly();
        }
    }
}
