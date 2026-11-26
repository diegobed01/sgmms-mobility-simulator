package controller;

import exceptions.EmptyStructureException;
import exceptions.InvalidIncidentException;
import exceptions.InvalidIndicatorDataException;
import exceptions.NavigationException;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import model.CellType;
import model.CityMap;
import model.Incident;
import model.IncidentGenerator;
import model.IncidentManager;
import model.IndicatorService;
import model.Indicators;
import model.Position;
import model.Scenario;
import model.ScenarioManager;
import model.SimulationClock;
import model.SimulationSystem;
import model.VehicleManager;
import model.VehicleType;
import model.structures.HashTable;
import view.FxScenarioLoader;
import view.MonitoringFormatter;
import view.ScenarioCatalog;

import java.lang.reflect.Method;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Controller of the body of the main window (RF-1 and RF-13, APO II Entrega 3). It shows the three scenarios
 * (Monitoring Center, Traffic Map, Incident Panel) and the tools (vehicles, statistics, incident tree) in the
 * same window and keeps the indicator bar on top of all of them, so the indicators are visible everywhere
 * and the operator never has to switch windows.
 * <ul>
 *   <li>Navigation: {@link ScenarioManager} decides; {@link FxScenarioLoader} draws. If a scenario cannot
 *   be loaded, the manager keeps the current one and the reason is shown in red.</li>
 *   <li>Concurrency: a background thread ({@link ScheduledExecutorService}) generates incidents with
 *   {@link IncidentGenerator}, and a {@link Timeline} on the JavaFX thread refreshes the indicators
 *   every second with {@link IndicatorService}. The managers are synchronized, so both threads can use
 *   them at the same time; the background thread never touches the screen.</li>
 *   <li>Screens loaded inside a scenario that have {@code setIncidentManager(IncidentManager)} receive the
 *   manager of this screen, so what they register is counted in the indicators.</li>
 * </ul>
 */
public class ScenarioController {

    private static final Duration REFRESH_EVERY = Duration.seconds(1);
    private static final long GENERATE_EVERY_SECONDS = 4;
    private static final int MAX_ACTIVE_INCIDENTS = 12;
    private static final String SELECTED_STYLE = "-fx-background-color: #1a73e8; -fx-text-fill: white;";
    private static final String ERROR_STYLE = "-fx-text-fill: #c5221f;";
    private static final String VEHICLES_FXML = "/fxml/vehicle-view.fxml";
    private static final String STATISTICS_FXML = "/fxml/statistics-view.fxml";
    private static final String TREE_FXML = "/fxml/incident-tree-view.fxml";

    /** Same city as the map screen. */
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
    private HBox indicatorBar;
    @FXML
    private Label levelLabel;
    @FXML
    private Label titleLabel;
    @FXML
    private Label descriptionLabel;
    @FXML
    private StackPane contentPane;
    @FXML
    private Button monitoringButton;
    @FXML
    private Button mapButton;
    @FXML
    private Button incidentButton;
    @FXML
    private Button vehiclesButton;
    @FXML
    private Button statisticsButton;
    @FXML
    private Button treeButton;
    @FXML
    private Label messageLabel;

    /** FXML of the tool shown in the center (vehicles, statistics, tree); null while a scenario is shown. */
    private String currentTool;

    private final Label[] valueLabels = new Label[MonitoringFormatter.NAMES.length];
    /** Cards of the indicators computed on the city graph (CyED RF30 and RF33a). */
    private final Label[] graphLabels = new Label[MonitoringFormatter.GRAPH_NAMES.length];
    private final ListView<String> priorityList = new ListView<>();

    private IncidentManager incidents;
    private VehicleManager vehicles;
    /** Simulation shared with the other windows; null while the screen uses its own example data. */
    private SimulationSystem system;
    private final IndicatorService indicatorService = new IndicatorService();
    private ScenarioManager scenarios;
    private FxScenarioLoader loader;
    private Timeline autoRefresh;
    private ScheduledExecutorService generatorThread;

