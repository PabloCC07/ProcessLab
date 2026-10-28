package org.example.processlab.modelo;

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
}