package org.example.processlab.modelo;

import javax.swing.*;

public class Ejecucion {

    private long id;
    private ConfiguracionEjecucion configuracion;
    private Process proceso;
    private Long pid;
    private EstadoEjecucion estado;
    private Long inicioMillis, finMillis, duracionMillis;
    private Integer codigoSalida;
    private String stdout, stderr;
    private String mensajeError;

    public Ejecucion(long id, ConfiguracionEjecucion configuracion) {
        if (configuracion == null)
            throw new IllegalArgumentException("La configuración de la ejecución no puede ser null");

        this.id = id;

        /* Llamamos al constructor de copia para crear una a partir de la configuración recibida
         * en el constructor de Ejecucion con los mismos valores */
        this.configuracion = new ConfiguracionEjecucion(configuracion);
        this.proceso = null;
        this.pid = null;
        this.estado = EstadoEjecucion.PENDIENTE;
        this.inicioMillis = null;
        this.finMillis = null;
        this.duracionMillis = null;
        this.codigoSalida = null;
        this.stdout = "";
        this.stderr = "";
        this.mensajeError = "";
    }

    public long getId() {
        return id;
    }

    public Long getPid() {
        return pid;
    }

    public EstadoEjecucion getEstado() {
        return estado;
    }

    public Long getInicioMillis() {
        return inicioMillis;
    }

    public Long getFinMillis() {
        return finMillis;
    }

    public Long getDuracionMillis() {
        return duracionMillis;
    }

    public Integer getCodigoSalida() {
        return codigoSalida;
    }

    public String getStdout() {
        return stdout;
    }

    public String getStderr() {
        return stderr;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public ConfiguracionEjecucion getConfiguracion() {
        return new ConfiguracionEjecucion(configuracion);
    }

    public Process getProceso() {
        return proceso;
    }

    public void setStdout(String stdout) {
        if (stdout == null) {
            throw new IllegalArgumentException(
                    "La salida estándar no puede ser null"
            );
        }

        this.stdout = stdout;
    }

    public void setStderr(String stderr) {
        if (stderr == null) {
            throw new IllegalArgumentException(
                    "La salida de errores no puede ser null"
            );
        }

        this.stderr = stderr;
    }

    /**
     * Registra que el programa externo ya se ha iniciado, comprueba que no es null y está
     * PENDIENTE de ejecutar y guarda sus datos en un objeto Ejecución
     *
     * @param proceso Proceso que recibe el método
     */
    public void registrarInicio(Process proceso) {
        if (proceso == null)
            throw new IllegalArgumentException("El proceso no puede ser null");

        if (this.estado != EstadoEjecucion.PENDIENTE)
            throw new IllegalStateException("El estado del proceso debe estar en PENDIENTE");

        /*
        Si no saltan las excepciones, guardamos el proceso
         */
        this.proceso = proceso;

        /*
        Guardamos su PID
         */
        this.pid = proceso.pid();

        /*
        Guardamos el instante en el que registramos el inicio del proceso
         */
        this.inicioMillis = System.currentTimeMillis();

        /*
        Cambiamos el estado del proceso a EJECUTANDO
         */
        this.estado = EstadoEjecucion.EJECUTANDO;
    }

    /**
     * Comprueba que el estado se está ejecutando, y si es así cambia el estado a DETENCION_SOLICITADA
     */
    public void registrarSolicitudDetencion() {
        if (this.estado != EstadoEjecucion.EJECUTANDO)
            throw new IllegalStateException("Solo se puede registrar una solicitud de detención si la ejecución está en EJECUTANDO");

        this.estado = EstadoEjecucion.DETENCION_SOLICITADA;
    }

    /**
     * Comprueba que el proceso ha finalizado correctmente y se encuentra en un estado correcto y cambia
     * los parámetros necesarios el estado del proceso según que condiciones cumpla
     * @param codigo codigo del proceso
     */
    public void registrarFin(int codigo) {
        if (this.estado != EstadoEjecucion.EJECUTANDO &&
                this.estado != EstadoEjecucion.DETENCION_SOLICITADA)
            throw new IllegalStateException("El estado del proceso debe ser EJECUTANDO o DETENCION_SOLICITADA");

        if (proceso == null)
            throw new IllegalStateException("No hay un proceso registrado");

        if (this.proceso.isAlive())
            throw new IllegalStateException("El proceso todavía está ejecutándose");

        if (this.proceso.exitValue() != codigo)
            throw new IllegalArgumentException("El código de salida no coincide con el código del proceso");

        /*
        Una vez pasadas todas las comprobaciones, guardamos los atributos y calculamos el tiempo de duración
         */
        this.codigoSalida = codigo;
        this.finMillis = System.currentTimeMillis();
        this.duracionMillis = this.finMillis - this.inicioMillis;

        /*
        Asignamos el estado final
         */
        if (this.estado == EstadoEjecucion.DETENCION_SOLICITADA)
            this.estado = EstadoEjecucion.CANCELADO;

        else if (this.estado == EstadoEjecucion.EJECUTANDO && codigo == 0)
            this.estado = EstadoEjecucion.FINALIZADO;

        else if (this.estado == EstadoEjecucion.EJECUTANDO && codigo != 0)
            this.estado = EstadoEjecucion.ERROR;
    }

    /**
     * Método que registra un error de arranque, previo a que el proceso se ejecute
     * y guarda el mensaje de error
     * @param mensaje mensaje de error que recibe
     */
    public void registrarErrorArranque(String mensaje) {
        if (this.estado != EstadoEjecucion.PENDIENTE)
            throw new IllegalStateException("El estado del proceso debe ser PENDIENTE");

        if (mensaje == null || mensaje.trim().isEmpty())
            throw new IllegalArgumentException("El mensaje no puede ser nulo ni estar vacío");

        /*
        Guardamos el motivo del mensaje de arranque
         */
        this.mensajeError = mensaje;

        /*
        Cambiamos el estado a ERROR
         */
        this.estado = EstadoEjecucion.ERROR;
    }


}