    @FXML
    private void initialize() {
        buildIndicatorBar();
        CityMap map = new CityMap(DEFAULT_GRID);
        vehicles = new VehicleManager(map);
        vehicles.registerVehicle("PAT-01", VehicleType.PATROL, new Position(5, 3));
        vehicles.registerVehicle("AMB-01", VehicleType.AMBULANCE, new Position(4, 6));
        vehicles.registerVehicle("BOM-01", VehicleType.FIRE_TRUCK, new Position(9, 0));
        incidents = new IncidentManager(map, new SimulationClock(), vehicles);

        loader = new FxScenarioLoader(contentPane, this::monitoringContent, this::shareManagers);
        scenarios = new ScenarioManager(loader);
        show(Scenario.MONITORING_CENTER);

        startGenerator(map);
        autoRefresh = new Timeline(new KeyFrame(REFRESH_EVERY, event -> refresh()));
        autoRefresh.setCycleCount(Animation.INDEFINITE);
        autoRefresh.play();
        refresh();
    }

    /**
     * Connects the three scenarios to the simulation shared by every window: the indicators, the map and
     * the incident panel show its incidents and vehicles, the generator thread adds incidents to it and the
     * bar shows the score of its operator. Null keeps the example data of this screen.
     */
    public void setSystem(SimulationSystem system) {
        if (system == null) {
            return;
        }
        if (generatorThread != null) {
            generatorThread.shutdownNow();
        }
        this.system = system;
        incidents = system.getIncidentManager();
        vehicles = system.getVehicleManager();
        startGenerator(system.getMap());
        Scenario current = scenarios.getCurrentScenario();
        if (currentTool != null) {
            showTool(currentTool, titleLabel.getText(), descriptionLabel.getText(), selectedToolButton());
        } else if (current != Scenario.MONITORING_CENTER) {
            loader.stopCurrent();
            show(current); // reload the screen so it receives the shared simulation
        }
        refresh();
    }

    @FXML
    private void onVehicles() {
        showTool(VEHICLES_FXML, "Vehículos", "Flota de la ciudad: estado, posición y filtros de cada unidad.", vehiclesButton);
    }

    @FXML
    private void onStatistics() {
        showTool(STATISTICS_FXML, "Estadísticas", "Indicadores calculados en tiempo real sobre los incidentes.", statisticsButton);
    }

    @FXML
    private void onIncidentTree() {
        showTool(TREE_FXML, "Árbol de incidentes", "Árbol binario de búsqueda de los incidentes activos por prioridad.", treeButton);
    }

    @FXML
    private void onMonitoring() {
        show(Scenario.MONITORING_CENTER);
    }

    @FXML
    private void onMap() {
        show(Scenario.TRAFFIC_MAP);
    }

    @FXML
    private void onIncidents() {
        show(Scenario.INCIDENT_PANEL);
    }

    /** Stops the timer, the generator thread and the screen of the current scenario. The window calls it on close. */
    public void stop() {
        if (autoRefresh != null) {
            autoRefresh.stop();
        }
        if (generatorThread != null) {
            generatorThread.shutdownNow();
        }
        if (loader != null) {
            loader.stopCurrent();
        }
    }

    // ------------------------------------------------------------------ navigation

    private void show(Scenario target) {
        try {
            scenarios.navigateTo(target);
            messageLabel.setText("");
        } catch (NavigationException e) {
            messageLabel.setStyle(ERROR_STYLE);
            messageLabel.setText(e.getMessage());
        }
        currentTool = null;
        Scenario current = scenarios.getCurrentScenario();
        titleLabel.setText(ScenarioCatalog.title(current));
        descriptionLabel.setText(ScenarioCatalog.description(current));
        highlight(current == Scenario.MONITORING_CENTER ? monitoringButton
                : current == Scenario.TRAFFIC_MAP ? mapButton : incidentButton);
        refresh();
    }

