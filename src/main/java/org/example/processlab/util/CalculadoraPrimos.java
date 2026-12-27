package org.example.processlab.util;

public final class CalculadoraPrimos {

    private CalculadoraPrimos() {
    }

    public static boolean esPrimo(long numero) {
        if (numero < 2)
            return false;

        for (long divisor = 2; divisor <= numero / divisor; divisor++)
            if (numero % divisor == 0)
                return false;

        return true;
    }

    public static long contarPrimos(long inicio, long fin) {
        long contador = 0;
        for (long i = inicio; i <= fin; i++) {
            if (esPrimo(i))
                contador++;
        }
        return contador;
    }
}
