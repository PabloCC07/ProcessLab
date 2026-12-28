package org.example.processlab.modelo.hilos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BloqueTest {

    @Test
    void admiteUnSoloNumero() {
        Bloque bloque = new Bloque(3, 7, 7);
        assertEquals(3, bloque.getId());
        assertEquals(7, bloque.getInicio());
        assertEquals(7, bloque.getFin());
    }

    @Test
    void rechazaIdentificadorNoPositivo() {
        assertThrows(IllegalArgumentException.class, () -> new Bloque(0, 2, 5));
        assertThrows(IllegalArgumentException.class, () -> new Bloque(-1, 2, 5));
    }

    @Test
    void rechazaInicioInferiorADos() {
        assertThrows(IllegalArgumentException.class, () -> new Bloque(1, 1, 5));
    }

    @Test
    void rechazaIntervaloInvertido() {
        assertThrows(IllegalArgumentException.class, () -> new Bloque(1, 5, 4));
    }
}
