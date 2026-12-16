package com.example.joyeria.controller;

import com.example.joyeria.HelloApplication;
import com.example.joyeria.db.DBConnection;
import com.example.joyeria.exception.JoyaException;
import com.example.joyeria.model.Joya;
import com.example.joyeria.repository.JoyaRepository;
import com.example.joyeria.repository.JoyaRepositoryImpl;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConexionController {
    private static final Pattern URL_BASICA = Pattern.compile(
            "jdbc:oracle:thin:@(?://)?([^/]+):(\\d+)/([\\w.$#-]+)");

    @FXML private VBox campos;
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtClave;
    @FXML private TitledPane configuracion;
    @FXML private TextField txtServidor;
    @FXML private TextField txtPuerto;
    @FXML private TextField txtServicio;
    @FXML private Button btnConectar;
    @FXML private Label lblError;
    private Stage ventana;

    public void iniciar(Stage ventana) {
        this.ventana = ventana;
        configuracion.expandedProperty().addListener((obs, anterior, actual) -> ajustarVentana());
        DBConnection inicial = DBConnection.desdeEntorno();
        Matcher datos = URL_BASICA.matcher(inicial.getUrl());
        if (datos.matches()) {
            txtServidor.setText(datos.group(1));
            txtPuerto.setText(datos.group(2));
            txtServicio.setText(datos.group(3));
        }
        txtUsuario.setText(inicial.getUsuario());
        txtUsuario.requestFocus();
        txtUsuario.selectAll();
        if (inicial.tieneCredenciales()) {
            conectar(inicial);
        }
    }

    @FXML
    private void onConectar() {
        try {
            DBConnection conexion = DBConnection.desdeFormulario(
                    txtUsuario.getText().strip(), txtClave.getText(), txtServidor.getText().strip(),
                    txtPuerto.getText().strip(), txtServicio.getText().strip());
            conectar(conexion);
        } catch (JoyaException e) {
            mostrarError(e.getMessage());
        }
    }

    private void conectar(DBConnection conexion) {
        lblError.setManaged(false);
        lblError.setVisible(false);
        campos.setDisable(true);
        btnConectar.setDisable(true);
        btnConectar.setText("Conectando…");
        ajustarVentana();

        // La primera consulta valida el acceso a JOYA y sirve para llenar la tabla.
        JoyaRepository repositorio = JoyaRepositoryImpl.paraConexion(conexion);
        Task<List<Joya>> consulta = new Task<>() {
            @Override
            protected List<Joya> call() throws JoyaException {
                return repositorio.listar();
            }
        };
        consulta.setOnSucceeded(event -> abrirInventario(repositorio, consulta.getValue()));
        consulta.setOnFailed(event -> mostrarFallo(consulta.getException()));
        Thread hilo = new Thread(consulta, "conexion-oracle");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void abrirInventario(JoyaRepository repositorio, List<Joya> joyas) {
        txtClave.clear();
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("joya-view.fxml"));
        loader.setControllerFactory(tipo -> new JoyaController(repositorio, joyas));
        try {
            var pantalla = Screen.getPrimary().getVisualBounds();
            Scene inventario = new Scene(loader.load(), Math.min(1180, pantalla.getWidth() - 20),
                    Math.min(760, pantalla.getHeight() - 60));
            ventana.setTitle("Inventario de joyería | Gestión de piezas");
            ventana.setResizable(true);
            ventana.setScene(inventario);
            ventana.sizeToScene();
            ventana.centerOnScreen();
        } catch (IOException e) {
            mostrarError("Se estableció la conexión, pero falló la carga de la vista del inventario.");
        }
    }

    private void mostrarFallo(Throwable error) {
        if (!(error.getCause() instanceof SQLException sql)) {
            mostrarError(error instanceof JoyaException ? error.getMessage() : "Error al abrir el inventario.");
            return;
        }
        int codigo = sql.getErrorCode();
        String mensaje = switch (codigo) {
            case 1017 -> "Usuario o contraseña incorrectos. Revisa tus credenciales de Oracle.";
            case 28000 -> "La cuenta está bloqueada. Contacta al administrador de Oracle.";
            case 28001 -> "La contraseña ha caducado. Actualízala en Oracle.";
            case 12514, 12505 -> "Revisa el servicio. Oracle XE suele usar XEPDB1 y Oracle Free, FREEPDB1.";
            case 12541, 12545, 17002, 17868 -> "Revisa el servidor, el puerto y si Oracle está encendido.";
            case 942 -> "Conexión correcta. Revisa el acceso a JOYA. En un esquema vacío, ejecuta joyeria_oracle.sql.";
            case 904 -> "Revisa las columnas de JOYA. Para la tabla original, ejecuta agregar_pulseras.sql.";
            default -> "Revisa la conexión y los permisos de tu usuario en SQL Developer.";
        };
        if (codigo == 1017) {
            txtClave.clear();
        }
        if (codigo != 1017 && codigo != 28000 && codigo != 28001) {
            configuracion.setExpanded(true);
        }
        mostrarError("ORA-%05d · %s".formatted(codigo, mensaje));
        if (codigo == 1017) {
            txtClave.requestFocus();
        }
    }

    private void mostrarError(String mensaje) {
        campos.setDisable(false);
        btnConectar.setDisable(false);
        btnConectar.setText("Conectar");
        lblError.setText(mensaje);
        lblError.setManaged(true);
        lblError.setVisible(true);
        ajustarVentana();
    }

    private void ajustarVentana() {
        ventana.sizeToScene();
        ventana.centerOnScreen();
    }
}
