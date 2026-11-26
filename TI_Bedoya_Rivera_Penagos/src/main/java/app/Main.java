package app;

import javafx.application.Application;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.net.URL;

/**
 * Arranque de JavaFX. Solo carga la vista (FXML); el FXML declara su controlador con
 * fx:controller. Aquí no hay lógica de negocio.
 * <p>Toda la aplicación vive en una sola ventana (escenarios y herramientas en el área central). La hoja
 * de estilos {@value #STYLESHEET} se aplica a ella y a cualquier diálogo que se abra después.</p>
 */
public class Main extends Application {

    /** Hoja de estilos común de todas las ventanas. */
    public static final String STYLESHEET = "/css/sgmms.css";

    @Override
    public void start(Stage stage) throws IOException {
        URL css = Main.class.getResource(STYLESHEET);
        if (css != null) {
            String stylesheet = css.toExternalForm();
            // every window opened later receives the same stylesheet when it is shown
            Window.getWindows().addListener((ListChangeListener<Window>) change -> {
                while (change.next()) {
                    for (Window window : change.getAddedSubList()) {
                        addStylesheet(window.getScene(), stylesheet);
                        window.sceneProperty().addListener(
                                (observable, oldScene, newScene) -> addStylesheet(newScene, stylesheet));
                    }
                }
            });
        }
        FXMLLoader loader = new FXMLLoader(Main.class.getResource("/fxml/main-view.fxml"));
        Scene scene = new Scene(loader.load());
        if (css != null) {
            addStylesheet(scene, css.toExternalForm());
        }
        stage.setTitle("SGMMS - Palmira");
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.setMaximized(true); // single window: map, dispatch panel and indicators fit at the same time
        controller.MainController main = loader.getController();
        stage.setOnHidden(event -> main.stop()); // stops the timers and the generator thread
        stage.show();
    }

    private static void addStylesheet(Scene scene, String stylesheet) {
        if (scene != null && !scene.getStylesheets().contains(stylesheet)) {
            scene.getStylesheets().add(stylesheet);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
