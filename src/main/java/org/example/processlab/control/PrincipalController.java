package org.example.processlab.control;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.DirectoryChooser;
import javafx.util.Duration;
import org.example.processlab.modelo.*;

import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class PrincipalController {
    @FXML private ComboBox<String> tarea, modo, entrada, stdoutDestino, stderrDestino;
    @FXML private Spinner<Integer> instancias;
    @FXML private TextField limite, palabra, ficheroEntrada, ficheroStdout, ficheroStderr, directorio;
    @FXML private TextArea textoEntrada, stdout, stderr;
    @FXML private VBox primePanel, textPanel, textoPanel, ficheroPanel;
    @FXML private TableView<Ejecucion> tabla;
    @FXML private Label estado, stdoutInfo, stderrInfo;
    @FXML private Button ejecutar, detener, limpiar;
    private final GestorProcesos gestor = new GestorProcesos();
    private final DateTimeFormatter hora = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());
    private Timeline monitor;
    private final Tooltip ayudaDetener = new Tooltip();
    private final Map<Long, EstadoEjecucion> estadosMostrados = new HashMap<>();
    private final TableView<GrupoEjecuciones> pruebas = new TableView<>();

    @FXML
    private void initialize() {
        tarea.setItems(FXCollections.observableArrayList("TextAnalyzer", "PrimeBenchmark", "Pipeline"));
        modo.setItems(FXCollections.observableArrayList("Individual", "Secuencial", "Paralelo"));
        entrada.setItems(FXCollections.observableArrayList("Texto", "Fichero por argumento", "Fichero a stdin"));
        for (ComboBox<String> destino : List.of(stdoutDestino, stderrDestino)) {
            destino.setItems(FXCollections.observableArrayList("Capturar", "Fichero", "Descartar"));
            destino.getSelectionModel().selectFirst();
        }
        instancias.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 1));
        tarea.getSelectionModel().selectFirst();
        modo.getSelectionModel().selectFirst();
        entrada.getSelectionModel().selectFirst();
        columna("ID", e -> Long.toString(e.getId()), 55);
        columna("PID", e -> valor(e.getPid()), 85);
        columna("Tarea", e -> e.getConfiguracion().getTarea().toString(), 150);
        columna("Modo", e -> e.getConfiguracion().getModo().toString(), 100);
        columna("Estado", e -> e.getEstado().toString(), 170);
        columna("Inicio", e -> tiempo(e.getInicioMillis()), 110);
        columna("Fin", e -> tiempo(e.getFinMillis()), 110);
        columna("Duración (ms)", e -> valor(e.getDuracionMillis()), 110);
        columna("Código", e -> valor(e.getCodigoSalida()), 70);
        tabla.setPlaceholder(new Label("Las ejecuciones aparecerán aquí"));
        tabla.getSelectionModel().selectedItemProperty().addListener((o, antes, actual) -> mostrarSeleccion());
        tarea.valueProperty().addListener((o, a, b) -> actualizarFormulario());
        modo.valueProperty().addListener((o, a, b) -> actualizarFormulario());
        entrada.valueProperty().addListener((o, a, b) -> actualizarFormulario());
        stdoutDestino.valueProperty().addListener((o, a, b) -> actualizarFormulario());
        stderrDestino.valueProperty().addListener((o, a, b) -> actualizarFormulario());
        actualizarFormulario();
        prepararTablaPruebas();
        detener.setTooltip(ayudaDetener);
        monitor = new Timeline(new KeyFrame(Duration.millis(20), e -> actualizarMonitor()));
        monitor.setCycleCount(Timeline.INDEFINITE);
        tabla.sceneProperty().addListener((o, anterior, actual) -> {
            if (actual == null) monitor.stop();
            else monitor.play();
        });
    }

    private void columna(String titulo, Function<Ejecucion, String> lectura, double ancho) {
        TableColumn<Ejecucion, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(dato -> new ReadOnlyStringWrapper(lectura.apply(dato.getValue())));
        columna.setPrefWidth(ancho);
        tabla.getColumns().add(columna);
    }

    private String valor(Object dato) { return dato == null ? "—" : dato.toString(); }
    private String tiempo(Long millis) { return millis == null ? "—" : hora.format(Instant.ofEpochMilli(millis)); }
    private void visible(VBox panel, boolean mostrar) {
        panel.setVisible(mostrar);
        panel.setManaged(mostrar);
    }

    private void actualizarFormulario() {
        boolean prime = "PrimeBenchmark".equals(tarea.getValue());
        boolean pipeline = "Pipeline".equals(tarea.getValue());
        modo.setDisable(!prime);
        if (!prime) modo.getSelectionModel().selectFirst();
        boolean individual = "Individual".equals(modo.getValue());
        visible(primePanel, prime || pipeline);
        visible(textPanel, !prime);
        entrada.setDisable(pipeline);
        visible(textoPanel, !prime && !pipeline && "Texto".equals(entrada.getValue()));
        visible(ficheroPanel, !prime && !pipeline && !"Texto".equals(entrada.getValue()));
        instancias.setDisable(individual || !prime);
        if (individual || !prime) instancias.getValueFactory().setValue(1);
        ficheroStdout.setDisable(!"Fichero".equals(stdoutDestino.getValue()));
        ficheroStderr.setDisable(!"Fichero".equals(stderrDestino.getValue()));
        ejecutar.setDisable(false);
        estado.setText(pipeline ? "PrimeBenchmark → TextAnalyzer. Dos procesos por pipeline."
                : "Preparado. Las pruebas múltiples generan una fila por proceso.");
    }

    private File archivo(TextField campo) {
        return campo.getText().isBlank() ? null : new File(campo.getText().trim());
    }

    private DestinoSalida destino(ComboBox<String> campo) {
        return switch (campo.getValue()) {
            case "Fichero" -> DestinoSalida.FICHERO;
            case "Descartar" -> DestinoSalida.DESCARTAR;
            default -> DestinoSalida.CAPTURAR;
        };
    }

    private ConfiguracionEjecucion configuracion() {
        ConfiguracionEjecucion c = new ConfiguracionEjecucion();
        boolean prime = !"TextAnalyzer".equals(tarea.getValue());
        c.setTarea(prime ? TipoTarea.PRIME_BENCHMARK : TipoTarea.TEXT_ANALYZER);
        if (prime) {

            int n;
            try {
                n = Integer.parseInt(limite.getText().trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Introduce un límite entero válido.");
            }

            if (n < 2)
                throw new IllegalArgumentException("El límite debe ser como mínimo 2.");
            c.setArgumentos(List.of(Integer.toString(n)));
        }

        else {
            if (palabra.getText().isBlank())
                throw new IllegalArgumentException("Introduce la palabra buscada.");

            if ("Fichero por argumento".equals(entrada.getValue())) {
                if (archivo(ficheroEntrada) == null)
                    throw new IllegalArgumentException("Selecciona el fichero de entrada.");
                c.setArgumentos(List.of(ficheroEntrada.getText().trim(), palabra.getText().trim()));

            }

            else {
                c.setArgumentos(List.of(palabra.getText().trim()));
                if ("Fichero a stdin".equals(entrada.getValue())) {
                    c.setOrigenEntrada(OrigenEntrada.FICHERO);
                    c.setFicheroEntrada(archivo(ficheroEntrada));
                }
            }

            c.setTextoEntrada(textoEntrada.getText());
        }

        if ("PrimeBenchmark".equals(tarea.getValue())) {
            c.setModo(switch (modo.getValue()) {
                case "Secuencial" -> ModoEjecucion.SECUENCIAL;
                case "Paralelo" -> ModoEjecucion.PARALELO;
                default -> ModoEjecucion.INDIVIDUAL;
            });
            c.setNumeroProcesos(instancias.getValue());
        }

        c.setDestinoStdout(destino(stdoutDestino));
        c.setDestinoStderr(destino(stderrDestino));
        c.setFicheroStdout(archivo(ficheroStdout));
        c.setFicheroStderr(archivo(ficheroStderr));
        c.setDirectorioTrabajo(archivo(directorio));

        return c;
    }

    @FXML private void ejecutar() {
        try {
            ConfiguracionEjecucion c = configuracion();
            Ejecucion seleccion;

            if ("Pipeline".equals(tarea.getValue())) {
                GrupoEjecuciones grupo = gestor.lanzarPipeline(c, palabra.getText().trim());
                seleccion = grupo.getEjecuciones().get(1);

            }

            else if (c.getTarea() == TipoTarea.PRIME_BENCHMARK) {
                GrupoEjecuciones grupo = gestor.lanzarGrupo(c);
                seleccion = grupo.getEjecuciones().get(0);
            }

            else {
                seleccion = gestor.lanzar(c);
            }

            tabla.getItems().setAll(gestor.getEjecuciones());
            limpiar.setDisable(gestor.hayEjecucionesPendientes());
            pruebas.getItems().setAll(gestor.getGroups());
            tabla.getSelectionModel().select(seleccion);
            estado.setText(seleccion.getEstado() == EstadoEjecucion.ERROR ?
                    seleccion.getMensajeError() : "Ejecución registrada. Selecciona una fila para consultar sus resultados.");

        } catch (RuntimeException e) { error(e); }
    }

    @FXML private void detener() {
        Ejecucion seleccionada = tabla.getSelectionModel().getSelectedItem();
        if (seleccionada == null)
            return;

        try {
            gestor.solicitarDetencion(seleccionada);
            tabla.refresh();
            mostrarSeleccion();
            estado.setText(seleccionada.getEstado() == EstadoEjecucion.DETENCION_SOLICITADA
                    ? "Detención solicitada para el proceso " + seleccionada.getId() + "."
                    : "El proceso seleccionado ya había terminado.");
        } catch (RuntimeException e) { error(e); }
    }

    private void actualizarMonitor() {
        try {
            gestor.actualizar();
        } catch (RuntimeException fallo) {
            error(fallo);
        }

        boolean cambios = false;
        for (Ejecucion ejecucion : gestor.getEjecuciones()) {
            EstadoEjecucion anterior = estadosMostrados.put(
                    ejecucion.getId(), ejecucion.getEstado()
            );
            if (anterior != ejecucion.getEstado()) {
                cambios = true;
            }
        }

        if (cambios) {
            tabla.refresh();
            pruebas.refresh();
            mostrarSeleccion();
        }

        limpiar.setDisable(gestor.hayEjecucionesPendientes());
    }
    private String informacion(DestinoSalida destino, File fichero, Ejecucion e) {
        return switch (destino) {
            case DESCARTAR -> "Salida descartada";
            case FICHERO -> {
                File base = e.getConfiguracion().getDirectorioTrabajo();
                if (base == null) base = new File(System.getProperty("user.dir"));
                File ruta = fichero.isAbsolute() ? fichero : new File(base, fichero.getPath());
                yield "Fichero: " + ruta.toPath().toAbsolutePath().normalize();
            }
            case CAPTURAR -> e.getEstado() == EstadoEjecucion.EJECUTANDO
                    || e.getEstado() == EstadoEjecucion.DETENCION_SOLICITADA
                    ? "Capturando. El resultado se mostrará al finalizar."
                    : "Salida capturada";
        };
    }

    private void mostrarSeleccion() {
        Ejecucion e = tabla.getSelectionModel().getSelectedItem();
        detener.setDisable(e == null || e.getEstado() != EstadoEjecucion.EJECUTANDO);
        ayudaDetener.setText(e == null
                ? "Selecciona un proceso en el monitor de ejecuciones."
                : "Solicitar la detención del proceso seleccionado: " + e.getId());
        if (e == null) {
            mostrarSalida(stdout, "");
            mostrarSalida(stderr, "");
            stdoutInfo.setText("Selecciona una ejecución");
            stderrInfo.setText("Selecciona una ejecución");
            return;
        }
        ConfiguracionEjecucion c = e.getConfiguracion();
        mostrarSalida(stdout, e.getStdout());
        mostrarSalida(stderr, e.getStderr());
        stdoutInfo.setText(gestor.esProductorPipeline(e)
                ? "Salida conectada a TextAnalyzer mediante una tubería"
                : informacion(c.getDestinoStdout(), c.getFicheroStdout(), e));
        stderrInfo.setText(informacion(c.getDestinoStderr(), c.getFicheroStderr(), e)
                + (e.getMensajeError().isBlank() ? "" : " · " + e.getMensajeError()));
    }

    private void mostrarSalida(TextArea area, String texto) {
        if (area.getText().equals(texto))
            return;

        area.setText(texto);
        area.positionCaret(0);
        area.setScrollTop(0);
    }

    private void error(RuntimeException e) {
        estado.setText(e.getMessage() == null ? e.toString() : e.getMessage());
    }

    private void elegir(TextField campo, boolean guardar) {
        FileChooser selector = new FileChooser();
        selector.setTitle(guardar ? "Seleccionar destino" : "Seleccionar entrada");
        File fichero = guardar ? selector.showSaveDialog(tabla.getScene().getWindow())
                : selector.showOpenDialog(tabla.getScene().getWindow());
        if (fichero != null) campo.setText(fichero.getAbsolutePath());
    }
    @FXML private void elegirEntrada() { elegir(ficheroEntrada, false); }
    @FXML private void elegirStdout() { if ("Fichero".equals(stdoutDestino.getValue())) elegir(ficheroStdout, true); }
    @FXML private void elegirStderr() { if ("Fichero".equals(stderrDestino.getValue())) elegir(ficheroStderr, true); }
    @FXML private void elegirDirectorio() {
        DirectoryChooser selector = new DirectoryChooser();
        File carpeta = selector.showDialog(tabla.getScene().getWindow());
        if (carpeta != null) directorio.setText(carpeta.getAbsolutePath());
    }

    private void columnaPrueba(String titulo,
            Function<GrupoEjecuciones, String> lectura, double ancho) {
        TableColumn<GrupoEjecuciones, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(dato ->
                new ReadOnlyStringWrapper(lectura.apply(dato.getValue())));
        columna.setPrefWidth(ancho);
        pruebas.getColumns().add(columna);
    }

    private void prepararTablaPruebas() {
        columnaPrueba("Prueba", g -> Long.toString(g.getId()), 60);
        columnaPrueba("Tarea", g -> g.isPipeline() ? "Pipeline" : "PrimeBenchmark", 140);
        columnaPrueba("Modo", g -> g.getModo().toString(), 100);
        columnaPrueba("Procesos", g -> Integer.toString(g.getCantidad()), 80);
        columnaPrueba("Parámetros", GrupoEjecuciones::getParametros, 100);
        columnaPrueba("Estado", GrupoEjecuciones::getEstado, 110);
        columnaPrueba("Total (ms)", g -> g.getDuracionMillis() == null
                ? "—" : String.format(java.util.Locale.ROOT, "%.3f", g.getDuracionMillis()), 110);
        pruebas.setPrefHeight(170);
        pruebas.setMinHeight(100);
        pruebas.setPlaceholder(new Label("Ejecuta pruebas con 1, 5, 10, 20, 50 y 100 procesos"));
        VBox zona = (VBox) tabla.getParent();
        Label titulo = new Label("Resultados de las pruebas");
        titulo.getStyleClass().add("seccion");
        zona.getChildren().add(2, titulo);
        zona.getChildren().add(3, pruebas);
    }

    @FXML
    private void limpiar() {
        try {
            gestor.limpiarHistorial();
            estadosMostrados.clear();
            tabla.getSelectionModel().clearSelection();
            pruebas.getSelectionModel().clearSelection();
            tabla.getItems().clear();
            pruebas.getItems().clear();
            mostrarSeleccion();
            estado.setText("Monitor y resultados de pruebas limpiados.");
        } catch (RuntimeException e) {
            error(e);
        }
    }
}
