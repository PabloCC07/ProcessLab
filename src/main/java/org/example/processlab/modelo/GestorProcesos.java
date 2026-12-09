package org.example.processlab.modelo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GestorProcesos {
    private List<Ejecucion> ejecuciones;
    private long siguienteId;
    private final PreparadorComandos preparador = new PreparadorComandos();
    private final ComunicacionProcesos comunicacion = new ComunicacionProcesos();
    private final List<GrupoEjecuciones> grupos = new ArrayList<>();

    public GestorProcesos() {
        this.ejecuciones = new ArrayList<>();
        this.siguienteId = 1;
    }

    public List<GrupoEjecuciones> getGroups() {
        return new ArrayList<>(grupos);
    }

    /**
     *
     * @return
     */
    public long getSiguienteId() {
        return siguienteId;
    }

    /**
     * Getter que devuelve una copia de la lista original para que la lista original
     * no sea alterada
     *
     * @return devuelve una copia de la lista de objetos Ejecucion
     */
    public List<Ejecucion> getEjecuciones() {
        return new ArrayList<>(this.ejecuciones);
    }

    /**
     * Recibe un objeto ConfiguracionEjecucion con los atributos asignados a través del
     * constructor que genera una copia y devuelve una Ejecucion en base a esa configuración después
     * de comprobar que la configuración no es nula
     *
     * @param configuracion
     * @return devuelve un objeto Ejecucion listo para ejecutarse
     */
    public Ejecucion prepararRegistro(ConfiguracionEjecucion configuracion) {
        PreparadorComandos.comprobarNullConfiguracion(configuracion);

        /*
        Creamos un objeto Ejecucion con la configuración asignada en la clase ConfiguracionEjecucion
         */
        Ejecucion ejecucion = new Ejecucion(this.siguienteId, configuracion);

        /*
        Añadimos la ejecucion creada al registro de ejecuciones
         */
        this.ejecuciones.add(ejecucion);

        /*
        Incrementamos el ID, para que el siguiente registro tenga el siguiente ID
         */
        this.siguienteId++;

        return ejecucion;
    }

    /**
     * Prepara el comando, crea el registro y arranca el proceso. Después envía la entrada cuando corresponde.
     * Guarda los fallos de arranque o comunicación y, si falla el envío, solicita terminar el proceso.
     *
     * @param configuracion
     * @return Devuelve el registro para su seguimiento.
     */
    public Ejecucion lanzar(ConfiguracionEjecucion configuracion) {
        ProcessBuilder pb = preparador.prepararComando(configuracion);
        Ejecucion ejecucion = prepararRegistro(configuracion);

        try {
            Process proceso = pb.start();
            ejecucion.registrarInicio(proceso);

        } catch (IOException e) {
            ejecucion.registrarErrorArranque("No se pudo iniciar el proceso: " + e);
            return ejecucion;
        }

        try {
            comunicacion.enviarEntrada(ejecucion);

        } catch (IllegalStateException e) {
            ejecucion.registrarErrorComunicacion("Falló el envío de entrada: " + e);

            ejecucion.getProceso().destroy();
        }

        return ejecucion;
    }

    /**
     * Recoge las salidas configuradas como captura y comprueba si el proceso terminó. Al finalizar, guarda los textos en UTF-8,
     * obtiene el código de salida mediante waitFor(), actualiza el registro y elimina los buffers de captura.
     *
     * @param ejecucion
     */
    public void comprobarFin(Ejecucion ejecucion) {

        if (ejecucion.getEstado() != EstadoEjecucion.EJECUTANDO && ejecucion.getEstado() != EstadoEjecucion.DETENCION_SOLICITADA)
            return;

        Process proceso = ejecucion.getProceso();
        long id = ejecucion.getId();
        boolean terminado = !proceso.isAlive();

        comunicacion.actualizarCanales(ejecucion, terminado);

        if (terminado) {
            try {
                int codigoSalida = proceso.waitFor();
                ejecucion.registrarFin(codigoSalida);

                comunicacion.liberarCapturas(id);

            } catch (InterruptedException e) {
                throw new IllegalStateException("Se interrumpió la comprobación del proceso " + id, e);
            }
        }
    }

    /**
     * Recibe una ejecución y, si está en estado EJECUTANDO, comprueba si su proceso sigue vivo.
     * Si ya terminó, actualiza el registro mediante comprobarFin(). Si continúa activo, registra la
     * petición de detención y llama a destroy() para solicitar que termine.
     *
     * @param ejecucion
     */
    public void solicitarDetencion(Ejecucion ejecucion) {

        if (ejecucion.getEstado() == EstadoEjecucion.EJECUTANDO) {
            if (!ejecucion.getProceso().isAlive())
                comprobarFin(ejecucion);

            else {
                ejecucion.registrarSolicitudDetencion();
                ejecucion.getProceso().destroy();
            }
        }
    }

    /**
     * Prepara una prueba de PrimeBenchmark con hasta 100 instancias. Crea un comando y un registro
     * por instancia, ajusta los destinos de salida si hay varios procesos y devuelve el grupo. Los
     * procesos quedan pendientes para que actualizar() los arranque según el modo elegido.
     * @param configuracion
     * @return
     */
    public GrupoEjecuciones lanzarGrupo(ConfiguracionEjecucion configuracion) {
        PreparadorComandos.comprobarNullConfiguracion(configuracion);

        if (configuracion.getTarea() != TipoTarea.PRIME_BENCHMARK)
            throw new IllegalArgumentException("Las pruebas múltiples utilizan PrimeBenchmark");

        if (configuracion.getNumeroProcesos() > 100)
            throw new IllegalArgumentException("La prueba admite como máximo 100 procesos");

        List<ConfiguracionEjecucion> configuraciones = new ArrayList<>();
        List<ProcessBuilder> comandos = new ArrayList<>();

        for (int i = 1; i <= configuracion.getNumeroProcesos(); i++) {
            ConfiguracionEjecucion copia = new ConfiguracionEjecucion(configuracion);

            if (configuracion.getNumeroProcesos() > 1) {
                copia.setFicheroStdout(preparador.destinoInstancia(copia.getFicheroStdout(), i));
                copia.setFicheroStderr(preparador.destinoInstancia(copia.getFicheroStderr(), i));
            }

            ConfiguracionEjecucion simple = new ConfiguracionEjecucion(copia);
            simple.setModo(ModoEjecucion.INDIVIDUAL);
            comandos.add(preparador.prepararComando(simple));
            configuraciones.add(copia);
        }

        GrupoEjecuciones grupo = new GrupoEjecuciones(grupos.size() + 1, configuracion.getModo(), false,
                configuracion.getArgumentos().toString());

        for (ConfiguracionEjecucion c : configuraciones)
            grupo.ejecuciones.add(prepararRegistro(c));

        grupo.comandos.addAll(comandos);
        grupos.add(grupo);
        return grupo;
    }

    /**
     * Prepara PrimeBenchmark como productor y TextAnalyzer como consumidor. Pasa la palabra al analizador como
     * argumento, configura los canales para conectar la salida del primero con la entrada del segundo y comprueba
     * los destinos de los ficheros.
     * @param base
     * @param palabraBuscada
     * @return Devuelve el grupo con los dos registros pendientes de arrancar.
     */
    public GrupoEjecuciones lanzarPipeline(ConfiguracionEjecucion base, String palabraBuscada) {

        if (palabraBuscada == null || palabraBuscada.isBlank())
            throw new IllegalArgumentException("Introduce la palabra buscada");

        ConfiguracionEjecucion primero = new ConfiguracionEjecucion(base);
        primero.setTarea(TipoTarea.PRIME_BENCHMARK);
        primero.setModo(ModoEjecucion.INDIVIDUAL);
        primero.setDestinoStdout(DestinoSalida.DESCARTAR);
        primero.setFicheroStderr(preparador.destinoInstancia(base.getFicheroStderr(), 1));

        ConfiguracionEjecucion segundo = new ConfiguracionEjecucion(base);
        segundo.setTarea(TipoTarea.TEXT_ANALYZER);
        segundo.setModo(ModoEjecucion.INDIVIDUAL);
        segundo.setArgumentos(List.of(palabraBuscada));
        segundo.setOrigenEntrada(OrigenEntrada.TEXTO);
        segundo.setTextoEntrada("");
        segundo.setFicheroStderr(preparador.destinoInstancia(base.getFicheroStderr(), 2));

        ProcessBuilder productor = preparador.prepararComando(primero);
        ProcessBuilder consumidor = preparador.prepararComando(segundo);
        productor.redirectOutput(ProcessBuilder.Redirect.PIPE);
        consumidor.redirectInput(ProcessBuilder.Redirect.PIPE);

        preparador.validarSalidasPipeline(base, primero, segundo);

        GrupoEjecuciones grupo = new GrupoEjecuciones(grupos.size() + 1,
                ModoEjecucion.INDIVIDUAL, true, base.getArgumentos().toString());

        grupo.ejecuciones.add(prepararRegistro(primero));
        grupo.ejecuciones.add(prepararRegistro(segundo));
        grupo.comandos.add(productor);
        grupo.comandos.add(consumidor);
        grupos.add(grupo);
        return grupo;
    }

    /**
     * Comprueba si una ejecución está en EJECUTANDO o DETENCION_SOLICITADA. Ambos estados
     * requieren seguimiento hasta que se confirme que el proceso ha terminado
     * @param e
     * @return
     */
    private boolean activa(Ejecucion e) {
        return e.getEstado() == EstadoEjecucion.EJECUTANDO
                || e.getEstado() == EstadoEjecucion.DETENCION_SOLICITADA;
    }

    /**
     * Arranca un proceso a partir de su ProcessBuilder, guarda el inicio en el registro que ya
     * estaba preparado y deja lista la entrada que corresponde.
     * @param e
     * @param comando
     */
    private void iniciarRegistro(Ejecucion e, ProcessBuilder comando) {

        try {
            e.registrarInicio(comando.start());
            comunicacion.enviarEntrada(e);

        } catch (IOException fallo) {
            e.registrarErrorArranque("No se pudo iniciar el proceso: " + fallo);
        }
    }

    /**
     * Revisa los procesos activos y arranca los pendientes. En secuencial espera a que termina
     * la instancia anterior, en paralelo puede iniciar hasta 4 nuevas instancias por actualización.
     * Para un pipeline usa startPipeline(). Cuando todos los procesos de fin han terminado registra
     * el instante para calcular su tiempo total.
     */
    public void actualizar() {
        // Solo revisa procesos activos, las filas pendientes se arrancan después.
        for (Ejecucion e : getEjecuciones())
            if (activa(e))
                comprobarFin(e);

        for (GrupoEjecuciones grupo : grupos) {
            if (grupo.finNanos != null)
                continue;

            if (grupo.inicioNanos == null)
                grupo.inicioNanos = System.nanoTime();

            if (grupo.pipeline && grupo.siguiente == 0) {
                try {
                    List<Process> procesos = ProcessBuilder.startPipeline(grupo.comandos);

                    for (int i = 0; i < procesos.size(); i++)
                        grupo.ejecuciones.get(i).registrarInicio(procesos.get(i));

                } catch (IOException fallo) {
                    for (Ejecucion e : grupo.ejecuciones)
                        e.registrarErrorArranque("No se pudo iniciar el pipeline: " + fallo);
                }

                grupo.siguiente = grupo.ejecuciones.size();

            } else if (!grupo.pipeline) {
                boolean ejecutando = false;

                for (Ejecucion e : grupo.ejecuciones)
                    if (activa(e))
                        ejecutando = true;

                int pendientes = grupo.ejecuciones.size() - grupo.siguiente;
                int cupo = grupo.modo == ModoEjecucion.PARALELO ? pendientes : 1;

                if (grupo.modo != ModoEjecucion.PARALELO && ejecutando)
                    cupo = 0;

                while (cupo > 0 && grupo.siguiente < grupo.ejecuciones.size()) {
                    int indice = grupo.siguiente++;
                    iniciarRegistro(grupo.ejecuciones.get(indice), grupo.comandos.get(indice));
                    cupo--;
                }
            }

            boolean completa = true;
            for (Ejecucion e : grupo.ejecuciones)
                if (activa(e) || e.getEstado() == EstadoEjecucion.PENDIENTE)
                    completa = false;

            if (completa)
                grupo.finNanos = System.nanoTime();
        }
    }

    /**
     * Comprueba si la ejecución recibida es el primer proceso de algún pipeline. El controlador usa ese
     * dato para indicar que su salida estándar va conectada con TextAnalyzer.
     * @param ejecucion
     * @return
     */
    public boolean esProductorPipeline(Ejecucion ejecucion) {
        for (GrupoEjecuciones grupo : grupos)
            if (grupo.pipeline && grupo.ejecuciones.get(0) == ejecucion)
                return true;

        return false;
    }

    /**
     * Indica si queda alguna ejecución por arrancar, en curso o con una detención solicitada.
     * También devuelve true si algún grupo aún no tiene registrado su fin. Se usa para saber
     * si ya se puede limpiar el historial.
     * @return
     */
    public boolean hayEjecucionesPendientes() {
        for (Ejecucion ejecucion : ejecuciones) {
            if (ejecucion.getEstado() == EstadoEjecucion.PENDIENTE
                    || activa(ejecucion)) {
                return true;
            }
        }
        for (GrupoEjecuciones grupo : grupos) {
            if (grupo.finNanos == null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Vacía los registros de ejecución, los grupos y los datos temporales de entrada y captura.
     * Si aún queda trabajo pendiente, lanza una excepción antes de borrar nada.
     * El contador de identificadores conserva su valor.
     */
    public void limpiarHistorial() {
        if (hayEjecucionesPendientes()) {
            throw new IllegalStateException(
                    "Espera a que terminen las ejecuciones antes de limpiar el historial."
            );
        }
        ejecuciones.clear();
        grupos.clear();
        comunicacion.limpiar();
    }
}