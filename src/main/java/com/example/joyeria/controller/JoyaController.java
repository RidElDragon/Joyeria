package com.example.joyeria.controller;

import com.example.joyeria.exception.JoyaException;
import com.example.joyeria.model.Anillo;
import com.example.joyeria.model.Collar;
import com.example.joyeria.model.Joya;
import com.example.joyeria.repository.JoyaRepository;
import com.example.joyeria.repository.JoyaRepositoryImpl;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import com.example.joyeria.model.Pulsera;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class JoyaController {
    private static final double VALOR_GRAMO = 65000.0;

    private final JoyaRepository joyaRepository;
    private final ObservableList<Joya> joyas = FXCollections.observableArrayList();

    @FXML private HBox camposPulsera;
    @FXML private TextField txtCierre;
    @FXML private ComboBox<String> cmbAjustable;
    @FXML private TextField txtEslabones;
    @FXML private TextField txtLongitud;
    @FXML private Button btnConsultar;
    @FXML private TextField txtFiltro;
    @FXML private Label lblResultados;
    @FXML private TextField txtId;
    @FXML private TextField txtDescripcion;
    @FXML private TextField txtAnioElaboracion;
    @FXML private TextField txtPesoGramos;
    @FXML private CheckBox chkTieneCertificado;

    @FXML private ComboBox<String> cmbTipo;
    @FXML private ComboBox<String> cmbMaterial;
    @FXML private ComboBox<String> cmbLargo;

    @FXML private CheckBox chkEsDeCompromiso;
    @FXML private CheckBox chkTieneDije;

    @FXML private Label lblMaterial;
    @FXML private Label lblLargo;
    @FXML private Label lblCompromiso;
    @FXML private Label lblDije;

    @FXML private TableView<Joya> tblJoyas;
    @FXML private TableColumn<Joya, Number> colId;
    @FXML private TableColumn<Joya, String> colTipo;
    @FXML private TableColumn<Joya, String> colDescripcion;
    @FXML private TableColumn<Joya, String> colCertificado;
    @FXML private TableColumn<Joya, Number> colAnio;
    @FXML private TableColumn<Joya, Number> colPeso;
    @FXML private TableColumn<Joya, String> colMaterialLargo;
    @FXML private TableColumn<Joya, String> colDetalle;
    @FXML private TableColumn<Joya, Number> colValorEstimado;

    @FXML private Button btnActualizar;
    @FXML private Button btnEliminar;
    @FXML private Button btnLimpiar;
    @FXML private Button btnOlvidar;

    public void habilitarOlvido(Runnable olvidar) {
        btnOlvidar.setOnAction(event -> olvidar.run());
        btnOlvidar.setManaged(true);
        btnOlvidar.setVisible(true);
    }

    public JoyaController() {
        this(new JoyaRepositoryImpl(), List.of());
        cargarJoyas();
    }

    public JoyaController(JoyaRepository joyaRepository, List<Joya> inventario) {
        this.joyaRepository = joyaRepository;
        joyas.setAll(inventario);
    }

    @FXML
    public void initialize() {
        configurarCombos();
        configurarTabla();
        configurarSeleccionTabla();
        configurarTipo();
        limpiarFormulario();
    }

    private void configurarCombos() {
        cmbTipo.setItems(FXCollections.observableArrayList("Anillo", "Collar", "Pulsera"));
        cmbAjustable.setItems(FXCollections.observableArrayList("Sí", "No"));
        cmbMaterial.setItems(FXCollections.observableArrayList(Anillo.MATERIALES));
        cmbLargo.setItems(FXCollections.observableArrayList(Collar.LARGOS));
    }

    private void configurarTabla() {
        colId.setCellValueFactory(data -> new SimpleLongProperty(data.getValue().getId()));
        colTipo.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTipo()));
        colDescripcion.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDescripcion()));
        colCertificado.setCellValueFactory(data -> new SimpleStringProperty(
                Boolean.TRUE.equals(data.getValue().getTieneCertificado()) ? "Sí" : "No"));
        colAnio.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getAnioElaboracion()));
        colPeso.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getPesoGramos()));
        colMaterialLargo.setCellValueFactory(data -> new SimpleStringProperty(obtenerMaterialOLargo(data.getValue())));
        colDetalle.setCellValueFactory(data -> new SimpleStringProperty(obtenerDetalle(data.getValue())));
        colValorEstimado.setCellValueFactory(data ->
                new SimpleDoubleProperty(calcularValorEstimado(data.getValue().getPesoGramos())));
        FilteredList<Joya> filtradas = new FilteredList<>(joyas);
        txtFiltro.textProperty().addListener((obs, anterior, texto) -> {
            String filtro = texto.trim().toLowerCase(Locale.ROOT);
            filtradas.setPredicate(joya -> joya.getDescripcion().toLowerCase(Locale.ROOT).contains(filtro));
        });
        SortedList<Joya> ordenadas = new SortedList<>(filtradas);
        ordenadas.comparatorProperty().bind(tblJoyas.comparatorProperty());
        tblJoyas.setItems(ordenadas);
        lblResultados.textProperty().bind(javafx.beans.binding.Bindings.size(filtradas).asString("%d piezas visibles"));
    }

    private void configurarSeleccionTabla() {
        tblJoyas.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> {
            boolean haySeleccion = newValue != null;
            btnConsultar.setDisable(!haySeleccion);
            btnActualizar.setDisable(!haySeleccion);
            btnEliminar.setDisable(!haySeleccion);
            if (haySeleccion) {
                cargarEnFormulario(newValue);
            }
        });
    }

    private void configurarTipo() {
        cmbTipo.valueProperty().addListener((obs, oldValue, newValue) -> actualizarCamposPorTipo(newValue));
    }

    private void actualizarCamposPorTipo(String tipo) {
        boolean esAnillo = "Anillo".equals(tipo);
        boolean esCollar = "Collar".equals(tipo);

        boolean esPulsera = "Pulsera".equals(tipo);
        camposPulsera.setVisible(esPulsera);
        camposPulsera.setManaged(esPulsera);
        if (!esPulsera) {
            txtCierre.clear();
            txtEslabones.clear();
            txtLongitud.clear();
            cmbAjustable.setValue(null);
        }

        cmbMaterial.setVisible(esAnillo);
        cmbMaterial.setManaged(esAnillo);
        lblMaterial.setVisible(esAnillo);
        lblMaterial.setManaged(esAnillo);
        chkEsDeCompromiso.setVisible(esAnillo);
        chkEsDeCompromiso.setManaged(esAnillo);
        lblCompromiso.setVisible(esAnillo);
        lblCompromiso.setManaged(esAnillo);

        cmbLargo.setVisible(esCollar);
        cmbLargo.setManaged(esCollar);
        lblLargo.setVisible(esCollar);
        lblLargo.setManaged(esCollar);
        chkTieneDije.setVisible(esCollar);
        chkTieneDije.setManaged(esCollar);
        lblDije.setVisible(esCollar);
        lblDije.setManaged(esCollar);

        if (esAnillo) {
            cmbLargo.setValue(null);
            chkTieneDije.setSelected(false);
        } else if (esCollar) {
            cmbMaterial.setValue(null);
            chkEsDeCompromiso.setSelected(false);
        } else {
            cmbMaterial.setValue(null);
            cmbLargo.setValue(null);
            chkEsDeCompromiso.setSelected(false);
            chkTieneDije.setSelected(false);
        }
    }

    @FXML
    private void onCrear() {
        try {
            Joya joya = construirJoyaDesdeFormulario();
            joyaRepository.crear(joya);
            mostrarInfo("Éxito", "La joya fue creada correctamente.");
            cargarJoyas();
            limpiarFormulario();
        } catch (JoyaException e) {
            mostrarError("No se pudo crear", e.getMessage());
        } catch (Exception e) {
            mostrarError("Error inesperado", "Ocurrió un error al crear la joya: " + e.getMessage());
        }
    }

    @FXML
    private void onActualizar() {
        Joya seleccionada = tblJoyas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAdvertencia("Selección requerida", "Seleccione una joya de la tabla para actualizar.");
            return;
        }
        if (!confirmar("Confirmar actualización", "¿Desea actualizar la joya con ID " + seleccionada.getId() + "?")) {
            return;
        }
        try {
            Joya joya = construirJoyaDesdeFormulario();
            if (!seleccionada.getId().equals(joya.getId())) {
                throw new JoyaException("No se puede cambiar el ID al actualizar. Use el ID original o cree un nuevo registro.");
            }
            joyaRepository.actualizar(joya);
            mostrarInfo("Éxito", "La joya fue actualizada correctamente.");
            cargarJoyas();
            seleccionarPorId(joya.getId());
        } catch (JoyaException e) {
            mostrarError("No se pudo actualizar", e.getMessage());
        } catch (Exception e) {
            mostrarError("Error inesperado", "Ocurrió un error al actualizar la joya: " + e.getMessage());
        }
    }

    @FXML
    private void onEliminar() {
        Joya seleccionada = tblJoyas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAdvertencia("Selección requerida", "Seleccione una joya de la tabla para eliminar.");
            return;
        }
        if (!confirmar("Confirmar eliminación", "¿Está seguro de eliminar la joya con ID " + seleccionada.getId() + "?\nEsta acción no se puede deshacer.")) {
            return;
        }
        try {
            joyaRepository.eliminarPorId(seleccionada.getId());
            mostrarInfo("Éxito", "La joya fue eliminada correctamente.");
            cargarJoyas();
            limpiarFormulario();
        } catch (JoyaException e) {
            mostrarError("No se pudo eliminar", e.getMessage());
        } catch (Exception e) {
            mostrarError("Error inesperado", "Ocurrió un error al eliminar la joya: " + e.getMessage());
        }
    }

    @FXML
    private void onBuscarPorId() {
        try {
            Long id = parseLong(txtId.getText(), "ID");
            Optional<Joya> encontrada = joyaRepository.mostrarPorId(id);
            if (encontrada.isPresent()) {
                txtFiltro.clear();
                seleccionarPorId(id);
                cargarEnFormulario(encontrada.get());
                mostrarInfo("Búsqueda", "Joya encontrada y cargada en el formulario.");
            } else {
                mostrarAdvertencia("No encontrada", "No existe una joya con el ID " + id + ".");
            }
        } catch (JoyaException e) {
            mostrarError("Búsqueda inválida", e.getMessage());
        } catch (Exception e) {
            mostrarError("Error inesperado", "Ocurrió un error al buscar la joya: " + e.getMessage());
        }
    }

    @FXML
    private void onConsultarSeleccion() {
        Joya seleccion = tblJoyas.getSelectionModel().getSelectedItem();
        if (seleccion == null) {
            mostrarAdvertencia("Selección requerida", "Seleccione una fila para consultar.");
            return;
        }
        try {
            Optional<Joya> resultado = joyaRepository.mostrarPorId(seleccion.getId());
            if (resultado.isEmpty()) {
                mostrarAdvertencia("Registro no encontrado", "La joya ya no está en Oracle.");
                return;
            }
            Joya joya = resultado.get();
            mostrarInfo("Detalle desde Oracle", joya.getTipo() + " · ID " + joya.getId()
                    + "\nDescripción: " + joya.getDescripcion()
                    + "\nAño: " + joya.getAnioElaboracion() + "\nPeso: " + joya.getPesoGramos() + " g"
                    + "\nCertificado: " + (joya.getTieneCertificado() ? "Sí" : "No")
                    + "\nMaterial / largo / cierre: " + obtenerMaterialOLargo(joya)
                    + "\n" + obtenerDetalle(joya));
        } catch (JoyaException e) {
            mostrarError("Error al consultar", e.getMessage());
        }
    }

    @FXML
    private void onListar() {
        cargarJoyas();
        mostrarInfo("Listado", "Se cargaron " + joyas.size() + " joya(s).");
    }

    @FXML
    private void onLimpiar() {
        limpiarFormulario();
    }

    private void cargarJoyas() {
        try {
            joyas.setAll(joyaRepository.listar());
        } catch (JoyaException e) {
            mostrarError("Error al listar", e.getMessage());
        }
    }

    private Joya construirJoyaDesdeFormulario() throws JoyaException {
        Long id = parseLong(txtId.getText(), "ID");
        String descripcion = txtDescripcion.getText();
        Integer anio = parseInteger(txtAnioElaboracion.getText(), "Año de elaboración");
        Double peso = parseDouble(txtPesoGramos.getText(), "Peso en gramos");
        Boolean tieneCertificado = chkTieneCertificado.isSelected();
        String tipo = cmbTipo.getValue();

        if (tipo == null || tipo.trim().isEmpty()) {
            throw new JoyaException("Debe seleccionar el tipo de joya.");
        }

        if ("Anillo".equals(tipo)) {
            Boolean esDeCompromiso = chkEsDeCompromiso.isSelected();
            String material = cmbMaterial.getValue();
            return new Anillo(id, tieneCertificado, descripcion, anio, peso, esDeCompromiso, material);
        }

        if ("Collar".equals(tipo)) {
            Boolean tieneDije = chkTieneDije.isSelected();
            String largo = cmbLargo.getValue();
            return new Collar(id, tieneCertificado, descripcion, anio, peso, tieneDije, largo);
        }

        if ("Pulsera".equals(tipo)) {
            String cierre = txtCierre.getText().trim();
            if (cierre.isEmpty() || cierre.length() > 40) {
                throw new JoyaException("Escriba un tipo de cierre de 1 a 40 caracteres.");
            }
            if (cmbAjustable.getValue() == null) {
                throw new JoyaException("Seleccione Sí o No en Ajustable.");
            }
            int eslabones = parseInteger(txtEslabones.getText(), "Eslabones");
            double longitud = parseDouble(txtLongitud.getText(), "Longitud");
            return new Pulsera(id, tieneCertificado, descripcion, anio, peso, cierre,
                    "Sí".equals(cmbAjustable.getValue()), eslabones, longitud);
        }

        throw new JoyaException("El tipo de joya seleccionado no es válido.");
    }

    private void cargarEnFormulario(Joya joya) {
        txtId.setText(String.valueOf(joya.getId()));
        txtDescripcion.setText(joya.getDescripcion());
        txtAnioElaboracion.setText(String.valueOf(joya.getAnioElaboracion()));
        txtPesoGramos.setText(String.valueOf(joya.getPesoGramos()));
        chkTieneCertificado.setSelected(Boolean.TRUE.equals(joya.getTieneCertificado()));
        cmbTipo.setValue(joya.getTipo());

        if (joya instanceof Anillo) {
            Anillo anillo = (Anillo) joya;
            chkEsDeCompromiso.setSelected(Boolean.TRUE.equals(anillo.getEsDeCompromiso()));
            cmbMaterial.setValue(anillo.getMaterial());
            chkTieneDije.setSelected(false);
            cmbLargo.setValue(null);
        } else if (joya instanceof Collar) {
            Collar collar = (Collar) joya;
            chkTieneDije.setSelected(Boolean.TRUE.equals(collar.getTieneDije()));
            cmbLargo.setValue(collar.getLargo());
            chkEsDeCompromiso.setSelected(false);
            cmbMaterial.setValue(null);
        } else if (joya instanceof Pulsera) {
            Pulsera pulsera = (Pulsera) joya;
            txtCierre.setText(pulsera.getTipoCierre());
            cmbAjustable.setValue(pulsera.getAjustable() ? "Sí" : "No");
            txtEslabones.setText(pulsera.getCantidadEslabones().toString());
            txtLongitud.setText(pulsera.getLongitudCm().toString());
        }
        actualizarCamposPorTipo(joya.getTipo());
    }

    private void limpiarFormulario() {
        txtId.clear();
        txtDescripcion.clear();
        txtAnioElaboracion.clear();
        txtPesoGramos.clear();
        chkTieneCertificado.setSelected(false);
        cmbTipo.setValue(null);
        cmbMaterial.setValue(null);
        cmbLargo.setValue(null);
        chkEsDeCompromiso.setSelected(false);
        chkTieneDije.setSelected(false);
        tblJoyas.getSelectionModel().clearSelection();
        btnActualizar.setDisable(true);
        btnEliminar.setDisable(true);
        actualizarCamposPorTipo(null);
    }

    private void seleccionarPorId(Long id) {
        for (Joya joya : joyas) {
            if (joya.getId().equals(id)) {
                tblJoyas.getSelectionModel().select(joya);
                tblJoyas.scrollTo(joya);
                return;
            }
        }
    }

    private Long parseLong(String valor, String campo) throws JoyaException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new JoyaException("El campo " + campo + " es obligatorio.");
        }
        try {
            long numero = Long.parseLong(valor.trim());
            if (numero <= 0) {
                throw new JoyaException("El campo " + campo + " debe ser un entero positivo.");
            }
            return numero;
        } catch (NumberFormatException e) {
            throw new JoyaException("El campo " + campo + " debe ser un número entero válido.");
        }
    }

    private Integer parseInteger(String valor, String campo) throws JoyaException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new JoyaException("El campo " + campo + " es obligatorio.");
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            throw new JoyaException("El campo " + campo + " debe ser un número entero válido.");
        }
    }

    private Double parseDouble(String valor, String campo) throws JoyaException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new JoyaException("El campo " + campo + " es obligatorio.");
        }
        try {
            double numero = Double.parseDouble(valor.trim().replace(',', '.'));
            if (Double.isNaN(numero) || Double.isInfinite(numero)) {
                throw new JoyaException("El campo " + campo + " debe ser un número válido.");
            }
            return numero;
        } catch (NumberFormatException e) {
            throw new JoyaException("El campo " + campo + " debe ser un número válido (ej: 12.5).");
        }
    }

    private double calcularValorEstimado(Double pesoGramos) {
        if (pesoGramos == null) {
            return 0.0;
        }
        return pesoGramos * VALOR_GRAMO;
    }

    private String obtenerMaterialOLargo(Joya joya) {
        if (joya instanceof Anillo) {
            return ((Anillo) joya).getMaterial();
        }
        if (joya instanceof Collar) {
            return ((Collar) joya).getLargo();
        }
        if (joya instanceof Pulsera) {
            return ((Pulsera) joya).getTipoCierre();
        }
        return "";
    }

    private String obtenerDetalle(Joya joya) {
        if (joya instanceof Anillo) {
            return Boolean.TRUE.equals(((Anillo) joya).getEsDeCompromiso()) ? "Compromiso: Sí" : "Compromiso: No";
        }
        if (joya instanceof Collar) {
            return Boolean.TRUE.equals(((Collar) joya).getTieneDije()) ? "Dije: Sí" : "Dije: No";
        }
        if (joya instanceof Pulsera) {
            Pulsera pulsera = (Pulsera) joya;
            return pulsera.getCantidadEslabones() + " eslabones · " + pulsera.getLongitudCm()
                    + " cm · Ajustable: " + (pulsera.getAjustable() ? "Sí" : "No");
        }
        return "";
    }

    private boolean confirmar(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        Optional<ButtonType> resultado = alert.showAndWait();
        return resultado.isPresent() && resultado.get() == ButtonType.OK;
    }

    private void mostrarInfo(String titulo, String mensaje) {
        mostrarAlerta(Alert.AlertType.INFORMATION, titulo, mensaje);
    }

    private void mostrarAdvertencia(String titulo, String mensaje) {
        mostrarAlerta(Alert.AlertType.WARNING, titulo, mensaje);
    }

    private void mostrarError(String titulo, String mensaje) {
        mostrarAlerta(Alert.AlertType.ERROR, titulo, mensaje);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
