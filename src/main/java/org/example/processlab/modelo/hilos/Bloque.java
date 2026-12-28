package org.example.processlab.modelo.hilos;

public final class Bloque {
    private final int id;
    private final long inicio;
    private final long fin;

    public Bloque(int id, long inicio, long fin) {
        if (id > 0)
            this.id = id;
        else throw new IllegalArgumentException("El ID debe ser mayor que 0");

        if (inicio >= 2)
            this.inicio = inicio;
        else throw new IllegalArgumentException("Inicio debe ser mayor o igual que 2");

        if (fin >= inicio)
            this.fin = fin;
        else throw new IllegalArgumentException("El fin debe ser mayor o igual que el inicio");
    }

    public int getId() {
        return id;
    }

    public long getInicio() {
        return inicio;
    }

    public long getFin() {
        return fin;
    }
}