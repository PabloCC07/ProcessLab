package org.example.processlab.programas;

import org.example.processlab.util.CalculadoraPrimos;

public class PrimeBenchmark {

    public static void main(String[] args) {

        // Comprueba si la cantidad de argumentos es distinta de uno
        if (args.length != 1) {
            // Escribe el mensaje en la salida de errores
            System.err.println("Debes indicar un único argumento: el límite es N");
            // Termina el programa con código de salida 1, que usamos para indicar un error
            System.exit(1);
        }

        // Variable donde guardamos el límite
        int limite;

        try {
            // Convierte el primer argumento en entero y lo guarda en una variable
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

        long inicio = System.nanoTime();
        long cantidadPrimos = CalculadoraPrimos.contarPrimos(2, limite);

        long duracionNanos = System.nanoTime() - inicio;
        double duracionMillis = duracionNanos / 1_000_000.0;

        System.out.println("Limite:" + limite);
        System.out.println("Cantidad de números primos: " + cantidadPrimos);
        System.out.println("Tiempo de cálculo en milisegundos: " + duracionMillis);
    }
}