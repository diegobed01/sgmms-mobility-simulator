package app;

/**
 * Punto de entrada "puente" de {@link MapPreview} (igual que {@link Launcher}: no extiende Application).
 * Se ejecuta con: mvn javafx:run -Dmain.class=app.MapPreviewLauncher
 */
public class MapPreviewLauncher {

    public static void main(String[] args) {
        MapPreview.main(args);
    }
}
