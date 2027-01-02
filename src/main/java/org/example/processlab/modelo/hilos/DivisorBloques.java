package org.example.processlab.modelo.hilos;

import java.util.ArrayList;
import java.util.List;

public final class DivisorBloques {

    private DivisorBloques() {
    }

    /**
     * Divide los números del 2 al límite incluido en bloques consecutivos, sin
     * repetir ni omitir números. Si la división no es exacta, asigna un número
     * adicional a cada uno de los primeros bloques hasta agotar el resto.
     *
     * @param configuracion indica el límite y la cantidad de bloques
     * @return bloques ordenados por intervalo y numerados a partir de 1
     * @throws IllegalArgumentException si la configuración es nula
     */
    public static List<Bloque> dividir(ConfiguracionBenchmark configuracion) {
        if (configuracion == null)
            throw new IllegalArgumentException("El objeto no puede ser nulo");

        long limite = configuracion.getLimite();
        int numBloques = configuracion.getNumeroBloques();
        List<Bloque> bloques = new ArrayList<>();
        long inicio = 2;
        long totalNumeros = limite - 1;
        long tamanoBase = totalNumeros / numBloques;
        long resto = totalNumeros % numBloques;

        for (int i = 1; i <= numBloques; i++) {
            // Obtenemos el tamaño inicial del bloque
            long tamanoBloque = tamanoBase;
            // Repartimos los números sobrantes entre los primeros bloques
            if (i <= resto)
                tamanoBloque++;

            // Calculamos el último número del bloque
            long fin = inicio + tamanoBloque - 1;
            // Creamos el bloque y lo añadimos a la lista
            bloques.add(new Bloque(i, inicio, fin));
            // Establecemos el inicio del siguiente bloque
            inicio = fin + 1;
        }
        return bloques;
    }
}
