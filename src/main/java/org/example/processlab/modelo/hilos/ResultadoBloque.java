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

    /**
     * Crea el registro de un bloque pendiente de procesamiento. Rechaza un bloque nulo.
     */
    public ResultadoBloque(Bloque bloque) {
        if (bloque != null)
            this.bloque = bloque;
        else throw new IllegalArgumentException("El bloque no puede ser nulo");

        this.estado = EstadoBloque.PENDIENTE;
    }

    public Bloque getBloque() {
        return bloque;
    }

    public synchronized EstadoBloque getEstado() {
        return estado;
    }

    public synchronized String getNombreHilo() {
        return nombreHilo;
    }

    public synchronized int getPrioridad() {
        return prioridad;
    }

    public synchronized long getCantidadPrimos() {
        return cantidadPrimos;
    }

    public synchronized String getMensajeError() {
        return mensajeError;
    }

    /**
     * Guarda el nombre y la prioridad del trabajador y registra el instante de inicio.
     * Solo un bloque pendiente puede pasar a ejecución.
     */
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

    /**
     * Guarda el total de primos y el instante de fin de un bloque en ejecución.
     * Comprueba que el recuento esté entre cero y el tamaño del intervalo, ambos incluidos.
     */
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

    /**
     * Marca el bloque en ejecución como DETENIENDO mientras el trabajador responde
     * a la solicitud de interrupción. Los demás estados se mantienen.
     */
    public synchronized void registrarSolicitudDetencion() {
        if (estado == EstadoBloque.EJECUTANDO)
            estado = EstadoBloque.DETENIENDO;
    }

    /**
     * Confirma la cancelación y registra el instante de fin solo si el cálculo había comenzado.
     * Conserva el estado y los tiempos de los bloques ya finalizados, cancelados o con error.
     */
    public synchronized void registrarCancelacion() {
        if (estado == EstadoBloque.EJECUTANDO || estado == EstadoBloque.DETENIENDO) {
            finNanos = System.nanoTime();
            estado = EstadoBloque.CANCELADO;
        } else if (estado == EstadoBloque.PENDIENTE) {
            estado = EstadoBloque.CANCELADO;
        }
    }

    /**
     * Registra el fallo de un bloque pendiente, en ejecución o en proceso de detención.
     * Guarda el instante de fin solo si el cálculo había comenzado y conserva los
     * resultados de los bloques ya finalizados, cancelados o con un error previo.
     *
     * @param mensajeError descripción del fallo
     * @throws IllegalArgumentException si el mensaje es nulo, vacío o solo contiene espacios en blanco
     */
    public synchronized void registrarError(String mensajeError) {
        if (mensajeError == null || mensajeError.isBlank())
            throw new IllegalArgumentException("El mensaje de error no es válido");

        if (estado == EstadoBloque.EJECUTANDO ||
                estado == EstadoBloque.DETENIENDO) {
            this.mensajeError = mensajeError;
            finNanos = System.nanoTime();
            estado = EstadoBloque.ERROR;
        } else if (estado == EstadoBloque.PENDIENTE) {
            this.mensajeError = mensajeError;
            estado = EstadoBloque.ERROR;
        }
    }

    /**
     * Devuelve la duración del procesamiento en milisegundos o cero si el bloque
     * nunca se inició. Mientras se ejecuta o se detiene, usa el instante actual.
     * Una vez terminado el procesamiento, usa el instante de fin registrado.
     */
    public synchronized double getDuracionMillis() {
        long fin;
        double duracion;

        if (nombreHilo == null)
            return 0.0;

        if (estado == EstadoBloque.EJECUTANDO || estado == EstadoBloque.DETENIENDO) {
            fin = System.nanoTime();
        }
        else fin = finNanos;

        duracion = (fin - inicioNanos) / 1_000_000.0;
        return duracion;
    }
}
