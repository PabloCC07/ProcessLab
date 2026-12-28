package org.example.processlab.modelo.hilos;

/**
 * Identifica la técnica de concurrencia elegida para ejecutar el benchmark
 * y comparar sus resultados con los de las demás técnicas.
 */
public enum TipoImplementacion {
    THREAD_RUNNABLE,
    CYCLIC_BARRIER,
    SEMAPHORE,
    CALLABLE_FUTURE,
    BLOCKING_QUEUE,
    WAIT_NOTIFY,
    COUNT_DOWN_LATCH
}
