package org.example.processlab.modelo.hilos;

import org.example.processlab.modelo.EstadoEjecucion;

import java.util.ArrayList;
import java.util.List;

public final class ResultadoBenchmark {
    private final ConfiguracionBenchmark configuracion;
    private final TipoImplementacion implementacion;
    private final List<ResultadoBloque> resultadosBloques;
    private EstadoEjecucion estado;
    private long totalPrimos;
    private long inicioNanos;
    private long finNanos;
    private String mensajeError;

    /**
     * Inicializa el benchmark con la configuración y la técnica de concurrencia
     * seleccionadas. Divide el intervalo en bloques y crea un registro de
     * resultados para cada uno, inicialmente en estado PENDIENTE.
     *
     * @throws IllegalArgumentException si algún parámetro es nulo.
     */
    public ResultadoBenchmark(ConfiguracionBenchmark configuracion, TipoImplementacion implementacion) {
        if (configuracion == null || implementacion == null)
            throw new IllegalArgumentException("La configuración y el tipo de implementación no pueden ser nulos");

        this.configuracion = configuracion;
        this.implementacion = implementacion;
        this.estado = EstadoEjecucion.PENDIENTE;

        this.resultadosBloques = new ArrayList<>();
        List<Bloque> listaBloques = DivisorBloques.dividir(configuracion);

        for (Bloque bloque : listaBloques) {
            this.resultadosBloques.add(new ResultadoBloque(bloque));
        }
    }

    /**
     * Registra el instante de inicio y marca el benchmark como ejecutándose.
     * Cada bloque sigue pendiente hasta que un trabajador lo inicia.
     *
     * @throws IllegalStateException si el benchmark ya no está pendiente
     */
    public synchronized void registrarInicio() {
        if (estado != EstadoEjecucion.PENDIENTE)
            throw new IllegalStateException("El estado debe ser PENDIENTE");

        inicioNanos = System.nanoTime();
        estado = EstadoEjecucion.EJECUTANDO;
    }

    /**
     * Comprueba que todos los bloques hayan finalizado y suma sus recuentos.
     * Solo entonces guarda el total y el instante de fin tomado antes de la suma.
     * Si falta algún resultado, conserva el estado y los datos anteriores.
     *
     * @throws IllegalStateException si el benchmark no está en ejecución o algún
     *                               bloque no ha terminado correctamente
     */
    public synchronized void registrarFin() {
        if (estado != EstadoEjecucion.EJECUTANDO)
            throw new IllegalStateException("El estado debe ser EJECUTANDO");

        long fin = System.nanoTime();
        long sumaPrimos = 0;

        for (ResultadoBloque resultadoBloque : resultadosBloques) {
            if (resultadoBloque.getEstado() != EstadoBloque.FINALIZADO)
                throw new IllegalStateException("El estado del bloque debe ser FINALIZADO");

            sumaPrimos += resultadoBloque.getCantidadPrimos();
        }

        totalPrimos = sumaPrimos;
        finNanos = fin;
        estado = EstadoEjecucion.FINALIZADO;
    }

    /**
     * Si el benchmark está en ejecución, registra la solicitud de detención y
     * la comunica a cada bloque. Solo los bloques en ejecución pasan a DETENIENDO.
     * La cancelación se confirma cuando los trabajadores dejan de procesarlos.
     */
    public synchronized void registrarSolicitudDetencion() {
        if (estado == EstadoEjecucion.EJECUTANDO) {
            estado = EstadoEjecucion.DETENCION_SOLICITADA;
            for (ResultadoBloque resultadoBloque : resultadosBloques) {
                resultadoBloque.registrarSolicitudDetencion();
            }
        }
    }
}
