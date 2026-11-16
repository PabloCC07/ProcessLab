package org.example.processlab.modelo;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class GestorProcesos {
    private List<Ejecucion> ejecuciones;
    private long siguienteId;

    public GestorProcesos() {
        this.ejecuciones = new ArrayList<>();
        this.siguienteId = 1;
    }

    public GestorProcesos(List<Ejecucion> ejecuciones, long siguienteId) {
        this.ejecuciones = new ArrayList<>();
        this.siguienteId = 1;
    }

    public long getSiguienteId() {
        return siguienteId;
    }

    public void setSiguienteId(long siguienteId) {
        this.siguienteId = siguienteId;
    }

    public void setEjecuciones(List<Ejecucion> ejecuciones) {
        this.ejecuciones = ejecuciones;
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
     * Método que valida la configuración de los atributos de la clase ConfiguracionEjecucion
     * llamándo a otros dos métodos auxiliares
     *
     * @param configuracion
     */
    private void validarConfiguracion(ConfiguracionEjecucion configuracion) {
        comprobarNullConfiguracion(configuracion);

        // Guarda la carpeta de trabajo elegida por el usuario
        File directorio = configuracion.getDirectorioTrabajo();

        // Si la carpeta es nula usa la carpeta de trabajo de la aplicación
        if (directorio == null)
            directorio = new File(System.getProperty("user.dir"));

        // Comprueba si la carpeta existe ya
        if (!directorio.isDirectory())
            throw new IllegalArgumentException("El directorio de trabajo no es válido");

        // Variable para guardar el fichero de entrada si hay que comprobarlo
        File entrada = null;

        // Si la tarea de la configuración es TEST_ANALYZER y el origen de entrada es un fichero
        if (configuracion.getTarea() == TipoTarea.TEXT_ANALYZER && configuracion.getOrigenEntrada() == OrigenEntrada.FICHERO) {
            // Obtiene el fichero elegido, resuelve su ruta respecto al directorio de trabajo y lo guarda en una variable
            entrada = resolverFichero(configuracion.getFicheroEntrada(), directorio);

            // Si alguna de estas condiciones se cumple salta una excepción
            if (entrada == null || !entrada.isFile() || !entrada.canRead()) {
                throw new IllegalArgumentException("Selecciona un fichero de entrada legible");
            }
        }

        /*
        Comprobamos con validarSalida() si es posible guardar la salida y el erroren un fichero.
        Si es posible lo guardamos en un objeto file
         */
        File stdout = validarSalida(configuracion.getDestinoStdout(), configuracion.getFicheroStdout(), directorio, "stdout");
        File stderr = validarSalida(configuracion.getDestinoStderr(), configuracion.getFicheroStderr(), directorio, "stderr");

        // Si la salida y error el mismo fichero lanzamos una excepción
        if (stdout != null && stdout.equals(stderr))
            throw new IllegalArgumentException("stdout y stderr deben usar ficheros distintos");

        // Si el fichero de entrada se usa como salida lanzamos una expeción
        if (entrada != null && (entrada.equals(stdout) || entrada.equals(stderr)))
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
     * Intenta arrancar el programa elegido y devuelve el registro de ese intento. Primero valida la configuración con prepararComando(),
     * si ese paso funciona crea un registro Ejecucion en estado PENDIENTE y lo añade al historial. Después lanza el proceso con start(),
     * si Java arranca el proceso, registrarIncicio() guarda el proceso y su PID y mara el registro como EJECUTANDO. Si el arranque falla
     * registrarErrorArranque() guarda el motivo y marca el registro como ERROR. Devuelve la Ejecucion para que el controlador la muestre
     * en el monitor.
     *
     * @param configuracion
     * @return devuelve el registro del intento de arranque
     */
    public Ejecucion lanzar(ConfiguracionEjecucion configuracion) {
        ProcessBuilder pb = prepararComando(configuracion);
        Ejecucion ejecucion = prepararRegistro(configuracion);

        try {
            Process proceso = pb.start();
            ejecucion.registrarInicio(proceso);

        } catch (IOException e) {
            ejecucion.registrarErrorArranque(e.getMessage());
        }
        return ejecucion;
    }

    /**
     * recibe una ejecución y revisa si su proceso ha terminado. Si la ejecución está en curso o se ha solicitado detenerla y el proceso ya ha acabado,
     * obtiene su código de salida y llama a registrarFin() para actualizar el registro. Si el proceso sigue activo, el método devuelve el control de inmediato.
     * @param ejecucion
     */
    public void comprobarFin(Ejecucion ejecucion) {
        if (ejecucion.getEstado() == EstadoEjecucion.EJECUTANDO || ejecucion.getEstado() == EstadoEjecucion.DETENCION_SOLICITADA) {
            if (ejecucion.getProceso().isAlive()) {
                return;
            }

            ejecucion.registrarFin(ejecucion.getProceso().exitValue());
        }
    }

    // TODO: método solicitarDetencion()
}