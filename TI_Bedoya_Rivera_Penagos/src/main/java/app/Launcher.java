package app;

/**
 * Punto de entrada "puente". No extiende Application a propósito: ejecutar directamente una
 * clase que extiende Application desde el classpath puede fallar con
 * "JavaFX runtime components are missing". Ejecute SIEMPRE esta clase.
 */
public class Launcher {

    public static void main(String[] args) {
        Main.main(args);
    }
}
