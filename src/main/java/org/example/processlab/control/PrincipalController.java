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
import java.util.function.Function;

public class PrincipalController {
    @FXML private ComboBox<String> tarea, modo, entrada, stdoutDestino, stderrDestino;
    @FXML private Spinner<Integer> instancias;
    @FXML private TextField limite, palabra, ficheroEntrada, ficheroStdout, ficheroStderr, directorio;
    @FXML private TextArea textoEntrada, stdout, stderr;
    @FXML private VBox primePanel, textPanel, textoPanel, ficheroPanel;
    @FXML private TableView<Ejecucion> tabla;
    @FXML private Label estado, stdoutInfo, stderrInfo;
    @FXML private Button ejecutar, detener;
    private final GestorProcesos gestor = new GestorProcesos();
    private final DateTimeFormatter hora = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());
    private Timeline monitor;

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
        monitor = new Timeline(new KeyFrame(Duration.millis(150), e -> actualizarMonitor()));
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
        boolean individual = "Individual".equals(modo.getValue());
        visible(primePanel, prime || pipeline);
        visible(textPanel, !prime);
        entrada.setDisable(pipeline);
        visible(textoPanel, !prime && !pipeline && "Texto".equals(entrada.getValue()));
        visible(ficheroPanel, !prime && !pipeline && !"Texto".equals(entrada.getValue()));
        instancias.setDisable(individual);
        if (individual) instancias.getValueFactory().setValue(1);
        ficheroStdout.setDisable(!"Fichero".equals(stdoutDestino.getValue()));
        ficheroStderr.setDisable(!"Fichero".equals(stderrDestino.getValue()));
        ejecutar.setDisable(pipeline || !individual);
        estado.setText(pipeline || !individual
                ? "Esta modalidad está pendiente de implementación."
                : "Preparado para una ejecución individual.");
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
        boolean prime = "PrimeBenchmark".equals(tarea.getValue());
        c.setTarea(prime ? TipoTarea.PRIME_BENCHMARK : TipoTarea.TEXT_ANALYZER);
        if (prime) {
            int n;
            try { n = Integer.parseInt(limite.getText().trim()); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Introduce un límite entero válido."); }
            if (n < 2) throw new IllegalArgumentException("El límite debe ser como mínimo 2.");
            c.setArgumentos(List.of(Integer.toString(n)));
        } else {
            if (palabra.getText().isBlank()) throw new IllegalArgumentException("Introduce la palabra buscada.");
            if ("Fichero por argumento".equals(entrada.getValue())) {
                if (archivo(ficheroEntrada) == null) throw new IllegalArgumentException("Selecciona el fichero de entrada.");
                c.setArgumentos(List.of(ficheroEntrada.getText().trim(), palabra.getText().trim()));
            } else {
                c.setArgumentos(List.of(palabra.getText().trim()));
                if ("Fichero a stdin".equals(entrada.getValue())) {
                    c.setOrigenEntrada(OrigenEntrada.FICHERO);
                    c.setFicheroEntrada(archivo(ficheroEntrada));
                }
            }
            c.setTextoEntrada(textoEntrada.getText());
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
            Ejecucion e = gestor.lanzar(configuracion());
            tabla.getItems().setAll(gestor.getEjecuciones());
            tabla.getSelectionModel().select(e);
            estado.setText(e.getEstado() == EstadoEjecucion.ERROR
                    ? e.getMensajeError() : "Proceso iniciado. PID " + e.getPid());
        } catch (RuntimeException e) { error(e); }
    }

    @FXML private void detener() {
        Ejecucion seleccionada = tabla.getSelectionModel().getSelectedItem();
        if (seleccionada == null) return;
        try {
            gestor.solicitarDetencion(seleccionada);
            tabla.refresh();
            mostrarSeleccion();
            estado.setText("Solicitud de detención registrada.");
        } catch (RuntimeException e) { error(e); }
    }

    private void actualizarMonitor() {
        for (Ejecucion e : gestor.getEjecuciones()) {
            if (e.getEstado() == EstadoEjecucion.EJECUTANDO
                    || e.getEstado() == EstadoEjecucion.DETENCION_SOLICITADA) {
                try { gestor.comprobarFin(e); }
                catch (RuntimeException fallo) { error(fallo); }
            }
        }
        tabla.refresh();
        mostrarSeleccion();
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
        if (e == null) {
            stdout.clear(); stderr.clear();
            stdoutInfo.setText("Selecciona una ejecución");
            stderrInfo.setText("Selecciona una ejecución");
            return;
        }
        ConfiguracionEjecucion c = e.getConfiguracion();
        if (!stdout.getText().equals(e.getStdout())) stdout.setText(e.getStdout());
        if (!stderr.getText().equals(e.getStderr())) stderr.setText(e.getStderr());
        stdoutInfo.setText(informacion(c.getDestinoStdout(), c.getFicheroStdout(), e));
        stderrInfo.setText(informacion(c.getDestinoStderr(), c.getFicheroStderr(), e)
                + (e.getMensajeError().isBlank() ? "" : " · " + e.getMensajeError()));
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
}
