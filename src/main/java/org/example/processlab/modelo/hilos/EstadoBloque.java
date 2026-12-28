package org.example.processlab.modelo.hilos;

/**
 * Indica el estado de procesamiento de un bloque para que el monitor distinga el
 * trabajo pendiente, en curso, completado, cancelado o con errores.
 */
public enum EstadoBloque {
    PENDIENTE,
    EJECUTANDO,
    DETENIENDO,
    FINALIZADO,
    CANCELADO,
    ERROR
}
