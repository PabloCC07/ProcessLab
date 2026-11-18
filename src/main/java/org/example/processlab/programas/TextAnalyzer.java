package org.example.processlab.programas;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextAnalyzer {

    public static void main(String[] args) {

        if (args.length < 1 || args.length > 2) {
            System.err.println("Uso: TextAnalyzer palabraBuscada o TextAnalyzer fichero palabraBuscada");
            System.exit(1);
            return;
        }

        String palabraOriginal = args[args.length - 1];

        if (palabraOriginal.isBlank()) {
            System.err.println("La palabra buscada no puede estar vacía.");
            System.exit(1);
            return;
        }

        String palabraBuscada = palabraOriginal.toLowerCase(Locale.ROOT);

        try {
            String texto;

            if (args.length == 2)
                texto = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8);

            else
                texto = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);


            long lineas = 0;
            try (BufferedReader lector = new BufferedReader(new java.io.StringReader(texto))) {

                while (lector.readLine() != null) {
                    lineas++;
                }
            }

            long caracteres = texto.codePointCount(0, texto.length());
            long palabras = 0;
            long apariciones = 0;
            String palabraMasLarga = "";

            Pattern patron = Pattern.compile("[\\p{L}\\p{N}]+");
            Matcher coincidencias = patron.matcher(texto);

            while (coincidencias.find()) {
                String palabra = coincidencias.group();
                palabras++;

                int longitud = palabra.codePointCount(0, palabra.length());
                int longitudMayor = palabraMasLarga.codePointCount(
                        0, palabraMasLarga.length()
                );

                if (longitud > longitudMayor) {
                    palabraMasLarga = palabra;
                }

                if (palabra.toLowerCase(Locale.ROOT).equals(palabraBuscada)) {
                    apariciones++;
                }
            }

            System.out.println("Líneas: " + lineas);
            System.out.println("Palabras: " + palabras);
            System.out.println("Caracteres: " + caracteres);
            System.out.println("Palabra más larga: " + palabraMasLarga);

            System.out.println("Palabra buscada: " + palabraOriginal);
            System.out.println("Apariciones: " + apariciones);

        } catch (IOException | IllegalArgumentException e) {
            System.err.println("No se pudo analizar el texto: " + e.getMessage());
            System.exit(1);
        }
    }
}