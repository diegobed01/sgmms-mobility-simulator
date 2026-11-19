package controller;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import model.CityMap;
import model.Operator;
import model.Position;
import view.MapRenderer;

/**
 * Controller of the Traffic Map screen (RF-2). It knows the model (CityMap, Operator) and the view
 * (MapRenderer): it passes the keys to the operator and repaints after every change. The renderer only
 * reads the model.
 * <p>
 * The map is a provisional one written in this class until the JSON loading (RF-15) is connected.
 * </p>
 */
public class MapController {

    /** Provisional map: 0 road, 1 obstacle, 2 residential, 3 commercial, 4 main road. */
    private static final int[][] DEFAULT_GRID = {
            {0, 0, 0, 2, 2, 0, 3, 3, 0, 0},
            {0, 1, 0, 2, 2, 0, 3, 3, 1, 0},
            {0, 1, 0, 0, 0, 0, 0, 0, 1, 0},
            {4, 4, 4, 4, 4, 4, 4, 4, 4, 4},
            {0, 0, 2, 2, 0, 3, 3, 0, 0, 0},
            {0, 1, 2, 2, 0, 3, 3, 0, 1, 0},
            {0, 1, 0, 0, 0, 0, 0, 0, 1, 0},
            {0, 0, 0, 2, 2, 0, 0, 0, 0, 0}
    };

    @FXML
    private Pane canvasHolder;

    @FXML
    private Canvas mapCanvas;

    @FXML
    private Label messageLabel;

    private final MapRenderer renderer = new MapRenderer();
    private CityMap map;
    private Operator operator;
    private OperatorKeyHandler keyHandler;

    @FXML
    private void initialize() {
        try {
            map = new CityMap(DEFAULT_GRID);
            operator = new Operator(map, new Position(0, 0));
            keyHandler = new OperatorKeyHandler(operator);
        } catch (InvalidMapException | InvalidPositionException e) {
            messageLabel.setText("No se pudo preparar el mapa: " + e.getMessage());
        }
        mapCanvas.widthProperty().bind(canvasHolder.widthProperty());
        mapCanvas.heightProperty().bind(canvasHolder.heightProperty());
        mapCanvas.widthProperty().addListener((observable, oldValue, newValue) -> refresh());
        mapCanvas.heightProperty().addListener((observable, oldValue, newValue) -> refresh());
        // The keys are caught on the scene so the map answers without having to click it first.
        mapCanvas.sceneProperty().addListener((observable, oldScene, scene) -> {
            if (scene != null) {
                scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKeyPressed);
            }
        });
        refresh();
    }

    private void onKeyPressed(KeyEvent event) {
        if (keyHandler == null) {
            return;
        }
        OperatorKeyHandler.Outcome outcome = keyHandler.handle(event.getCode().name());
        if (outcome == OperatorKeyHandler.Outcome.IGNORED) {
            return;
        }
        event.consume();
        messageLabel.setText(outcome == OperatorKeyHandler.Outcome.REJECTED
                ? keyHandler.getMessage()
                : "Posición del operador: " + operator.getPosition());
        refresh();
    }

    /** Repaints the map. Called after every change of the model or of the size of the canvas. */
    private void refresh() {
        renderer.draw(mapCanvas.getGraphicsContext2D(), mapCanvas.getWidth(), mapCanvas.getHeight(),
                map, operator == null ? null : operator.getPosition());
    }
}
