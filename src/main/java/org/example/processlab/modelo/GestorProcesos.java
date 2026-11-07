package org.example.processlab.modelo;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class GestorProcesos {
    private List<Ejecucion> ejecuciones;
    private long siguienteId;

    public GestorProcesos() {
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
     * @param configuracion
     */
    private void comprobarNullConfiguracion(ConfiguracionEjecucion configuracion) {
        if (configuracion == null)
            throw new IllegalArgumentException("La configuración no puede ser nula");
    }

    /**
     * Método que valida la configuración de los atributos de la clase ConfiguracionEjecucion
     * llamándo a otros dos métodos auxiliares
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
        Si la salida existe pero no es un objeto File o no se puede escribir en ella lanza una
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

    //TODO: método prepararComando
    /*
    private ProcessBuilder prepararComando(ConfiguracionEjecucion configuracion) {

    }
     */
}