    /**
     * Shows a tool of the menu (vehicles, statistics, incident tree) in the same central area as the
     * scenarios, with the indicators still on top. If it cannot be loaded, the current screen stays.
     */
    private void showTool(String fxml, String title, String description, Button button) {
        try {
            loader.loadView(fxml);
            currentTool = fxml;
            titleLabel.setText(title);
            descriptionLabel.setText(description);
            highlight(button);
            messageLabel.setText("");
        } catch (Exception e) {
            messageLabel.setStyle(ERROR_STYLE);
            messageLabel.setText("No se pudo abrir " + title + ": " + e.getMessage());
        }
    }

    private Button selectedToolButton() {
        if (VEHICLES_FXML.equals(currentTool)) {
            return vehiclesButton;
        }
        return STATISTICS_FXML.equals(currentTool) ? statisticsButton : treeButton;
    }

    /** Marks the button of the screen on view. */
    private void highlight(Button selected) {
        Button[] all = {monitoringButton, mapButton, incidentButton, vehiclesButton, statisticsButton, treeButton};
        for (Button button : all) {
            if (button != null) {
                button.setStyle(button == selected ? SELECTED_STYLE : "");
            }
        }
    }

    /**
     * Gives the shared simulation to the screen just loaded (method setSystem) or, if it does not accept
     * one, the shared IncidentManager (method setIncidentManager).
     */
    private void shareManagers(Object controller) {
        if (system != null) {
            try {
                Method setter = controller.getClass().getMethod("setSystem", SimulationSystem.class);
                setter.invoke(controller, system);
                return;
            } catch (ReflectiveOperationException e) {
                // this screen does not take the whole simulation: it receives the incidents below
            }
        }
        try {
            Method setter = controller.getClass().getMethod("setVehicleManager", VehicleManager.class);
            setter.invoke(controller, vehicles);
            return;
        } catch (ReflectiveOperationException e) {
            // this screen does not show the fleet: it receives the incidents below
        }
        try {
            Method setter = controller.getClass().getMethod("setIncidentManager", IncidentManager.class);
            setter.invoke(controller, incidents);
        } catch (ReflectiveOperationException e) {
            // this screen works with its own data
        }
    }

    /** Monitoring Center: shortcuts to the map and the incident panel, and the incidents by priority. */
    private Node monitoringContent() {
        Button toMap = new Button("Ir al mapa y despacho");
        toMap.getStyleClass().add("primary");
        toMap.setOnAction(event -> show(Scenario.TRAFFIC_MAP));
        Button toPanel = new Button("Ir al panel de incidentes");
        toPanel.setOnAction(event -> show(Scenario.INCIDENT_PANEL));
        HBox shortcuts = new HBox(8, toMap, toPanel);
        VBox box = new VBox(8, shortcuts, new Label("Incidentes activos por prioridad (de mayor a menor):"), priorityList);
        VBox.setVgrow(priorityList, Priority.ALWAYS);
        priorityList.setPlaceholder(new Label("No hay incidentes activos."));
        return box;
    }

    // ------------------------------------------------------------------ concurrency

