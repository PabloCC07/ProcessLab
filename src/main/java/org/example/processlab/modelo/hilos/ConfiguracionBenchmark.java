package org.example.processlab.modelo.hilos;

public final class ConfiguracionBenchmark {
    private final long limite;
    private final int numeroBloques;
    private final int numeroHilos;
    private final int prioridad;

    /**
     * Inicializa la configuración del benchmark y comprueba que
     * el límite, el número de bloques, el número de hilos y la
     * prioridad estén dentro de los valores permitidos.
     *
     * @throws IllegalArgumentException si algún parámetro no es válido.
     */
    public ConfiguracionBenchmark(long limite, int numeroBloques, int numeroHilos, int prioridad) {
        if (limite >= 2)
            this.limite = limite;
        else throw new IllegalArgumentException("El límite debe ser mayor o igual que 2");

        if (numeroBloques > limite - 1 || numeroBloques <= 0)
            throw new IllegalArgumentException("No se puede superar la cantidad de números del intervalo ni ser menor que 1");
        else this.numeroBloques = numeroBloques;

        if (numeroHilos > 0)
            this.numeroHilos = numeroHilos;
        else throw new IllegalArgumentException("El número de hilos debe ser mayor que 0");

        if (prioridad >= Thread.MIN_PRIORITY && prioridad <= Thread.MAX_PRIORITY)
            this.prioridad = prioridad;
        else throw new IllegalArgumentException("La prioridad debe estar entre 1 y 10, ambos incluidos");
    }

    public long getLimite() {
        return limite;
    }

    public int getNumeroBloques() {
        return numeroBloques;
    }

    public int getNumeroHilos() {
        return numeroHilos;
    }

    public int getPrioridad() {
        return prioridad;
    }
}
