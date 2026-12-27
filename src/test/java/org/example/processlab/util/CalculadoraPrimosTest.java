package org.example.processlab.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculadoraPrimosTest {

    @Test
    void comprobarNumerosPrimos() {
        assertTrue(CalculadoraPrimos.esPrimo(2));
        assertTrue(CalculadoraPrimos.esPrimo(3));
        assertTrue(CalculadoraPrimos.esPrimo(7));
        assertTrue(CalculadoraPrimos.esPrimo(13));
        assertTrue(CalculadoraPrimos.esPrimo(97));
    }

    @Test
    void comprobarNumerosCompuestos() {
        assertFalse(CalculadoraPrimos.esPrimo(4));
        assertFalse(CalculadoraPrimos.esPrimo(9));
        assertFalse(CalculadoraPrimos.esPrimo(15));
        assertFalse(CalculadoraPrimos.esPrimo(25));
        assertFalse(CalculadoraPrimos.esPrimo(49));
    }

    @Test
    void comprobarNumerosMenoresQueDos() {
        assertFalse(CalculadoraPrimos.esPrimo(-10));
        assertFalse(CalculadoraPrimos.esPrimo(-1));
        assertFalse(CalculadoraPrimos.esPrimo(0));
        assertFalse(CalculadoraPrimos.esPrimo(1));
    }

    @Test
    void comprobarCantidadPrimos() {
        assertEquals(4, CalculadoraPrimos.contarPrimos(2, 10));
        assertEquals(25, CalculadoraPrimos.contarPrimos(2, 100));
        assertEquals(168, CalculadoraPrimos.contarPrimos(2, 1000));
        assertEquals(1229, CalculadoraPrimos.contarPrimos(2, 10000));
        assertEquals(9592, CalculadoraPrimos.contarPrimos(2, 100000));
    }

    @Test
    void comprobarIntervaloUnico() {
        assertEquals(1, CalculadoraPrimos.contarPrimos(7, 7));
        assertEquals(0, CalculadoraPrimos.contarPrimos(8, 8));
    }

    @Test
    void comprobarIntervalosIntermedios() {
        assertEquals(4, CalculadoraPrimos.contarPrimos(11, 19));
        assertEquals(2, CalculadoraPrimos.contarPrimos(20, 30));
        assertEquals(0, CalculadoraPrimos.contarPrimos(24, 28));
    }

    @Test
    void comprobarSumaDeBloques() {
        long bloque1 = CalculadoraPrimos.contarPrimos(2, 25);
        long bloque2 = CalculadoraPrimos.contarPrimos(26, 50);
        long bloque3 = CalculadoraPrimos.contarPrimos(51, 75);
        long bloque4 = CalculadoraPrimos.contarPrimos(76, 100);

        long total = bloque1 + bloque2 + bloque3 + bloque4;

        assertEquals(25, total);
        assertEquals(CalculadoraPrimos.contarPrimos(2, 100), total);
    }
}
