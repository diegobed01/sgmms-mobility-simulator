package controller;

import exceptions.InvalidIncidentException;
import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import exceptions.InvalidVehicleException;
import exceptions.SGMMSException;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import exceptions.EmptyStructureException;
import java.util.function.Supplier;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import model.CityMap;
import model.Direction;
import model.EmergencyCorridorService;
import model.Incident;
import model.IncidentManager;
import model.IncidentType;
import model.Movement;
import model.Operator;
import model.Position;
import model.Road;
import model.Severity;
import model.SimulationSystem;
import model.Vehicle;
import model.VehicleManager;
import model.VehicleStatus;
import model.VehicleType;
import model.structures.LinkedList;
import view.MapGeometry;
import view.MapRenderer;
import view.MapSnapshot;
import view.IncidentFormatter;
import view.MonitoringFormatter;

/**
 * Controller of the Traffic Map screen (RF-2, RF-12) with the dispatch panel on its right: the active
 * incidents by priority and the buttons to attend, assign, start and resolve them while the map keeps
 * moving ({@link MapDispatchActions}, RF-6 to RF-8). It knows the model (CityMap, Operator, VehicleManager,
 * IncidentManager, EmergencyCorridorService) and the view (MapRenderer): it passes the keys to the operator,
 * builds a {@link MapSnapshot} and repaints after every change. The renderer only reads the model.
 * <p>
 * The map, the vehicles and the incidents are provisional ones written in this class until the JSON loading
 * (RF-15) and the other screens are connected.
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

    @FXML
    private CheckBox corridorsCheck;

    @FXML
    private TextField originField;

    @FXML
    private TextField destinationField;

    @FXML
    private Label mobilityLabel;

    /** Dispatch panel next to the map: active incidents by priority. */
    @FXML
    private ListView<String> incidentList;

    @FXML
    private Label selectionLabel;

    @FXML
    private Label dispatchLabel;

    /** IDs of the rows of {@link #incidentList}, in the same order. */
    private final LinkedList<String> listedIds = new LinkedList<>();
    /** Incident chosen by the operator; it stays selected while the list refreshes. */
    private String selectedIncidentId;
    private boolean updatingList;

    /** Simulation shared with the other windows, used by the mobility query; null with provisional data. */
    private SimulationSystem system;

    private final MapRenderer renderer = new MapRenderer();
    private CityMap map;
    private Operator operator;
    private OperatorKeyHandler keyHandler;
    private VehicleManager vehicleManager;
    private IncidentManager incidentManager;
    private LinkedList<Road> corridors = new LinkedList<>();
    private Direction facing = Direction.DOWN;
    /** Vehicles given by another screen with {@link #setVehicles}; null means the ones of the vehicle manager. */
    private LinkedList<Vehicle> externalVehicles;
    /** Repaints the shared simulation every second (vehicles moving, new incidents). */
    private Timeline autoRefresh;

    @FXML
    private void initialize() {
        try {
            map = new CityMap(DEFAULT_GRID);
            operator = new Operator(map, new Position(0, 0));
            keyHandler = new OperatorKeyHandler(operator);
            loadProvisionalData();
        } catch (InvalidMapException | InvalidPositionException | InvalidVehicleException
                 | InvalidIncidentException e) {
            messageLabel.setText("No se pudo preparar el mapa: " + e.getMessage());
        }
        loadCorridors();
        corridorsCheck.setOnAction(event -> refresh());
        mapCanvas.widthProperty().bind(canvasHolder.widthProperty());
        mapCanvas.heightProperty().bind(canvasHolder.heightProperty());
        mapCanvas.widthProperty().addListener((observable, oldValue, newValue) -> refresh());
        mapCanvas.heightProperty().addListener((observable, oldValue, newValue) -> refresh());
        mapCanvas.setOnMouseClicked(this::onMouseClicked);
        // The keys are caught on the scene so the map answers without having to click it first. The filter
        // is removed when the map leaves the window, so going back to the map does not move the operator twice.
        mapCanvas.sceneProperty().addListener((observable, oldScene, scene) -> {
            if (oldScene != null) {
                oldScene.removeEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
            }
            if (scene != null) {
                scene.addEventFilter(KeyEvent.KEY_PRESSED, keyFilter);
            }
        });
        if (incidentList != null) {
            incidentList.setPlaceholder(new Label("No hay incidentes activos."));
            incidentList.getSelectionModel().selectedIndexProperty().addListener((observable, oldIndex, index) -> {
                if (!updatingList) {
                    int i = index.intValue();
                    selectIncident(i >= 0 && i < listedIds.size() ? listedIds.get(i) : null);
                }
            });
        }
        refresh();
    }

    /** Provisional vehicles and incidents, to see every layer of the map before the real data is connected. */
    private void loadProvisionalData() throws InvalidVehicleException, InvalidIncidentException {
        incidentManager = new IncidentManager(map);
        vehicleManager = new VehicleManager(map, incidentManager);
        Incident accident = incidentManager.registerIncident(IncidentType.ACCIDENT, new Position(5, 3),
                Severity.HIGH, "Choque en la vía principal");
        incidentManager.registerIncident(IncidentType.ROBBERY, new Position(7, 4),
                Severity.LOW, "Robo en zona comercial");
        incidentManager.registerIncident(IncidentType.FIRE, new Position(2, 5),
                Severity.MEDIUM, "Incendio en zona residencial");
        Vehicle ambulance = vehicleManager.registerVehicle("AMB-1", VehicleType.AMBULANCE, new Position(0, 3));
        vehicleManager.registerVehicle("PAT-1", VehicleType.PATROL, new Position(9, 0));
        vehicleManager.registerVehicle("FIR-1", VehicleType.FIRE_TRUCK, new Position(9, 7));
        vehicleManager.registerVehicle("PAT-2", VehicleType.PATROL, new Position(0, 7));
        vehicleManager.changeVehicleStatus(ambulance.getId(), VehicleStatus.EN_ROUTE, accident.getId());
        vehicleManager.changeVehicleStatus("PAT-2", VehicleStatus.OUT_OF_SERVICE, null);
    }

    /**
     * Asks the emergency corridors (RF-12) once. While the service is not implemented the layer stays empty and
     * the message bar says so.
     */
    private void loadCorridors() {
        if (map == null) {
            return;
        }
        try {
            corridors = new EmergencyCorridorService(map).getEmergencyCorridors();
        } catch (InvalidMapException | UnsupportedOperationException e) {
            corridors = new LinkedList<>();
            corridorsCheck.setDisable(true);
            messageLabel.setText("No se pudieron calcular los corredores de emergencia: " + e.getMessage());
        }
    }

    private final javafx.event.EventHandler<KeyEvent> keyFilter = this::onKeyPressed;

    private void onKeyPressed(KeyEvent event) {
        if (keyHandler == null || event.getTarget() instanceof TextInputControl) {
            return; // typing a cell in a text field must not move the operator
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

    /** A click on a cell tells what is on it. It only reads the model. */
    private void onMouseClicked(MouseEvent event) {
        if (map == null) {
            return;
        }
        MapGeometry geometry = new MapGeometry(map.getWidth(), map.getHeight(),
                mapCanvas.getWidth(), mapCanvas.getHeight());
        int column = geometry.columnAt(event.getX());
        int row = geometry.rowAt(event.getY());
        if (column < 0 || row < 0) {
            messageLabel.setText("Posición fuera del mapa.");
            return;
        }
        messageLabel.setText(buildSnapshot().describeCell(new Position(column, row)));
        String clicked = MapDispatchActions.incidentAt(system, new Position(column, row));
        if (clicked != null) {
            selectIncident(clicked);
            refreshIncidentList();
        }
        if (originField != null) {
            // the clicked cell fills the mobility query: first the origin, then the destination
            TextField target = originField.getText().isBlank() || !destinationField.getText().isBlank()
                    ? originField : destinationField;
            if (target == originField) {
                destinationField.clear();
            }
            target.setText(column + "," + row);
        }
    }

    /**
     * Mobility query (RF-11): distance, estimated response time and least-cost route between the two
     * cells of the fields. A wrong cell shows the reason and the map keeps working.
     */
    @FXML
    private void onMobilityQuery() {
        try {
            mobilityLabel.setStyle("-fx-text-fill: #188038;");
            mobilityLabel.setText(MobilityQuery.describe(system, MobilityQuery.parse(originField.getText(), "origen"),
                    MobilityQuery.parse(destinationField.getText(), "destino")));
        } catch (SGMMSException e) {
            mobilityLabel.setStyle("-fx-text-fill: #c5221f;");
            mobilityLabel.setText(e.getMessage());
        }
    }

    /** Blocks the road between the two cells of the fields (CyED RF31). */
    @FXML
    private void onBlockRoad() {
        roadAction(true);
    }

    /** Unblocks the road between the two cells of the fields (CyED RF31). */
    @FXML
    private void onUnblockRoad() {
        roadAction(false);
    }

    /**
     * Blocks or unblocks a road of the shared simulation and shows the components and the isolated
     * incidents found with DFS. The emergency corridors are recomputed without the blocked roads.
     */
    private void roadAction(boolean block) {
        try {
            Position a = MobilityQuery.parse(originField.getText(), "origen");
            Position b = MobilityQuery.parse(destinationField.getText(), "destino");
            String answer = block ? RoadBlockActions.block(system, a, b) : RoadBlockActions.unblock(system, a, b);
            mobilityLabel.setStyle("-fx-text-fill: #188038;");
            mobilityLabel.setText(answer);
            reloadCorridors();
        } catch (SGMMSException e) {
            mobilityLabel.setStyle("-fx-text-fill: #c5221f;");
            mobilityLabel.setText(e.getMessage());
        }
        refresh();
    }

    /** Corridors of the shared simulation; a city split by blocked roads has none. */
    private void reloadCorridors() {
        if (system == null) {
            return;
        }
        try {
            corridors = system.getCorridorService().getEmergencyCorridors();
            corridorsCheck.setDisable(false);
            messageLabel.setText("");
        } catch (SGMMSException e) {
            corridors = new LinkedList<>();
            corridorsCheck.setDisable(true);
            messageLabel.setText("No hay corredores de emergencia: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ dispatch panel

    @FXML
    private void onAttendNext() {
        dispatch(() -> MapDispatchActions.attendNext(system));
    }

    @FXML
    private void onAssignSuggested() {
        dispatch(() -> MapDispatchActions.assignSuggested(system, selectedIncidentId));
    }

    @FXML
    private void onStartAttention() {
        dispatch(() -> MapDispatchActions.startAttention(system, selectedIncidentId));
    }

    @FXML
    private void onResolve() {
        dispatch(() -> MapDispatchActions.resolve(system, selectedIncidentId));
    }

    /** Runs a dispatch action, shows its answer (green) or its reason (red) and repaints. */
    private void dispatch(Supplier<String> action) {
        try {
            dispatchLabel.setStyle("-fx-text-fill: #188038;");
            dispatchLabel.setText(action.get());
        } catch (SGMMSException e) {
            dispatchLabel.setStyle("-fx-text-fill: #c5221f;");
            dispatchLabel.setText(e.getMessage());
        }
        refresh();
    }

    private void selectIncident(String id) {
        selectedIncidentId = id;
        showSelection();
    }

    /** Shows the data of the selected incident (ID, type, location, severity, status, vehicle). */
    private void showSelection() {
        if (selectionLabel == null) {
            return;
        }
        if (selectedIncidentId == null || incidentManager == null) {
            selectionLabel.setText("Selecciona un incidente en la lista o haz clic sobre él en el mapa.");
            return;
        }
        try {
            selectionLabel.setText(IncidentFormatter.detail(incidentManager.findIncidentById(selectedIncidentId)));
        } catch (SGMMSException e) {
            selectionLabel.setText(e.getMessage());
        }
    }

    /**
     * Rebuilds the list of active incidents by priority only when it changed, keeping the selection, so
     * the refresh of every second does not take the row away from the operator.
     */
    private void refreshIncidentList() {
        if (incidentList == null || incidentManager == null) {
            return;
        }
        LinkedList<String> ids = new LinkedList<>();
        LinkedList<String> lines = new LinkedList<>();
        try {
            for (Incident incident : incidentManager.getIncidentsByPriority()) {
                ids.addLast(incident.getId());
                lines.addLast(MonitoringFormatter.priorityLine(incident)
                        + (incident.getAssignedVehicleId() == null ? "" : " · " + incident.getAssignedVehicleId()));
            }
        } catch (EmptyStructureException e) {
            // no active incidents: the placeholder is shown
        }
        boolean changed = lines.size() != incidentList.getItems().size();
        int index = 0;
        for (String line : lines) {
            if (!changed && !line.equals(incidentList.getItems().get(index))) {
                changed = true;
            }
            index++;
        }
        if (selectedIncidentId != null && !contains(ids, selectedIncidentId)) {
            selectedIncidentId = null; // it was resolved
        }
        if (changed) {
            updatingList = true;
            incidentList.getItems().clear();
            listedIds.clear();
            for (String line : lines) {
                incidentList.getItems().add(line);
            }
            for (String id : ids) {
                listedIds.addLast(id);
            }
            updatingList = false;
        }
        int selectedRow = indexOf(listedIds, selectedIncidentId);
        if (selectedRow != incidentList.getSelectionModel().getSelectedIndex()) {
            updatingList = true;
            if (selectedRow < 0) {
                incidentList.getSelectionModel().clearSelection();
            } else {
                incidentList.getSelectionModel().select(selectedRow);
                incidentList.scrollTo(selectedRow);
            }
            updatingList = false;
        }
        showSelection();
    }

    private static boolean contains(LinkedList<String> ids, String id) {
        return indexOf(ids, id) >= 0;
    }

    private static int indexOf(LinkedList<String> ids, String id) {
        if (id == null) {
            return -1;
        }
        int index = 0;
        for (String current : ids) {
            if (current.equals(id)) {
                return index;
            }
            index++;
        }
        return -1;
    }

    @FXML
    private void onClearQuery() {
        originField.clear();
        destinationField.clear();
        mobilityLabel.setText("");
    }

    /**
     * Shows the simulation shared by every window instead of the provisional data: the map and vehicles
     * loaded from the JSON files, the incidents of every screen, the operator and the emergency corridors
     * of the road graph. The map is repainted every second, so the vehicles en route are seen moving along
     * their planned route. Null keeps the provisional data.
     */
    public void setSystem(SimulationSystem system) {
        if (system == null) {
            return;
        }
        this.system = system;
        map = system.getMap();
        operator = system.getOperator();
        keyHandler = new OperatorKeyHandler(operator);
        vehicleManager = system.getVehicleManager();
        incidentManager = system.getIncidentManager();
        externalVehicles = null;
        try {
            corridors = system.getCorridorService().getEmergencyCorridors();
            corridorsCheck.setDisable(false);
        } catch (SGMMSException e) {
            corridors = new LinkedList<>();
            corridorsCheck.setDisable(true);
            messageLabel.setText("No se pudieron calcular los corredores de emergencia: " + e.getMessage());
        }
        if (autoRefresh == null) {
            autoRefresh = new Timeline(new KeyFrame(Duration.seconds(1), event -> refresh()));
            autoRefresh.setCycleCount(Animation.INDEFINITE);
            autoRefresh.play();
        }
        refresh();
    }

    /** Stops the automatic repaint; the scenario window calls it when it changes of screen or closes. */
    public void stop() {
        if (autoRefresh != null) {
            autoRefresh.stop();
            autoRefresh = null;
        }
    }

    /**
     * Vehicles shown on the map. Other screens (or the JSON load) can replace the provisional ones.
     *
     * @param vehicles vehicles to draw; null goes back to the vehicles of the vehicle manager
     */
    public void setVehicles(LinkedList<Vehicle> vehicles) {
        this.externalVehicles = vehicles;
        refresh();
    }

    private MapSnapshot buildSnapshot() {
        LinkedList<Vehicle> vehicles = externalVehicles != null ? externalVehicles
                : vehicleManager == null ? null : vehicleManager.getAllVehicles();
        return new MapSnapshot(map,
                operator == null ? null : operator.getPosition(),
                vehicles,
                incidentManager == null ? null : incidentManager.getActiveIncidents(),
                corridorsCheck.isSelected() ? corridors : null,
                system == null ? null : system.getNetwork().getBlockedRoads());
    }

    /** Repaints the map. Called after every change of the model or of the size of the canvas. */
    private void refresh() {
        if (mapCanvas == null) {
            return;
        }
        renderer.draw(mapCanvas.getGraphicsContext2D(), mapCanvas.getWidth(), mapCanvas.getHeight(),
                buildSnapshot(), facing);
        refreshIncidentList();
    }
}
