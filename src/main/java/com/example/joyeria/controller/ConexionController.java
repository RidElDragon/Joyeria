package com.example.joyeria.controller;

import com.example.joyeria.HelloApplication;
import com.example.joyeria.db.ConexionGuardada;
import com.example.joyeria.db.DBConnection;
import com.example.joyeria.db.DetectorOracleLocal;
import com.example.joyeria.db.DetectorSqlDeveloper;
import com.example.joyeria.db.DetectorSqlDeveloper.Perfil;
import com.example.joyeria.exception.JoyaException;
import com.example.joyeria.model.Joya;
import com.example.joyeria.repository.JoyaRepository;
import com.example.joyeria.repository.JoyaRepositoryImpl;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.regex.Matcher;

public class ConexionController {
    @FXML private VBox campos;
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtClave;
    @FXML private TitledPane configuracion;
    @FXML private TextField txtServidor;
    @FXML private TextField txtPuerto;
    @FXML private TextField txtServicio;
    @FXML private Button btnConectar;
    @FXML private Button btnDetectar;
    @FXML private CheckBox chkRecordar;
    @FXML private Hyperlink btnOlvidar;
    @FXML private Label lblError;
    private Stage ventana;
    private Scene acceso;
    private boolean guardada;

    public void iniciar(Stage ventana) {
        this.ventana = ventana;
        acceso = ventana.getScene();
        // Esperar a que JavaFX recalcule la altura al desplegar los campos del servidor.
        configuracion.expandedProperty().addListener((obs, anterior, actual) -> Platform.runLater(() -> {
            if (ventana.getScene() == acceso && ventana.isShowing()) ajustarVentana();
        }));
        DBConnection inicial = DBConnection.desdeEntorno();
        completarCampos(inicial);
        if (inicial.tieneCredenciales()) {
            conectar(inicial, false);
            return;
        }
        // El formulario permanece oculto mientras comprobamos si ya podemos entrar.
        ejecutar(ConexionGuardada::cargar, anterior -> {
            if (anterior.isEmpty()) {
                mostrarAcceso();
            } else {
                marcarGuardada(true);
                completarCampos(anterior.get());
                conectar(anterior.get(), false);
            }
        }, error -> {
            ofrecerOlvido(true);
            mostrarError("No se pudo leer la conexión guardada. Puedes conectarte manualmente.");
        });
    }

    private void completarCampos(DBConnection conexion) {
        Matcher datos = conexion.datosUrl();
        if (datos.matches()) {
            txtServidor.setText(datos.group(1));
            txtPuerto.setText(datos.group(2));
            txtServicio.setText(datos.group(3));
        }
        txtUsuario.setText(conexion.getUsuario());
        txtClave.clear();
    }

    private void marcarGuardada(boolean valor) {
        guardada = valor;
        chkRecordar.setSelected(valor);
        ofrecerOlvido(valor);
    }

    private void ofrecerOlvido(boolean valor) {
        btnOlvidar.setManaged(valor);
        btnOlvidar.setVisible(valor);
    }

    private void mostrarAcceso() {
        ventana.setScene(acceso);
        ventana.setTitle("Joyería | Conexión a Oracle");
        ventana.setResizable(false);
        ventana.show();
        ajustarVentana();
        txtUsuario.requestFocus();
        txtUsuario.selectAll();
    }

    @FXML
    private void onDetectar() {
        bloquearFormulario(true);
        btnDetectar.setText("Buscando…");
        ejecutar(DetectorSqlDeveloper::buscar, perfiles -> {
            if (perfiles.isEmpty()) {
                detectarOracleLocal();
            } else {
                prepararFormulario(false);
                ajustarVentana();
                elegirPerfil(perfiles, "Elige la conexión que usas en SQL Developer");
            }
        }, error -> detectarOracleLocal());
    }

    private void detectarOracleLocal() {
        ejecutar(DetectorOracleLocal::buscar, perfiles -> {
            prepararFormulario(false);
            ajustarVentana();
            switch (perfiles.size()) {
                case 0 -> {
                    configuracion.setExpanded(true);
                    advertir("No se encontró un perfil de SQL Developer ni un servicio Oracle local disponible. "
                            + "Si el curso usa un servidor remoto, ingresa los datos que te indique el profesor.");
                }
                case 1 -> usarPerfil(perfiles.getFirst());
                default -> elegirPerfil(perfiles, "Elige un servicio del servidor Oracle");
            }
        }, error -> {
            configuracion.setExpanded(true);
            mostrarError("No se pudo consultar Oracle. Puedes ingresar los datos a mano.");
        });
    }

