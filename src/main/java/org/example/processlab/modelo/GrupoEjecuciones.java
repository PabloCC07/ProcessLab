package org.example.processlab.modelo;

import java.util.ArrayList;
import java.util.List;

public class GrupoEjecuciones {
    final long id;
    final ModoEjecucion modo;
    final boolean pipeline;
    final String parametros;
    final List<Ejecucion> ejecuciones = new ArrayList<>();
    final List<ProcessBuilder> comandos = new ArrayList<>();
    int siguiente;
    Long inicioNanos;
    Long finNanos;

    GrupoEjecuciones(long id, ModoEjecucion modo, boolean pipeline, String parametros) {
        this.id = id;
        this.modo = modo;
        this.pipeline = pipeline;
        this.parametros = parametros;
    }

    public long getId() {
        return id;
    }

    public ModoEjecucion getModo() {
        return modo;
    }

    public boolean isPipeline() {
        return pipeline;
    }

    public String getParametros() {
        return parametros;
    }

    public List<Ejecucion> getEjecuciones() {
        return new ArrayList<>(ejecuciones);
    }

    public int getCantidad() {
        return ejecuciones.size();
    }

    public String getEstado() {
        if (finNanos == null)
            return inicioNanos == null ? "PENDIENTE" : "EJECUTANDO";

        for (Ejecucion e : ejecuciones)
            if (e.getEstado() == EstadoEjecucion.ERROR)
                return "ERROR";

        for (Ejecucion e : ejecuciones)
            if (e.getEstado() == EstadoEjecucion.CANCELADO)
                return "CANCELADO";

        return "FINALIZADO";
    }

    public Double getDuracionMillis() {
        if (inicioNanos == null || finNanos == null)
            return null;

        return (finNanos - inicioNanos) / 1_000_000.0;
    }
}
