package org.example.processlab.modelo.hilos;

import org.example.processlab.util.CalculadoraPrimos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DivisorBloquesTest {

    @Test
    void rechazaConfiguracionNula() {
        assertThrows(IllegalArgumentException.class, () -> DivisorBloques.dividir(null));
    }

    @Test
    void admiteLimiteMinimoConMasHilosQueBloques() {
        List<Bloque> bloques = DivisorBloques.dividir(new ConfiguracionBenchmark(2, 1, 4, 5));
        assertEquals(1, bloques.size());
        assertEquals(2, bloques.get(0).getInicio());
        assertEquals(2, bloques.get(0).getFin());
    }

    @Test
    void reparteElRestoEntreLosPrimerosBloques() {
        List<Bloque> bloques = DivisorBloques.dividir(new ConfiguracionBenchmark(23, 4, 2, 5));
        long[] finales = {7, 13, 18, 23};
        assertEquals(finales.length, bloques.size());
        for (int i = 0; i < finales.length; i++) {
            assertEquals(finales[i], bloques.get(i).getFin());
        }
    }

    @Test
    void cubreElIntervaloSinHuecosNiSolapamientos() {
        for (int limite = 2; limite <= 100; limite++) {
            for (int cantidad = 1; cantidad < limite; cantidad++) {
                String caso = "N=" + limite + ", bloques=" + cantidad;
                List<Bloque> bloques = DivisorBloques.dividir(new ConfiguracionBenchmark(limite, cantidad, 4, 5));
                assertEquals(cantidad, bloques.size(), caso);
                long anterior = 1;
                long minimo = Long.MAX_VALUE;
                long maximo = 0;
                int id = 1;
                for (Bloque bloque : bloques) {
                    assertEquals(id++, bloque.getId(), caso);
                    assertEquals(anterior + 1, bloque.getInicio(), caso);
                    long tamano = bloque.getFin() - bloque.getInicio() + 1;
                    assertTrue(tamano > 0, caso);
                    minimo = Math.min(minimo, tamano);
                    maximo = Math.max(maximo, tamano);
                    anterior = bloque.getFin();
                }
                assertEquals(limite, anterior, caso);
                assertTrue(maximo - minimo <= 1, caso);
            }
        }
    }

    @Test
    void reproduceElEjemploDelEnunciado() {
        List<Bloque> bloques = DivisorBloques.dividir(new ConfiguracionBenchmark(1_000_000, 20, 4, 5));
        assertEquals(20, bloques.size());
        assertEquals(50_001, bloques.get(0).getFin());
        assertEquals(50_002, bloques.get(1).getInicio());
        assertEquals(100_001, bloques.get(1).getFin());
        assertEquals(1_000_000, bloques.get(19).getFin());
    }

    @Test
    void conservaElTotalDePrimos() {
        List<Bloque> bloques = DivisorBloques.dividir(new ConfiguracionBenchmark(10_000, 20, 4, 5));
        long total = 0;
        for (Bloque bloque : bloques) {
            total += CalculadoraPrimos.contarPrimos(bloque.getInicio(), bloque.getFin());
        }
        assertEquals(1229, total);
        assertEquals(CalculadoraPrimos.contarPrimos(2, 10_000), total);
    }
}