    /**
     * Background thread: every few seconds generates robberies, fires and traffic accidents (more likely on
     * the main road); it never touches the screen.
     */
    private void startGenerator(CityMap map) {
        HashTable<CellType, Double> robberies = new HashTable<>();
        robberies.put(CellType.COMMERCIAL, 0.08);
        robberies.put(CellType.RESIDENTIAL, 0.04);
        HashTable<CellType, Double> fires = new HashTable<>();
        fires.put(CellType.RESIDENTIAL, 0.02);
        fires.put(CellType.COMMERCIAL, 0.02);
        HashTable<CellType, Double> accidents = new HashTable<>();
        accidents.put(CellType.MAIN_ROAD, 0.04);
        accidents.put(CellType.ROAD, 0.005);
        IncidentGenerator generator = new IncidentGenerator(map, robberies, fires, accidents, 3, new Random(), incidents);
        generatorThread = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "generador-incidentes");
            thread.setDaemon(true); // it must not keep the application alive
            return thread;
        });
        int[] cycle = {0};
        generatorThread.scheduleAtFixedRate(() -> {
            try {
                if (incidents.getActiveIncidentCount() < MAX_ACTIVE_INCIDENTS) {
                    generator.generateRandomIncidents(cycle[0]++);
                }
            } catch (InvalidIncidentException e) {
                // a discarded incident does not stop the generator
            }
        }, GENERATE_EVERY_SECONDS, GENERATE_EVERY_SECONDS, TimeUnit.SECONDS);
    }

    /** JavaFX thread: recomputes the indicators and repaints the bar and the Monitoring Center. */
    private void refresh() {
        try {
            indicatorService.refresh(incidents.getActiveIncidents(), vehicles.getAllVehicles(),
                    system == null ? 0 : system.getOperator().getScore());
        } catch (InvalidIndicatorDataException e) {
            messageLabel.setStyle(ERROR_STYLE);
            messageLabel.setText(e.getMessage()); // the previous values stay on the bar
        }
        Indicators indicators = indicatorService.getIndicators();
        String[] values = MonitoringFormatter.values(indicators);
        for (int i = 0; i < values.length; i++) {
            valueLabels[i].setText(values[i]);
        }
        String[] graphValues = currentGraphValues();
        for (int i = 0; i < graphValues.length; i++) {
            graphLabels[i].setText(graphValues[i]);
        }
        String level = MonitoringFormatter.level(indicators);
        levelLabel.setText("Estado de la ciudad: " + level);
        levelLabel.setStyle("-fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 12; -fx-text-fill: white;"
                + "-fx-background-color: " + levelColor(level) + ";");
        if (currentTool == null && scenarios.getCurrentScenario() == Scenario.MONITORING_CENTER) {
            refreshPriorityList();
        }
    }

    /**
     * Graph indicators of the shared simulation: coverage of the Monitoring Center (BFS) and response
     * times read from the Floyd-Warshall matrix. Without a shared simulation there is no city graph,
     * so a dash is shown.
     */
    private String[] currentGraphValues() {
        if (system == null) {
            return MonitoringFormatter.emptyGraphValues();
        }
        try {
            return MonitoringFormatter.graphValues(system.refreshIndicators());
        } catch (RuntimeException e) {
            return MonitoringFormatter.emptyGraphValues(); // the RF-13 bar keeps working
        }
    }

    private void refreshPriorityList() {
        priorityList.getItems().clear();
        try {
            for (Incident incident : incidents.getIncidentsByPriority()) {
                priorityList.getItems().add(MonitoringFormatter.priorityLine(incident));
            }
        } catch (EmptyStructureException e) {
            // no active incidents: the placeholder is shown
        }
    }

    private void buildIndicatorBar() {
        for (int i = 0; i < MonitoringFormatter.NAMES.length; i++) {
            valueLabels[i] = new Label("0");
            indicatorBar.getChildren().add(indicatorCard(valueLabels[i], MonitoringFormatter.NAMES[i]));
        }
        for (int i = 0; i < MonitoringFormatter.GRAPH_NAMES.length; i++) {
            graphLabels[i] = new Label("\u2014");
            indicatorBar.getChildren().add(indicatorCard(graphLabels[i], MonitoringFormatter.GRAPH_NAMES[i]));
        }
    }

    private static VBox indicatorCard(Label value, String name) {
        value.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox card = new VBox(2, value, new Label(name));
        card.setPadding(new Insets(8, 12, 8, 12));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #dadce0;"
                + " -fx-border-radius: 8;");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private static String levelColor(String level) {
        switch (level) {
            case "Crítico":
                return "#d93025";
            case "Alerta":
                return "#f29900";
            default:
                return "#1e8e3e";
        }
    }
}
