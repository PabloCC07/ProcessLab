package org.example.processlab.programas;

public class PrimeBenchmark {

    public static void main(String[] args) {

        // Comprueba si la cantidad de argumentos es distinta de uno
        if (args.length != 1) {
            // Escribe el mensaje en la salida de errores
            System.err.println("Debes indicar un único arguemto: el límite es N");
            // Termina el programa con código de salida 1, que usamos para indicar un error
            System.exit(1);
        }

        // Variable donde guardamos el límite
        int limite;

        try {
            // Convierte el primer argumento en entero y lo guarda en una varible
            limite = Integer.parseInt(args[0]);

        } catch (NumberFormatException e) {
            // Si salta la excepción muestra el mensaje que explica el problema
            System.err.println("El límite N debe ser un número entero válido");
            // Termina el programa con código de error 1
            System.exit(1);
            // Finaliza el método
            return;
        }

        // Comprueba si el límite es menor de 2, si lo es lanza un error y termina el programa
        if (limite < 2) {
            System.err.println("El límite N debe ser como mínimo 2.");
            System.exit(1);
        }

        // Contador de números primos
        int cantidadPrimos = 0;
        long inicio = System.nanoTime();

        // Recorre los números del 2 hasta el límite, incluido. Usamos Long
        for (long numero = 2; numero <= limite; numero++) {
            // Variable que indica que el número es primo
            boolean esPrimo = true;

            /*
             Prueba posibles divisores desde 2, aumentando de uno en uno mientras su cuadrado no supere el número
             que estamos comprobando.
             */
            for (long divisor = 2; divisor * divisor <= numero; divisor++) {
                if (numero % divisor == 0) {
                    esPrimo = false;
                    break;
                }
            }

            // Si es primo aumentamos el contador
            if (esPrimo)
                cantidadPrimos++;
        }

        long duracionNanos = System.nanoTime() - inicio;
        double duracionMillis = duracionNanos / 1_000_000.0;

        System.out.println("Limite:" + limite);
        System.out.println("Cantidad de números primos: " + cantidadPrimos);
        System.out.println("Tiempo de cálculo en milisegundos: " + duracionMillis);
    }
}