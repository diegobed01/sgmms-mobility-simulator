package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Arranque provisional que abre solo la pantalla del Mapa de Tráfico, para probar el mapa y el teclado
 * mientras la navegación entre escenarios no está conectada. Se elimina al integrar las tres pantallas.
 */
public class MapPreview extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(MapPreview.class.getResource("/fxml/map-view.fxml"));
        stage.setTitle("SGMMS - Mapa de Tráfico");
        stage.setScene(new Scene(loader.load()));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
