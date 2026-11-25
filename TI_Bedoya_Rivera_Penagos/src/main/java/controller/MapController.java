package controller;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import model.CityMap;
import model.Direction;
import model.Movement;
import model.Operator;
import model.Position;
import model.Vehicle;
import model.VehicleType;
import model.structures.LinkedList;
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
    private Direction facing = Direction.DOWN;
    private LinkedList<Vehicle> vehicles = new LinkedList<>();

    @FXML
    private void initialize() {
        try {
            map = new CityMap(DEFAULT_GRID);
            operator = new Operator(map, new Position(0, 0));
            keyHandler = new OperatorKeyHandler(operator);
            vehicles = demoFleet();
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
        Movement last = operator.getLastMovement();
        if (outcome == OperatorKeyHandler.Outcome.MOVED && last != null) {
            facing = last.getDirection(); // the sprite looks to where it moved
        }
        messageLabel.setText(outcome == OperatorKeyHandler.Outcome.REJECTED
                ? keyHandler.getMessage()
                : "Posición del operador: " + operator.getPosition());
        refresh();
    }

    /**
     * Vehicles shown on the map. Other screens (or the JSON load) can replace the example fleet.
     *
     * @param vehicles vehicles to draw; null leaves the map without vehicles
     */
    public void setVehicles(LinkedList<Vehicle> vehicles) {
        this.vehicles = vehicles == null ? new LinkedList<>() : vehicles;
        refresh();
    }

    /** Example fleet, one vehicle of each type, until the vehicles of vehicles.json are connected. */
    private static LinkedList<Vehicle> demoFleet() {
        LinkedList<Vehicle> fleet = new LinkedList<>();
        fleet.addLast(new Vehicle("PAT-01", VehicleType.PATROL, new Position(5, 3)));
        fleet.addLast(new Vehicle("AMB-01", VehicleType.AMBULANCE, new Position(4, 6)));
        fleet.addLast(new Vehicle("BOM-01", VehicleType.FIRE_TRUCK, new Position(9, 0)));
        return fleet;
    }

    /** Repaints the map. Called after every change of the model or of the size of the canvas. */
    private void refresh() {
        if (mapCanvas == null) {
            return;
        }
        renderer.draw(mapCanvas.getGraphicsContext2D(), mapCanvas.getWidth(), mapCanvas.getHeight(),
                map, operator == null ? null : operator.getPosition(), facing, vehicles);
    }
}
