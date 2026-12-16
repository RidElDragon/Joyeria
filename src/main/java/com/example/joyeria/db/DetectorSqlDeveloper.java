package com.example.joyeria.db;

import com.example.joyeria.exception.JoyaException;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

public final class DetectorSqlDeveloper {
    private static final Set<String> CAMPOS = Set.of("hostname", "port", "serviceName",
            "OracleConnectionType", "RaptorConnectionType");
    private static final int MAX_BYTES = 4 * 1024 * 1024;

    private DetectorSqlDeveloper() {}

    public record Perfil(String nombre, String servidor, String puerto, String servicio) {
        @Override
        public String toString() {
            return nombre + "\n" + servidor + ":" + puerto + "/" + servicio;
        }
    }

    public static List<Perfil> buscar() throws IOException {
        Path usuario = Path.of(System.getProperty("user.home"));
        String appData = System.getenv("APPDATA");
        Path carpeta = appData == null || appData.isBlank()
                ? usuario.resolve(".sqldeveloper") : Path.of(appData, "SQL Developer");
        return buscarEn(carpeta);
    }

    // Solo se inspeccionan los archivos de la cuenta actual al pulsar Detectar.
    static List<Perfil> buscarEn(Path carpeta) throws IOException {
        if (!Files.isDirectory(carpeta)) return List.of();
        List<Perfil> encontrados = new ArrayList<>();
        try (var versiones = Files.newDirectoryStream(carpeta, "system[0-9]*")) {
            for (Path version : versiones) {
                if (!Files.isDirectory(version, NOFOLLOW_LINKS)) continue;
                Path directorio = version.resolve("o.jdeveloper.db.connection");
                if (!Files.isDirectory(directorio, NOFOLLOW_LINKS)) continue;
                for (String archivo : List.of("connections.json", "connections.xml")) {
                    Path ruta = directorio.resolve(archivo);
                    if (!Files.isRegularFile(ruta, NOFOLLOW_LINKS)) continue;
                    try {
                        if (Files.size(ruta) > MAX_BYTES) continue;
                        encontrados.addAll(archivo.endsWith(".json") ? leerJson(ruta) : leerXml(ruta));
                    } catch (IOException | XMLStreamException | IllegalStateException e) {
                        // Una versión dañada o ilegible no impide usar los demás perfiles.
                    }
                }
            }
        }
        return encontrados.stream().distinct()
                .sorted(Comparator.comparing(Perfil::toString, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    private static List<Perfil> leerJson(Path ruta) throws IOException {
        List<Perfil> perfiles = new ArrayList<>();
        try (JsonReader json = new JsonReader(Files.newBufferedReader(ruta))) {
            json.setStrictness(Strictness.STRICT);
            json.beginObject();
            while (json.hasNext()) {
                if (!json.nextName().equals("connections") || json.peek() != JsonToken.BEGIN_ARRAY) {
                    json.skipValue();
                    continue;
                }
                json.beginArray();
                while (json.hasNext()) {
                    if (json.peek() != JsonToken.BEGIN_OBJECT) {
                        json.skipValue();
                        continue;
                    }
                    Map<String, String> datos = new HashMap<>();
                    json.beginObject();
                    while (json.hasNext()) {
                        String campo = json.nextName();
                        if (campo.equals("name") && json.peek() == JsonToken.STRING) {
                            datos.put("name", json.nextString());
                        } else if (campo.equals("info") && json.peek() == JsonToken.BEGIN_OBJECT) {
                            leerInfo(json, datos);
                        } else {
                            json.skipValue();
                        }
                    }
                    json.endObject();
                    agregar(perfiles, datos);
                }
                json.endArray();
            }
            json.endObject();
            if (json.peek() != JsonToken.END_DOCUMENT) return List.of();
        }
        return perfiles;
    }

    private static void leerInfo(JsonReader json, Map<String, String> datos) throws IOException {
        json.beginObject();
        while (json.hasNext()) {
            String campo = json.nextName();
            if (CAMPOS.contains(campo) && (json.peek() == JsonToken.STRING || json.peek() == JsonToken.NUMBER)) {
                datos.put(campo, json.nextString());
            } else {
                json.skipValue();
            }
        }
        json.endObject();
    }

    private static List<Perfil> leerXml(Path ruta) throws IOException, XMLStreamException {
        XMLInputFactory fabrica = XMLInputFactory.newDefaultFactory();
        fabrica.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        fabrica.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        List<Perfil> perfiles = new ArrayList<>();
        try (var entrada = Files.newInputStream(ruta)) {
            var xml = fabrica.createXMLStreamReader(entrada);
            Map<String, String> datos = new HashMap<>();
            String campo = null;
            while (xml.hasNext()) {
                int evento = xml.next();
                if (evento == XMLStreamConstants.DTD) return List.of();
                if (evento == XMLStreamConstants.START_ELEMENT) {
                    switch (xml.getLocalName()) {
                        case "Reference" -> {
                            datos.clear();
                            datos.put("name", xml.getAttributeValue(null, "name"));
                        }
                        case "StringRefAddr" -> campo = xml.getAttributeValue(null, "addrType");
                        case "Contents" -> {
                            if (campo != null && CAMPOS.contains(campo)) datos.put(campo, xml.getElementText());
                        }
                    }
                } else if (evento == XMLStreamConstants.END_ELEMENT) {
                    if (xml.getLocalName().equals("StringRefAddr")) campo = null;
                    if (xml.getLocalName().equals("Reference")) agregar(perfiles, datos);
                }
            }
            xml.close();
        }
        return perfiles;
    }

    private static void agregar(List<Perfil> perfiles, Map<String, String> datos) {
        if (!"Oracle".equalsIgnoreCase(datos.getOrDefault("RaptorConnectionType", "Oracle"))
                || !"BASIC".equalsIgnoreCase(datos.getOrDefault("OracleConnectionType", "BASIC"))) return;

        String nombre = datos.get("name");
        String servidor = datos.getOrDefault("hostname", "").strip();
        String puerto = datos.getOrDefault("port", "").strip();
        String servicio = datos.getOrDefault("serviceName", "").strip();
        nombre = nombre == null ? "" : nombre.replaceAll("[\\p{Cc}\\p{Cf}]", "").strip();
        if (nombre.isBlank()) nombre = "Oracle";
        try {
            DBConnection.validarDestino(servidor, puerto, servicio);
            perfiles.add(new Perfil(nombre, servidor, puerto, servicio));
        } catch (JoyaException e) {
            // No sustituir un servicio ausente por el SID ni inventar datos de conexión.
        }
    }
}
