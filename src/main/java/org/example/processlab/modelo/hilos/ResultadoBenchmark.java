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

    public synchronized void registrarInicio() {
        if (estado != EstadoEjecucion.PENDIENTE)
            throw new IllegalStateException("El estado debe ser PENDIENTE");

        inicioNanos = System.nanoTime();
        estado = EstadoEjecucion.EJECUTANDO;
    }
}
