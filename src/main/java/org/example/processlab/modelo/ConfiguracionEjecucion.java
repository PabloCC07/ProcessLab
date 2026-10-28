package org.example.processlab.modelo;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ConfiguracionEjecucion {
    private TipoTarea tarea;
    private ModoEjecucion modo;
    private int numeroProcesos;
    private List<String> argumentos;
    private OrigenEntrada origenEntrada;
    private String textoEntrada;
    private File ficheroEntrada;
    private DestinoSalida destinoStdout, destinoStderr;
    private File ficheroStdout, ficheroStderr;
    private File directorioTrabajo;

    /**
     * Constructor sin parámetros que usa los valores predeterminados
     */
    public ConfiguracionEjecucion() {
        this.tarea = TipoTarea.TEXT_ANALYZER;
        this.modo = ModoEjecucion.INDIVIDUAL;
        this.numeroProcesos = 1;
        this.argumentos = new ArrayList<>();
        this.origenEntrada = OrigenEntrada.TEXTO;
        this.textoEntrada = "";
        this.destinoStdout = DestinoSalida.CAPTURAR;
        this.destinoStderr = DestinoSalida.CAPTURAR;
    }

    /**
     * Constructor de copia que crea un objeto nuevo utilizando los valores de una
     * configuración existente. Primero comprueba que otra no sea null, luego copia sus
     * atributos. Así, ambas configuraciones empiezan con los mismos argumentos, pero
     * no comparten la misma lista
     *
     * @param otra configuración que se quiere copiar. No puede ser null
     */
    public ConfiguracionEjecucion(ConfiguracionEjecucion otra) {
        if (otra == null) {
            throw new IllegalArgumentException(
                    "La configuración que se quiere copiar no puede ser null"
            );
        }

        this.tarea = otra.tarea;
        this.modo = otra.modo;
        this.numeroProcesos = otra.numeroProcesos;

        this.argumentos = new ArrayList<>(otra.argumentos);

        this.origenEntrada = otra.origenEntrada;
        this.textoEntrada = otra.textoEntrada;
        this.ficheroEntrada = otra.ficheroEntrada;

        this.destinoStdout = otra.destinoStdout;
        this.destinoStderr = otra.destinoStderr;

        this.ficheroStdout = otra.ficheroStdout;
        this.ficheroStderr = otra.ficheroStderr;
        this.directorioTrabajo = otra.directorioTrabajo;
    }

    /**
     * Crea una configuración con los datos que le proporcionamos en el momento,
     * usando los setters para validarlos antes de guardarlos.
     *
     * @param tarea
     * @param modo
     * @param numeroProcesos
     * @param argumentos
     * @param origenEntrada
     * @param textoEntrada
     * @param ficheroEntrada
     * @param destinoStdout
     * @param destinoStderr
     * @param ficheroStdout
     * @param ficheroStderr
     * @param directorioTrabajo
     */
    public ConfiguracionEjecucion(TipoTarea tarea, ModoEjecucion modo, int numeroProcesos, List<String> argumentos, OrigenEntrada origenEntrada, String textoEntrada, File ficheroEntrada, DestinoSalida destinoStdout, DestinoSalida destinoStderr, File ficheroStdout, File ficheroStderr, File directorioTrabajo) {
        setTarea(tarea);
        setModo(modo);
        setNumeroProcesos(numeroProcesos);
        setArgumentos(argumentos);
        setOrigenEntrada(origenEntrada);
        setTextoEntrada(textoEntrada);
        setFicheroEntrada(ficheroEntrada);
        setDestinoStdout(destinoStdout);
        setDestinoStderr(destinoStderr);
        setFicheroStdout(ficheroStdout);
        setFicheroStderr(ficheroStderr);
        setDirectorioTrabajo(directorioTrabajo);
    }

    public TipoTarea getTarea() {
        return tarea;
    }

    public void setTarea(TipoTarea tarea) {
        if (tarea == null)
            throw new IllegalArgumentException("La tarea no puede ser null");

        this.tarea = tarea;
    }

    public ModoEjecucion getModo() {
        return modo;
    }

    public void setModo(ModoEjecucion modo) {
        if (modo == null)
            throw new IllegalArgumentException("El modo no puede ser null");

        this.modo = modo;

        if (modo == ModoEjecucion.INDIVIDUAL)
            this.numeroProcesos = 1;
    }

    public int getNumeroProcesos() {
        return numeroProcesos;
    }

    public void setNumeroProcesos(int numeroProcesos) {
        if (numeroProcesos < 1)
            throw new IllegalArgumentException("El número de procesos debe ser mayor que 0");

        if (this.modo == ModoEjecucion.INDIVIDUAL && numeroProcesos != 1)
            throw new IllegalArgumentException("El modo individual solo permite un proceso");

        this.numeroProcesos = numeroProcesos;
    }

    public List<String> getArgumentos() {
        return new ArrayList<>(this.argumentos);
    }

    public void setArgumentos(List<String> valores) {
        if (valores == null)
            throw new IllegalArgumentException("La lista de argumentos no puede ser null");

        for (String argumento : valores) {
            if (argumento == null)
                throw new IllegalArgumentException("Los argumentos no pueden contener elementos null");
        }

        this.argumentos = new ArrayList<>(valores);
    }

    public OrigenEntrada getOrigenEntrada() {
        return origenEntrada;
    }

    public void setOrigenEntrada(OrigenEntrada origenEntrada) {
        if (origenEntrada == null)
            throw new IllegalArgumentException("El origen de entrada no puede ser null");

        this.origenEntrada = origenEntrada;
    }

    public String getTextoEntrada() {
        return textoEntrada;
    }

    public void setTextoEntrada(String textoEntrada) {
        if (textoEntrada == null)
            throw new IllegalArgumentException("El texto de entrada no puede ser null");

        this.textoEntrada = textoEntrada;
    }

    public File getFicheroEntrada() {
        return ficheroEntrada;
    }

    public void setFicheroEntrada(File ficheroEntrada) {
        this.ficheroEntrada = ficheroEntrada;
    }

    public DestinoSalida getDestinoStdout() {
        return destinoStdout;
    }

    public void setDestinoStdout(DestinoSalida destinoStdout) {
        if (destinoStdout == null)
            throw new IllegalArgumentException("El destino de stdout no puede ser null");

        this.destinoStdout = destinoStdout;
    }

    public DestinoSalida getDestinoStderr() {
        return destinoStderr;
    }

    public void setDestinoStderr(DestinoSalida destinoStderr) {
        if (destinoStderr == null)
            throw new IllegalArgumentException("El destino de stderr no puede ser null");

        this.destinoStderr = destinoStderr;
    }

    public File getFicheroStdout() {
        return ficheroStdout;
    }

    public void setFicheroStdout(File ficheroStdout) {
        this.ficheroStdout = ficheroStdout;
    }

    public File getFicheroStderr() {
        return ficheroStderr;
    }

    public void setFicheroStderr(File ficheroStderr) {
        this.ficheroStderr = ficheroStderr;
    }

    public File getDirectorioTrabajo() {
        return directorioTrabajo;
    }

    public void setDirectorioTrabajo(File directorioTrabajo) {
        this.directorioTrabajo = directorioTrabajo;
    }
}