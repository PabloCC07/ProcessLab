package org.example.processlab.modelo.hilos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfiguracionBenchmarkTest {

    @Test
    void admiteMasHilosQueBloquesYPrioridadesExtremas() {
        for (int prioridad : new int[]{Thread.MIN_PRIORITY, Thread.MAX_PRIORITY}) {
            ConfiguracionBenchmark config = new ConfiguracionBenchmark(2, 1, 4, prioridad);
            assertEquals(2, config.getLimite());
            assertEquals(1, config.getNumeroBloques());
            assertEquals(4, config.getNumeroHilos());
            assertEquals(prioridad, config.getPrioridad());
        }
    }

    @Test
    void rechazaLimiteInferiorADos() {
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracionBenchmark(1, 1, 1, 5));
    }

    @Test
    void rechazaCantidadDeBloquesInvalida() {
        for (int cantidad : new int[]{-1, 0, 5}) {
            assertThrows(IllegalArgumentException.class, () -> new ConfiguracionBenchmark(5, cantidad, 1, 5));
        }
    }

    @Test
    void rechazaHilosNoPositivos() {
        for (int hilos : new int[]{-1, 0}) {
            assertThrows(IllegalArgumentException.class, () -> new ConfiguracionBenchmark(5, 1, hilos, 5));
        }
    }

    @Test
    void rechazaPrioridadFueraDeRango() {
        for (int prioridad : new int[]{0, 11}) {
            assertThrows(IllegalArgumentException.class, () -> new ConfiguracionBenchmark(5, 1, 1, prioridad));
        }
    }
}
