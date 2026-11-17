package controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controlador de la pantalla inicial. Por ahora solo muestra un mensaje; aquí se conectarán
 * el modelo (ScenarioManager, SimulationController) y las tres pantallas.
 */
public class MainController {

    @FXML
    private Label statusLabel;

    @FXML
    private void initialize() {
        statusLabel.setText("Sistema listo");
    }
}