    private void elegirPerfil(List<Perfil> perfiles, String encabezado) {
        Dialog<Perfil> dialogo = new Dialog<>();
        dialogo.initOwner(ventana);
        dialogo.setTitle("Joyería | Configuración de Oracle");
        dialogo.setHeaderText(encabezado);
        var panel = dialogo.getDialogPane();
        panel.getStylesheets().addAll(acceso.getRoot().getStylesheets());
        panel.getStyleClass().add("selector");
        ListView<Perfil> lista = new ListView<>();
        lista.getItems().setAll(perfiles);
        lista.setAccessibleText("Conexiones de Oracle");
        lista.setPrefSize(450, Math.min(320, 62 * perfiles.size() + 30));
        if (perfiles.size() == 1) lista.getSelectionModel().selectFirst();
        panel.setContent(lista);
        ButtonType usar = new ButtonType("Usar datos", ButtonType.OK.getButtonData());
        ButtonType cancelar = new ButtonType("Cancelar", ButtonType.CANCEL.getButtonData());
        panel.getButtonTypes().addAll(usar, cancelar);
        panel.lookupButton(cancelar).getStyleClass().add("secundario");
        panel.lookupButton(usar).disableProperty().bind(lista.getSelectionModel().selectedItemProperty().isNull());
        dialogo.setResultConverter(boton -> boton == usar ? lista.getSelectionModel().getSelectedItem() : null);
        dialogo.showAndWait().ifPresent(this::usarPerfil);
    }

    private void usarPerfil(Perfil perfil) {
        txtServidor.setText(perfil.servidor());
        txtPuerto.setText(perfil.puerto());
        txtServicio.setText(perfil.servicio());
        configuracion.setExpanded(true);
        txtUsuario.requestFocus();
        txtUsuario.selectAll();
    }

    @FXML
    private void onConectar() {
        try {
            DBConnection conexion = DBConnection.desdeFormulario(
                    txtUsuario.getText().strip(), txtClave.getText(), txtServidor.getText().strip(),
                    txtPuerto.getText().strip(), txtServicio.getText().strip());
            conectar(conexion, true);
        } catch (JoyaException e) {
            mostrarError(e.getMessage());
        }
    }

    private void conectar(DBConnection conexion, boolean manual) {
        prepararFormulario(true);
        if (ventana.isShowing()) ajustarVentana();

        // Comprobar el acceso a JOYA antes de guardar. Cada apertura consulta Oracle.
        JoyaRepository repositorio = JoyaRepositoryImpl.paraConexion(conexion);
        ejecutar(repositorio::listar, joyas -> {
            if (!manual || (!chkRecordar.isSelected() && !guardada)) {
                abrirInventario(repositorio, joyas);
                return;
            }
            boolean recordar = chkRecordar.isSelected();
            ejecutar(() -> {
                if (recordar) ConexionGuardada.guardar(conexion);
                else ConexionGuardada.olvidar();
                return recordar;
            }, resultado -> {
                marcarGuardada(resultado);
                abrirInventario(repositorio, joyas);
            }, error -> {
                abrirInventario(repositorio, joyas);
                advertir(recordar
                        ? "No se pudo guardar la conexión. Puedes usar el inventario durante esta ejecución."
                        : "No se pudo borrar la conexión anterior. Vuelve a pulsar «Olvidar conexión».");
            });
        }, error -> {
            if (error.getCause() instanceof SQLException sql && sql.getErrorCode() == 942) {
                ejecutar(repositorio::verificarInicializacion,
                        esquema -> ofrecerInicializacion(esquema, repositorio, conexion, manual),
                        this::mostrarFallo);
            } else {
                mostrarFallo(error);
            }
        });
    }

    private void ofrecerInicializacion(String esquema, JoyaRepository repositorio,
                                       DBConnection conexion, boolean manual) {
        prepararFormulario(false);
        if (!ventana.isShowing()) mostrarAcceso();
        else ajustarVentana();

        Matcher destino = conexion.datosUrl();
        String servicio = destino.matches() ? "\nServicio: " + destino.group(3) : "";
        ButtonType crear = new ButtonType("Inicializar base de datos", ButtonType.OK.getButtonData());
        ButtonType cancelar = new ButtonType("Cancelar", ButtonType.CANCEL.getButtonData());
        Alert aviso = new Alert(Alert.AlertType.CONFIRMATION,
                "Esquema: " + esquema + servicio + "\n\nSe creará la tabla para anillos, collares y pulseras. "
                        + "Se agregarán un anillo y un collar de ejemplo.", cancelar, crear);
        aviso.initOwner(ventana);
        aviso.setTitle("Joyería | Preparar inventario");
        aviso.setHeaderText("Falta la tabla JOYA en tu esquema");
        var panel = aviso.getDialogPane();
        panel.getStylesheets().addAll(acceso.getRoot().getStylesheets());
        panel.getStyleClass().add("selector");
        panel.setPrefWidth(490);
        Button btnInicializar = (Button) panel.lookupButton(crear);
        btnInicializar.setId("btnInicializar");
        btnInicializar.setDefaultButton(false);
        Button btnCancelar = (Button) panel.lookupButton(cancelar);
        btnCancelar.getStyleClass().add("secundario");
        btnCancelar.setDefaultButton(true);
        if (aviso.showAndWait().orElse(cancelar) != crear) return;

        prepararFormulario(true);
        btnConectar.setText("Creando inventario…");
        ejecutar(() -> {
            repositorio.inicializar();
            return true;
        }, resultado -> conectar(conexion, manual), this::mostrarFallo);
    }

