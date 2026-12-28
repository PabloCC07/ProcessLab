package org.example.processlab.modelo.hilos;

public final class ResultadoBloque {
    private final Bloque bloque;
    private EstadoBloque estado;
    private String nombreHilo;
    private int prioridad;
    private long cantidadPrimos;
    private long inicioNanos;
    private long finNanos;
    private String mensajeError;

    public ResultadoBloque(Bloque bloque) {
        if (bloque != null)
            this.bloque = bloque;
        else throw new IllegalArgumentException("El bloque no puede ser nulo");

        this.estado = EstadoBloque.PENDIENTE;
    }

    public synchronized void registrarInicio(Thread hilo) {
        if (hilo == null)
            throw new IllegalArgumentException("El hilo no puede ser nulo");
        if (estado != EstadoBloque.PENDIENTE)
            throw new IllegalStateException("El estado debe ser igual a PENDIENTE");

        nombreHilo = hilo.getName();
        prioridad = hilo.getPriority();
        inicioNanos = System.nanoTime();
        estado = EstadoBloque.EJECUTANDO;
    }

    public synchronized void registrarFin(long cantidadPrimos) {
        if (estado != EstadoBloque.EJECUTANDO)
            throw new IllegalStateException("El estado debe ser EJECUTANDO");
        if (cantidadPrimos < 0 || cantidadPrimos > bloque.getFin() - bloque.getInicio() + 1)
            throw new IllegalArgumentException("La cantidad de primos no puede ser negativa " +
                    "ni superar la cantidad de números que contiene el bloque");

        this.cantidadPrimos = cantidadPrimos;
        finNanos = System.nanoTime();
        estado = EstadoBloque.FINALIZADO;
    }
}
