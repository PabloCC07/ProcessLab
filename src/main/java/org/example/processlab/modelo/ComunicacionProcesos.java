package org.example.processlab.modelo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Conserva la entrada pendiente y las salidas capturadas entre revisiones del monitor. */
final class ComunicacionProcesos {
    private final Map<Long, ByteArrayInputStream> entradasPendientes = new HashMap<>();
    private final Map<Long, ByteArrayOutputStream> capturasStdout = new HashMap<>();
    private final Map<Long, ByteArrayOutputStream> capturasStderr = new HashMap<>();

    /**
     * Prepara los bytes UTF-8 del texto para enviarlos por bloques desde actualizar().
     * El monitor enviará los bloques y cerrará el canal al terminar.
     *
     * @param ejecucion
     */
    void enviarEntrada(Ejecucion ejecucion) {
        ConfiguracionEjecucion configuracion = ejecucion.getConfiguracion();

        if (configuracion.getTarea() == TipoTarea.TEXT_ANALYZER
                && configuracion.getOrigenEntrada() == OrigenEntrada.TEXTO
                && configuracion.getArgumentos().size() == 1) {

            entradasPendientes.put(ejecucion.getId(),
                    new ByteArrayInputStream(configuracion.getTextoEntrada().getBytes(StandardCharsets.UTF_8)));
        }
    }

    /**
     * Busca el texto pendiente de una ejecución y envía hasta 4096 bytes a su entrada estándar en cada llamada.
     * Cuando envía el último bloque, cierra el canal para indicar el fin de la entrada. Si falla el envío,
     * registra el error de comunicación.
     * @param ejecucion
     */
    private void avanzarEntrada(Ejecucion ejecucion) {
        /*
        Busca mediante el ID de la ejecución el flujo de memoria que contiene el texto preparado en UTF-8.
        Ese flujo recuerda cuantos bytes se han leído ya
         */
        ByteArrayInputStream texto = entradasPendientes.get(ejecucion.getId());

        if (texto == null)
            return;

        try {
            /*
            Obtiene el flujo donde ProcessLab escribe. Lo escrito por ProcessLab llega a la entrada estándar
            del proceso hijo.
             */
            OutputStream canal = ejecucion.getProceso().getOutputStream();

            // Lee el flujo de memoria hasta 4096 bytes, si quedan menos lee solo los que faltan
            byte[] bloque = texto.readNBytes(4096);

            // Comprueba que hay algo que enviar y escribe esos bytes en el canal del proceso
            if (bloque.length > 0)
                canal.write(bloque);

            // Comprueba si ya se han leído todos los bytes
            if (texto.available() == 0) {
                // Cierra el canal de escritura
                canal.close();
                // Elimina el envío del mapa porque ya se ha ejecutado
                entradasPendientes.remove(ejecucion.getId());
            }

        } catch (IOException e) {
            entradasPendientes.remove(ejecucion.getId());
            ejecucion.registrarErrorComunicacion("Falló el envío de entrada: " + e);
            ejecucion.getProceso().destroy();
        }
    }

    /**
     * Recoge los bytes disponibles de stdout o stderr y los acumula en memoria.
     * Cuando el proceso termina, lee lo restante y cierra el canal.
     * Si ocurre un error, guarda el motivo en la ejecución.
     *
     * @param ejecucion
     * @param canal
     * @param captura
     * @param terminado
     * @param nombreCanal
     */
    private void recogerSalida(Ejecucion ejecucion, InputStream canal, ByteArrayOutputStream captura, boolean terminado, String nombreCanal) {

        try {

            if (terminado) {
                try (InputStream salida = canal) {
                    salida.transferTo(captura);
                }

            } else {
                int disponibles = Math.min(canal.available(), 8192);

                if (disponibles > 0) {
                    byte[] bloque = new byte[disponibles];
                    int leidos = canal.read(bloque);

                    if (leidos > 0)
                        captura.write(bloque, 0, leidos);
                }
            }

        } catch (IOException e) {
            ejecucion.registrarErrorComunicacion("No se pudo recoger " + nombreCanal + ": " + e);
        }
    }

    void actualizarCanales(Ejecucion ejecucion, boolean terminado) {
        Process proceso = ejecucion.getProceso();
        ConfiguracionEjecucion configuracion = ejecucion.getConfiguracion();
        long id = ejecucion.getId();

        if (terminado)
            entradasPendientes.remove(id);

        else if (ejecucion.getEstado() == EstadoEjecucion.EJECUTANDO)
            avanzarEntrada(ejecucion);

        if (configuracion.getDestinoStdout() == DestinoSalida.CAPTURAR) {
            ByteArrayOutputStream captura = capturasStdout.computeIfAbsent(id, clave -> new ByteArrayOutputStream());

            recogerSalida(ejecucion, proceso.getInputStream(), captura, terminado, "stdout");

            if (terminado)
                ejecucion.setStdout(captura.toString(StandardCharsets.UTF_8));
        }

        if (configuracion.getDestinoStderr() == DestinoSalida.CAPTURAR) {
            ByteArrayOutputStream captura = capturasStderr.computeIfAbsent(id, clave -> new ByteArrayOutputStream());

            recogerSalida(ejecucion, proceso.getErrorStream(), captura, terminado, "stderr");

            if (terminado)
                ejecucion.setStderr(captura.toString(StandardCharsets.UTF_8));
        }
    }

    void liberarCapturas(long id) {
        capturasStdout.remove(id);
        capturasStderr.remove(id);
    }

    void limpiar() {
        entradasPendientes.clear();
        capturasStdout.clear();
        capturasStderr.clear();
    }
}