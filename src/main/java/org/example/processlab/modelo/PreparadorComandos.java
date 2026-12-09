package org.example.processlab.modelo;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Valida las opciones de lanzamiento y prepara comandos y destinos de fichero. */
final class PreparadorComandos {
    /**
     * Comprueba si ConfiguracionEjecucion es nulo
     *
     * @param configuracion
     */
    static void comprobarNullConfiguracion(ConfiguracionEjecucion configuracion) {
        if (configuracion == null)
            throw new IllegalArgumentException("La configuración no puede ser nula");
    }

    /**
     * Comprueba si dos rutas representan el mismo fichero, aunque estén escritas de forma diferente. Si alguna es nula, devuelve falso.
     * Si falla la comprobación, lanza una excepción con el motivo.
     *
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
     *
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

                entrada = resolverFichero(new File(argumentos.getFirst()), directorio);
            } else if (configuracion.getOrigenEntrada() == OrigenEntrada.FICHERO)
                entrada = resolverFichero(configuracion.getFicheroEntrada(), directorio);

            if (entrada != null && (!entrada.isFile() || !entrada.canRead()))
                throw new IllegalArgumentException("Selecciona un fichero de entrada legible");

            if (argumentos.size() == 1 && configuracion.getOrigenEntrada() == OrigenEntrada.FICHERO && entrada == null)
                throw new IllegalArgumentException("Selecciona un fichero de entrada");
        }

        /*
        Comprobamos con validarSalida() si es posible guardar la salida y el error en un fichero.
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
     * Comprueba si podemos usar el fichero elegido para guardar la salida de un proceso,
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
            // Si es un objeto File y se puede escribir guarda su carpeta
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
     * Recibe un fichero de trabajo y un directorio de trabajo, comprueba que haya un fichero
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
     * Recibe el tipo de tarea que se va a ejecutar y devuelve su ruta. En caso de
     * PIPELINE lanza una excepción, ya que requiere preparar dos programas.
     *
     * @param tarea
     * @return devuelve la ruta de la tarea que se va a ejecutar
     */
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
    ProcessBuilder prepararComando(ConfiguracionEjecucion configuracion) {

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
            String rutaClases = Path.of(PreparadorComandos.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();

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
     * Construye una ruta de salida distinta para cada instancia añadiendo un sufijo al nombre del fichero.
     * @param fichero
     * @param indice
     * @return Devuelve la ruta preparada o null si no se indicó ningún fichero.
     */
    File destinoInstancia(File fichero, int indice) {
        if (fichero == null)
            return null;

        return new File(fichero.getPath() + ".proceso-" + indice);
    }

    void validarSalidasPipeline(ConfiguracionEjecucion base, ConfiguracionEjecucion primero,
                               ConfiguracionEjecucion segundo) {
        // Ambos procesos pueden escribir simultáneamente sus ficheros.
        File directorio = base.getDirectorioTrabajo();

        if (directorio == null)
            directorio = new File(System.getProperty("user.dir"));

        File errorPrimero = validarSalida(primero.getDestinoStderr(),
                primero.getFicheroStderr(), directorio, "stderr de PrimeBenchmark");
        File errorSegundo = validarSalida(segundo.getDestinoStderr(),
                segundo.getFicheroStderr(), directorio, "stderr de TextAnalyzer");
        File salida = validarSalida(segundo.getDestinoStdout(),
                segundo.getFicheroStdout(), directorio, "stdout de TextAnalyzer");

        if (mismoFichero(errorPrimero, errorSegundo)
                || mismoFichero(salida, errorPrimero)
                || mismoFichero(salida, errorSegundo))
            throw new IllegalArgumentException("Los procesos necesitan destinos de salida distintos");
    }
}
