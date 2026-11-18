package org.example.processlab.modelo;

import java.io.*;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestorProcesos {
    private List<Ejecucion> ejecuciones;
    private long siguienteId;
    private final Map<Long, ByteArrayOutputStream> capturasStdout = new HashMap<>();
    private final Map<Long, ByteArrayOutputStream> capturasStderr = new HashMap<>();

    public GestorProcesos() {
        this.ejecuciones = new ArrayList<>();
        this.siguienteId = 1;
    }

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
     * Método reusable que comprueba si ConfiguracionEjecucion es nulo
     *
     * @param configuracion
     */
    private void comprobarNullConfiguracion(ConfiguracionEjecucion configuracion) {
        if (configuracion == null)
            throw new IllegalArgumentException("La configuración no puede ser nula");
    }

    /**
     * Comprueba si dos rutas representan el mismo fichero, aunque estén escritas de forma diferente. Si alguna es nula, devuelve falso.
     * Si falla la comprobación, lanza una excepción con el motivo.
     * @param primero
     * @param segundo
     * @return devuelve true o false en función de si dos rutas representan el mismo fichero o no
     */
    private boolean mismoFichero(File primero, File segundo) {

        if (primero == null || segundo == null)
            return false;

        try {
            if (primero.exists() && segundo.exists())
                return Files.isSameFile(primero.toPath(), segundo.toPath());

            return primero.getCanonicalFile().equals(segundo.getCanonicalFile());

        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo comprobar si las rutas corresponden al mismo fichero", e);
        }
    }

    /**
     * Comprueba los argumentos, el directorio y los ficheros necesarios para ejecutar la tarea. Rechaza los modos pendientes de
     * implementar y utiliza mismoFichero() para impedir que una salida sobrescriba la entrada o comparta destino con la otra salida.
     * @param configuracion
     */
    private void validarConfiguracion(ConfiguracionEjecucion configuracion) {
        comprobarNullConfiguracion(configuracion);

        if (configuracion.getModo() != ModoEjecucion.INDIVIDUAL || configuracion.getNumeroProcesos() != 1)
            throw new UnsupportedOperationException("Este lanzamiento solo admite una ejecución individual");


        // Guarda la carpeta de trabajo elegida por el usuario
        File directorio = configuracion.getDirectorioTrabajo();

        // Si la carpeta es nula usa la carpeta de trabajo de la aplicación
        if (directorio == null)
            directorio = new File(System.getProperty("user.dir"));

        // Comprueba si la carpeta existe ya
        if (!directorio.isDirectory())
            throw new IllegalArgumentException("El directorio de trabajo no es válido");

        File entrada = null;

        if (configuracion.getTarea() == TipoTarea.TEXT_ANALYZER) {
            List<String> argumentos = configuracion.getArgumentos();

            if (argumentos.size() < 1 || argumentos.size() > 2)
                throw new IllegalArgumentException("TextAnalyzer necesita la palabra buscada o el fichero y la palabra buscada");


            String palabraBuscada = argumentos.get(argumentos.size() - 1);

            if (palabraBuscada.isBlank())
                throw new IllegalArgumentException("La palabra buscada no puede estar vacía");


            if (argumentos.size() == 2) {
                if (configuracion.getOrigenEntrada() == OrigenEntrada.FICHERO)
                    throw new IllegalArgumentException("Selecciona una sola modalidad de fichero: por argumento o redirigido a stdin");


                entrada = resolverFichero(new File(argumentos.get(0)), directorio);

            } else if (configuracion.getOrigenEntrada() == OrigenEntrada.FICHERO)
                entrada = resolverFichero(configuracion.getFicheroEntrada(), directorio);


            if (entrada != null && (!entrada.isFile() || !entrada.canRead()))
                throw new IllegalArgumentException("Selecciona un fichero de entrada legible");


            if (argumentos.size() == 1 && configuracion.getOrigenEntrada() == OrigenEntrada.FICHERO && entrada == null)
                throw new IllegalArgumentException("Selecciona un fichero de entrada");
        }

        /*
        Comprobamos con validarSalida() si es posible guardar la salida y el erroren un fichero.
        Si es posible lo guardamos en un objeto file
         */
        File stdout = validarSalida(configuracion.getDestinoStdout(), configuracion.getFicheroStdout(), directorio, "stdout");
        File stderr = validarSalida(configuracion.getDestinoStderr(), configuracion.getFicheroStderr(), directorio, "stderr");

        if (mismoFichero(stdout, stderr))
            throw new IllegalArgumentException("stdout y stderr deben usar ficheros distintos");

        if (mismoFichero(entrada, stdout) || mismoFichero(entrada, stderr))
            throw new IllegalArgumentException("El fichero de entrada no puede usarse como salida");
    }

    /**
     * Método que comprueba si podemos usar el fichero elegido para guardar la salida de un proces,
     * que incluye stdout y stderr
     *
     * @param destino
     * @param fichero
     * @param directorio
     * @param canal
     * @return devuelve una ruta válida si se superan todas las comprobaciones, si no es válida
     * lanza una expeción
     */
    private File validarSalida(DestinoSalida destino, File fichero, File directorio, String canal) {
        /*
        Comprueba que el destino seleccionado sea FICHERO, ya que si es CAPTURAR o DESCARTAR no
        va a escribir en un fichero
         */
        if (destino != DestinoSalida.FICHERO)
            return null;

        // Llama a resolverFichero para obtener la ruta completa
        File salida = resolverFichero(fichero, directorio);

        // Si salida es nulo lanza una excepción
        if (salida == null)
            throw new IllegalArgumentException("Selecciona un fichero para " + canal);

        /*
        Si la salida existe, pero no es un objeto File o no se puede escribir en ella lanza una
        excepción
         */
        if (salida.exists()) {

            if (!salida.isFile() || !salida.canWrite())
                throw new IllegalArgumentException("El fichero de " + canal + " no es escribible");

        } else {
            /*
            Si es un objeto File y se puede escribir guarda su carpeta
             */
            File carpeta = salida.getParentFile();

            /*
            Comprueba si la carpeta es nula, es un directorio o se puede escribir en ella, si
            se cumple alguna condición lanza una excepción
             */
            if (carpeta == null || !carpeta.isDirectory() || !carpeta.canWrite())
                throw new IllegalArgumentException("La carpeta de " + canal + " no es válida o no permite escribir");
        }

        return salida;
    }

    /**
     * Método que recibe un fichero de trabajo y un directorio de trabajo, comprueba que haya un fichero
     * seleccionado y devuelve la ruta de trabajo completa que apunta al fichero, pero no lo crea
     *
     * @param fichero
     * @param directorio
     * @return devuelve un objeto File que representa la ruta completa del fichero
     */
    private File resolverFichero(File fichero, File directorio) {
        if (fichero == null)
            return null;

        if (!fichero.isAbsolute())
            fichero = new File(directorio, fichero.getPath());

        return fichero.toPath().toAbsolutePath().normalize().toFile();
    }

    /**
     * Método que recibe un objeto ConfiguracionEjecucion con los atributos asignados a través del
     * constructor que genera una copia y devuelve una Ejecucion en base a esa configuración después
     * de comprobar que la configuración no es nula
     *
     * @param configuracion que recibe el método
     * @return devuelve un objeto Ejecucion listo para ejecutarse
     */
    public Ejecucion prepararRegistro(ConfiguracionEjecucion configuracion) {
        comprobarNullConfiguracion(configuracion);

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

    private String seleccionarClasePrincipal(TipoTarea tarea) {
        if (tarea == null)
            throw new IllegalArgumentException("La configuración no puede ser nula");

        return switch (tarea) {
            case TEXT_ANALYZER -> "org.example.processlab.programas.TextAnalyzer";

            case PRIME_BENCHMARK -> "org.example.processlab.programas.PrimeBenchmark";

            case PIPELINE ->
                    throw new UnsupportedOperationException("El pipeline requiere preparar dos programas por separado");
        };
    }

    /**
     * Recibe y valida la configuración de una tarea individual y construye el comando con el ejecutable de Java, la ruta de las clases compiladas,
     * el nombre de la clase principal y los argumentos. Configura el directorio de trabajo indicado o, si no se ha elegido ninguno, usa el de ProcessLab.
     * Si TextAnalyzer tiene un fichero como origen de entrada, lo conecta a la entrada estándar. También configura por separado la salida estándar y la salida
     * de errores para que se puedan leer, se escriban en un fichero o se descarten. Devuelve el ProcessBuilder listo para que lanzar() arranque el proceso.
     *
     * @param configuracion
     * @return
     */
    private ProcessBuilder prepararComando(ConfiguracionEjecucion configuracion) {

        validarConfiguracion(configuracion);
        String clasePrincipal = seleccionarClasePrincipal(configuracion.getTarea());
        /*
        Construye y guarda la ruta a java.exe, que más adelante indicará que programa abrir cuando ProcessLab arranque el proceso hijo.
         */
        String ejecutableJava = Path.of(System.getProperty("java.home"), "bin", "java.exe").toString();

        try {
            /*
            Obtiene la ruta desde la que Java cargó GestorProcesos y la guarda como texto en rutaClases. Luego se usa para indicarle al
            proceso hijo donde buscar la clase compilada de TextAnalyzer o PrimeBenchmark.
             */
            String rutaClases = Path.of(GestorProcesos.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();

            List<String> comando = new ArrayList<>();
            comando.add(ejecutableJava);
            comando.add("-Dfile.encoding=UTF-8");
            comando.add("-Dstdout.encoding=UTF-8");
            comando.add("-Dstderr.encoding=UTF-8");
            comando.add("-cp");
            comando.add(rutaClases);
            comando.add(clasePrincipal);

            comando.addAll(configuracion.getArgumentos());

            ProcessBuilder pb = new ProcessBuilder(comando);

            File directorio = configuracion.getDirectorioTrabajo();
            if (directorio == null)
                directorio = new File(System.getProperty("user.dir"));

            pb.directory(directorio);

            if (configuracion.getTarea() == TipoTarea.TEXT_ANALYZER && configuracion.getOrigenEntrada() == OrigenEntrada.FICHERO) {
                File entrada = resolverFichero(configuracion.getFicheroEntrada(), directorio);
                pb.redirectInput(entrada);
            }

            switch (configuracion.getDestinoStdout()) {
                case CAPTURAR -> pb.redirectOutput(ProcessBuilder.Redirect.PIPE);
                case FICHERO -> pb.redirectOutput(resolverFichero(configuracion.getFicheroStdout(), directorio));
                case DESCARTAR -> pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            }

            switch (configuracion.getDestinoStderr()) {
                case CAPTURAR -> pb.redirectError(ProcessBuilder.Redirect.PIPE);
                case FICHERO -> pb.redirectError(resolverFichero(configuracion.getFicheroStderr(), directorio));
                case DESCARTAR -> pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            }

            return pb;

        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Prepara el comando, crea el registro y arranca el proceso. Después envía la entrada cuando corresponde.
     * Guarda los fallos de arranque o comunicación y, si falla el envío, solicita terminar el proceso.
     * @param configuracion
     * @return Devuelve el registro para su seguimiento.
     */
    public Ejecucion lanzar(ConfiguracionEjecucion configuracion) {
        ProcessBuilder pb = prepararComando(configuracion);
        Ejecucion ejecucion = prepararRegistro(configuracion);

        try {
            Process proceso = pb.start();
            ejecucion.registrarInicio(proceso);

        } catch (IOException e) {
            ejecucion.registrarErrorArranque("No se pudo iniciar el proceso: " + e);
            return ejecucion;
        }

        try {
            enviarEntrada(ejecucion);

        } catch (IllegalStateException e) {
            ejecucion.registrarErrorComunicacion("Falló el envío de entrada: " + e);

            ejecucion.getProceso().destroy();
        }

        return ejecucion;
    }

    /**
     * Envía el texto configurado a la entrada estándar de TextAnalyzer, usando UTF-8, cuando recibe un único argumento y el origen es texto.
     * Después cierra el canal para indicar que terminó el envío. Si falla, lanza una excepción.
     * @param ejecucion
     */
    private void enviarEntrada(Ejecucion ejecucion) {
        ConfiguracionEjecucion configuracion = ejecucion.getConfiguracion();

        if (configuracion.getTarea() == TipoTarea.TEXT_ANALYZER
                && configuracion.getOrigenEntrada() == OrigenEntrada.TEXTO
                && configuracion.getArgumentos().size() == 1) {

            try (OutputStream entrada = ejecucion.getProceso().getOutputStream()) {
                byte[] texto = configuracion.getTextoEntrada()
                        .getBytes(StandardCharsets.UTF_8);

                entrada.write(texto);

            } catch (IOException e) {
                throw new IllegalStateException("No se pudo enviar el texto al proceso", e);
            }
        }
    }

    /**
     * Recoge los bytes disponibles de stdout o stderr y los acumula en memoria. Cuando el proceso termina, lee lo restante y cierra el canal.
     * Si ocurre un error, guarda el motivo en la ejecución.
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

    /**
     * Recoge las salidas configuradas como captura y comprueba si el proceso terminó. Al finalizar, guarda los textos en UTF-8,
     * obtiene el código de salida mediante waitFor(), actualiza el registro y elimina los buffers de captura.
     * @param ejecucion
     */
    public void comprobarFin(Ejecucion ejecucion) {

        if (ejecucion.getEstado() != EstadoEjecucion.EJECUTANDO && ejecucion.getEstado() != EstadoEjecucion.DETENCION_SOLICITADA)
            return;

        Process proceso = ejecucion.getProceso();
        ConfiguracionEjecucion configuracion = ejecucion.getConfiguracion();
        long id = ejecucion.getId();
        boolean terminado = !proceso.isAlive();

        if (configuracion.getDestinoStdout() == DestinoSalida.CAPTURAR) {
            ByteArrayOutputStream captura = capturasStdout.get(id);

            if (captura == null) {
                captura = new ByteArrayOutputStream();
                capturasStdout.put(id, captura);
            }

            recogerSalida(ejecucion, proceso.getInputStream(), captura, terminado, "stdout");

            if (terminado)
                ejecucion.setStdout(captura.toString(StandardCharsets.UTF_8));
        }

        if (configuracion.getDestinoStderr() == DestinoSalida.CAPTURAR) {
            ByteArrayOutputStream captura = capturasStderr.get(id);

            if (captura == null) {
                captura = new ByteArrayOutputStream();
                capturasStderr.put(id, captura);
            }

            recogerSalida(ejecucion, proceso.getErrorStream(), captura, terminado, "stderr");

            if (terminado)
                ejecucion.setStderr(captura.toString(StandardCharsets.UTF_8));
        }

        if (terminado) {
            try {
                int codigoSalida = proceso.waitFor();
                ejecucion.registrarFin(codigoSalida);

                capturasStdout.remove(id);
                capturasStderr.remove(id);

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
}