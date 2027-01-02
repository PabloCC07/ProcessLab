package org.example.processlab.modelo.hilos;

import org.junit.jupiter.api.Test;

import static org.example.processlab.modelo.hilos.EstadoBloque.*;
import static org.junit.jupiter.api.Assertions.*;

class ResultadoBloqueTest {

    private final Bloque bloque = new Bloque(1, 7, 7);
    private final ResultadoBloque resultado = new ResultadoBloque(bloque);
    private final Thread trabajador = new Thread("Trabajador 1");

    @Test
    void empiezaPendienteSinDatosDeEjecucion() {
        assertSame(bloque, resultado.getBloque());
        assertEquals(PENDIENTE, resultado.getEstado());
        assertNull(resultado.getNombreHilo());
        assertEquals(0, resultado.getPrioridad());
        assertEquals(0, resultado.getCantidadPrimos());
        assertNull(resultado.getMensajeError());
        assertEquals(0.0, resultado.getDuracionMillis());
    }

    @Test
    void rechazaBloqueOHiloNulo() {
        assertThrows(IllegalArgumentException.class, () -> new ResultadoBloque(null));
        assertThrows(IllegalArgumentException.class, () -> resultado.registrarInicio(null));
        assertEquals(PENDIENTE, resultado.getEstado());
    }

    @Test
    void registraElTrabajadorYRechazaUnSegundoInicio() {
        trabajador.setPriority(Thread.MIN_PRIORITY);
        resultado.registrarInicio(trabajador);
        assertThrows(IllegalStateException.class, () -> resultado.registrarInicio(new Thread("Otro")));
        assertEquals(EJECUTANDO, resultado.getEstado());
        assertEquals(trabajador.getName(), resultado.getNombreHilo());
        assertEquals(trabajador.getPriority(), resultado.getPrioridad());
    }

    @Test
    void validaLosExtremosDelRecuentoEnUnBloqueUnitario() {
        assertThrows(IllegalStateException.class, () -> resultado.registrarFin(1));
        resultado.registrarInicio(trabajador);
        assertThrows(IllegalArgumentException.class, () -> resultado.registrarFin(-1));
        assertThrows(IllegalArgumentException.class, () -> resultado.registrarFin(2));
        resultado.registrarFin(1);
        assertEquals(1, resultado.getCantidadPrimos());
        assertEquals(FINALIZADO, resultado.getEstado());
    }

    @Test
    void admiteUnBloqueSinPrimos() {
        ResultadoBloque compuesto = new ResultadoBloque(new Bloque(2, 8, 8));
        compuesto.registrarInicio(trabajador);
        compuesto.registrarFin(0);
        assertEquals(FINALIZADO, compuesto.getEstado());
        assertEquals(0, compuesto.getCantidadPrimos());
    }

    @Test
    void conservaElResultadoAnteAvisosTardios() {
        resultado.registrarInicio(trabajador);
        resultado.registrarFin(1);
        double duracion = resultado.getDuracionMillis();
        resultado.registrarSolicitudDetencion();
        resultado.registrarCancelacion();
        resultado.registrarError("Aviso tardio");
        assertThrows(IllegalStateException.class, () -> resultado.registrarFin(0));
        assertEquals(FINALIZADO, resultado.getEstado());
        assertEquals(1, resultado.getCantidadPrimos());
        assertNull(resultado.getMensajeError());
        assertEquals(duracion, resultado.getDuracionMillis());
    }

    @Test
    void cancelaAntesDelInicioSinMedirTiempo() {
        resultado.registrarSolicitudDetencion();
        assertEquals(PENDIENTE, resultado.getEstado());
        resultado.registrarCancelacion();
        assertEquals(CANCELADO, resultado.getEstado());
        assertEquals(0.0, resultado.getDuracionMillis());
        assertThrows(IllegalStateException.class, () -> resultado.registrarInicio(trabajador));
    }

    @Test
    void cancelaDirectamenteDuranteElCalculo() {
        resultado.registrarInicio(trabajador);
        resultado.registrarCancelacion();
        resultado.registrarError("Aviso tardio");
        assertEquals(CANCELADO, resultado.getEstado());
        assertNull(resultado.getMensajeError());
    }

    @Test
    void mideElTiempoHastaConfirmarLaCancelacion() throws InterruptedException {
        resultado.registrarInicio(trabajador);
        Thread.sleep(5);
        double inicial = resultado.getDuracionMillis();
        assertTrue(inicial > 0);
        resultado.registrarSolicitudDetencion();
        assertEquals(DETENIENDO, resultado.getEstado());
        assertThrows(IllegalStateException.class, () -> resultado.registrarFin(1));
        Thread.sleep(5);
        double durante = resultado.getDuracionMillis();
        assertTrue(durante > inicial);
        resultado.registrarCancelacion();
        double total = resultado.getDuracionMillis();
        assertTrue(total >= durante);
        Thread.sleep(5);
        resultado.registrarCancelacion();
        assertEquals(CANCELADO, resultado.getEstado());
        assertEquals(total, resultado.getDuracionMillis());
    }

    @Test
    void rechazaMensajesInvalidosSinCambiarElEstado() {
        for (String mensaje : new String[]{null, "", "  "}) {
            assertThrows(IllegalArgumentException.class, () -> resultado.registrarError(mensaje));
        }
        assertEquals(PENDIENTE, resultado.getEstado());
        assertNull(resultado.getMensajeError());
    }

    @Test
    void conservaElPrimerErrorAntesDelInicio() {
        resultado.registrarError("Fallo inicial");
        resultado.registrarError("Otro fallo");
        resultado.registrarCancelacion();
        assertEquals(ERROR, resultado.getEstado());
        assertEquals("Fallo inicial", resultado.getMensajeError());
        assertEquals(0.0, resultado.getDuracionMillis());
    }

    @Test
    void registraFallosEnEjecucionYDuranteLaDetencion() {
        for (EstadoBloque estado : new EstadoBloque[]{EJECUTANDO, DETENIENDO}) {
            ResultadoBloque registro = new ResultadoBloque(bloque);
            registro.registrarInicio(trabajador);
            if (estado == DETENIENDO) {
                registro.registrarSolicitudDetencion();
            }
            double antes = registro.getDuracionMillis();
            registro.registrarError("Fallo del trabajador");
            assertEquals(ERROR, registro.getEstado());
            assertEquals("Fallo del trabajador", registro.getMensajeError());
            assertTrue(registro.getDuracionMillis() >= antes);
        }
    }
}