    private void prepararFormulario(boolean conectando) {
        lblError.setManaged(false);
        lblError.setVisible(false);
        bloquearFormulario(conectando);
        btnDetectar.setText("Detectar configuración");
        btnConectar.setText(conectando ? "Conectando…" : "Conectar");
    }

    private void bloquearFormulario(boolean bloquear) {
        campos.setDisable(bloquear);
        btnOlvidar.setDisable(bloquear);
        btnConectar.setDisable(bloquear);
    }

    private <T> void ejecutar(Callable<T> trabajo, Consumer<T> exito, Consumer<Throwable> fallo) {
        Task<T> tarea = new Task<>() {
            @Override
            protected T call() throws Exception {
                return trabajo.call();
            }
        };
        tarea.setOnSucceeded(event -> exito.accept(tarea.getValue()));
        tarea.setOnFailed(event -> fallo.accept(tarea.getException()));
        Thread.ofPlatform().daemon().name("conexion-oracle").start(tarea);
    }

    private void abrirInventario(JoyaRepository repositorio, List<Joya> joyas) {
        txtClave.clear();
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("joya-view.fxml"));
        loader.setControllerFactory(tipo -> new JoyaController(repositorio, joyas));
        try {
            var pantalla = Screen.getPrimary().getVisualBounds();
            Scene inventario = new Scene(loader.load(), Math.min(1180, pantalla.getWidth() - 20),
                    Math.min(760, pantalla.getHeight() - 60));
            if (btnOlvidar.isVisible()) {
                JoyaController controller = loader.getController();
                controller.habilitarOlvido(this::onOlvidar);
            }
            ventana.setTitle("Inventario de joyería | Gestión de piezas");
            ventana.setResizable(true);
            ventana.setScene(inventario);
            ventana.show();
            ajustarVentana();
        } catch (IOException e) {
            mostrarError("Se estableció la conexión, pero falló la carga de la vista del inventario.");
        }
    }

    @FXML
    private void onOlvidar() {
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "Se borrará el acceso guardado en este equipo y volverás al inicio. Las joyas quedarán en Oracle.");
        confirmar.setTitle("Joyería");
        confirmar.initOwner(ventana);
        confirmar.setHeaderText("¿Olvidar la conexión?");
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        var raiz = ventana.getScene().getRoot();
        raiz.setDisable(true);
        ejecutar(() -> {
            ConexionGuardada.olvidar();
            return true;
        }, resultado -> {
            raiz.setDisable(false);
            marcarGuardada(false);
            completarCampos(DBConnection.desdeEntorno());
            prepararFormulario(false);
            configuracion.setExpanded(false);
            mostrarAcceso();
        }, error -> {
            raiz.setDisable(false);
            advertir("No se pudo borrar la conexión. Comprueba el acceso al almacén del sistema y reintenta.");
        });
    }

    private void advertir(String mensaje) {
        Alert aviso = new Alert(Alert.AlertType.WARNING, mensaje);
        aviso.setTitle("Joyería");
        aviso.initOwner(ventana);
        aviso.setHeaderText("Conexión de Oracle");
        aviso.showAndWait();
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
            case 942 -> "Revisa con el administrador el acceso a JOYA y a la información de tu esquema.";
            case 955 -> "Ya existe un objeto llamado JOYA. Vuelve a conectar para revisar el inventario.";
            case 980 -> "JOYA es un sinónimo de un objeto que no está disponible. Revisa el destino con el administrador.";
            case 1031 -> "Tu usuario no tiene permisos suficientes. Consulta al administrador de Oracle.";
            case 1950, 1536, 1653, 1658 -> "No hay espacio suficiente para JOYA. Revisa la cuota con el administrador.";
            case 904 -> "Revisa las columnas de JOYA. Para la tabla original, ejecuta agregar_pulseras.sql.";
            default -> error instanceof JoyaException ? error.getMessage() : "Revisa la conexión y los permisos de Oracle.";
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
        prepararFormulario(false);
        lblError.setText(mensaje);
        lblError.setManaged(true);
        lblError.setVisible(true);
        if (ventana.isShowing()) ajustarVentana();
        else mostrarAcceso();
    }

    private void ajustarVentana() {
        ventana.sizeToScene();
        ventana.centerOnScreen();
    }
}
