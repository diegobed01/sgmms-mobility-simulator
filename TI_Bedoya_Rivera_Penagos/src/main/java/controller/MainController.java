package controller;

import exceptions.SGMMSException;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import model.EventManager;
import model.Incident;
import model.SimulationController;
import model.SimulationOrder;
import model.SimulationSystem;
import model.structures.LinkedList;
import model.Vehicle;

/**
 * Controlador de la pantalla inicial. Conecta el modelo (SimulationController y EventManager) con la
 * vista a través de {@link SimulationRunner}: los hilos de la simulación no tocan la pantalla, le
 * entregan los cambios a {@link FxUiExecutor} ({@code Platform.runLater}) y esta clase los pinta.
 * <p>
 * Al arrancar carga desde los JSON la simulación que comparten todas las pantallas ({@link AppContext})
 * y se la entrega a cada ventana que abre. Cada ciclo del hilo de simulación avanza un segundo esa
 * simulación (los vehículos en camino se mueven por su ruta y los choques generan accidentes).
 * </p>
 * <p>
 * También guarda y carga la simulación con serialización (botones Guardar y Cargar) y muestra la
 * última acción del operador.
 * </p>
 */
public class MainController {

    private static final int CYCLE_INTERVAL_MS = 1000;
    private static final int MAX_EVENTS_PER_CYCLE = 10;

    @FXML
    private Label statusLabel;

    @FXML
    private Label simulationLabel;

    @FXML
    private Label lastActionLabel;

    private SimulationRunner runner;
    /** Last cycle of the runner that already moved the shared simulation one second. */
    private int lastTickedCycle;
    /** Windows opened from this menu; they are closed when another simulation is loaded. */
    private final LinkedList<Stage> openWindows = new LinkedList<>();
    private Timeline lastActionRefresh;

    @FXML
    private void initialize() {
        statusLabel.setText(loadSharedSimulation());
        try {
            // Listas vacías mientras no exista el escenario real (se reemplazan al integrar los paquetes).
            EventManager events = new EventManager(new LinkedList<Incident>(), new LinkedList<Vehicle>());
            SimulationController simulation = new SimulationController(CYCLE_INTERVAL_MS);
            runner = new SimulationRunner(simulation, events, new FxUiExecutor(), new SimulationRunner.Listener() {
                @Override
                public void onUpdate(SimulationSnapshot snapshot) {
                    simulationLabel.setText(snapshot.toStatusText());
                    advanceSharedSimulation(snapshot.getCycle());
                }

                @Override
                public void onError(String message) {
                    statusLabel.setText(message);
                }
            }, MAX_EVENTS_PER_CYCLE);
            simulationLabel.setText(runner.getSnapshot().toStatusText());
        } catch (SGMMSException e) {
            statusLabel.setText("No se pudo preparar la simulación: " + e.getMessage());
        }
        lastActionRefresh = new Timeline(new KeyFrame(Duration.seconds(1), event -> showLastAction()));
        lastActionRefresh.setCycleCount(Animation.INDEFINITE);
        lastActionRefresh.play();
        showLastAction();
    }

    /** Shows the last action of the operator (RF-17); it runs every second on the JavaFX thread. */
    private void showLastAction() {
        SimulationSystem system = AppContext.get();
        if (lastActionLabel != null) {
            lastActionLabel.setText(system == null ? "" : "Última acción: " + system.getLastActionText()
                    + "  |  Acciones registradas: " + system.getHistory().getSize()
                    + "  |  Puntaje del operador: " + system.getOperator().getScore());
        }
    }

    /**
     * Saves the shared simulation in a file chosen by the user (Java serialization, RF-16). If it fails,
     * the reason is shown and the simulation keeps running.
     */
    @FXML
    private void onSave() {
        File file = chooseFile(true);
        if (file == null) {
            return;
        }
        try {
            statusLabel.setText("Simulación guardada en " + AppContext.save(file.getAbsolutePath()));
        } catch (SGMMSException e) {
            statusLabel.setText(e.getMessage());
        }
    }

    /**
     * Continues a saved simulation. The open windows are closed, because they show the previous one; when
     * they are opened again they receive the recovered simulation.
     */
    @FXML
    private void onLoad() {
        File file = chooseFile(false);
        if (file == null) {
            return;
        }
        try {
            SimulationSystem recovered = AppContext.loadSaved(file.getAbsolutePath());
            closeOpenWindows();
            lastTickedCycle = runner == null ? 0 : runner.getSnapshot().getCycle();
            statusLabel.setText("Simulación recuperada: " + recovered.getIncidentManager().getActiveIncidentCount()
                    + " incidentes activos y puntaje " + recovered.getOperator().getScore()
                    + ". Abre de nuevo las pantallas para verla.");
            showLastAction();
        } catch (SGMMSException e) {
            statusLabel.setText(e.getMessage());
        }
    }

    private File chooseFile(boolean save) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(save ? "Guardar simulación" : "Cargar simulación");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Simulación SGMMS (*.ser)", "*.ser"));
        chooser.setInitialFileName("simulacion.ser");
        javafx.stage.Window owner = statusLabel.getScene() == null ? null : statusLabel.getScene().getWindow();
        return save ? chooser.showSaveDialog(owner) : chooser.showOpenDialog(owner);
    }

    private void showWindow(Stage stage) {
        openWindows.addLast(stage);
        stage.show();
    }

    private void closeOpenWindows() {
        for (Stage stage : openWindows) {
            stage.close(); // closing fires setOnHidden, which stops the timers and threads of the screen
        }
        openWindows.clear();
    }

    /**
     * Loads the simulation shared by every screen from the JSON files (RF-15). If a file is invalid the
     * error is shown and the screens open with their own example data, so the application keeps running.
     *
     * @return the text for the status label
     */
    private String loadSharedSimulation() {
        try {
            SimulationSystem system = AppContext.load();
            return "Sistema listo: mapa " + system.getMap().getWidth() + "x" + system.getMap().getHeight()
                    + " y " + system.getVehicleManager().getAllVehicles().size()
                    + " vehículos cargados desde los archivos JSON";
        } catch (SGMMSException e) {
            return "No se pudo cargar la configuración JSON (" + e.getMessage()
                    + "). Las pantallas usan datos de ejemplo.";
        }
    }

    /**
     * Each new cycle of the simulation thread is one second of the city: the vehicles en route advance
     * one segment and start the attention when they arrive (SimulationSystem.tick). It runs on the JavaFX
     * thread; the methods of the model are synchronized, so the generator thread can use it at the same time.
     */
    private void advanceSharedSimulation(int cycle) {
        SimulationSystem system = AppContext.get();
        if (system == null || cycle <= lastTickedCycle) {
            return;
        }
        try {
            while (lastTickedCycle < cycle) {
                system.tick();
                lastTickedCycle++;
            }
            LinkedList<Incident> accidents = system.detectCollisions();
            if (!accidents.isEmpty()) {
                statusLabel.setText("Colisión en " + accidents.getFirst().getLocation() + ": se registró el accidente "
                        + accidents.getFirst().getId() + (accidents.size() > 1 ? " y " + (accidents.size() - 1) + " más." : "."));
            }
        } catch (SGMMSException e) {
            statusLabel.setText("Error al avanzar la simulación: " + e.getMessage());
        }
    }

    /**
     * Opens the "Vehículos" screen in its own window. When the window closes, its refresh timer stops.
     * If the FXML cannot be loaded the error is shown in the status label and the main screen keeps working.
     */
    @FXML
    private void onOpenVehicles() {
        try {
            javafx.fxml.FXMLLoader loader =
                    new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/vehicle-view.fxml"));
            javafx.scene.Scene scene = new javafx.scene.Scene(loader.load());
            VehicleController vehicleScreen = loader.getController();
            SimulationSystem system = AppContext.get();
            if (system != null) {
                vehicleScreen.setVehicleManager(system.getVehicleManager());
            }
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("SGMMS - Vehículos");
            stage.setScene(scene);
            stage.setOnHidden(event -> vehicleScreen.stop());
            showWindow(stage);
        } catch (java.io.IOException | RuntimeException e) {
            statusLabel.setText("No se pudo abrir la pantalla de vehículos: " + e.getMessage());
        }
    }

    @FXML
    private void onStart() {
        send(SimulationOrder.START);
    }

    /**
     * Opens the "Escenarios" screen (Monitoring Center, Traffic Map and Incident Panel with the indicators
     * always visible). When the window closes, its timer and its generator thread stop.
     */
    @FXML
    private void onOpenScenarios() {
        try {
            javafx.fxml.FXMLLoader loader =
                    new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/scenario-view.fxml"));
            javafx.scene.Scene scene = new javafx.scene.Scene(loader.load());
            ScenarioController scenarioScreen = loader.getController();
            scenarioScreen.setSystem(AppContext.get());
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("SGMMS - Escenarios");
            stage.setScene(scene);
            stage.setOnHidden(event -> scenarioScreen.stop());
            showWindow(stage);
        } catch (java.io.IOException | RuntimeException e) {
            statusLabel.setText("No se pudo abrir la pantalla de escenarios: " + e.getMessage());
        }
    }

    @FXML
    private void onPause() {
        send(SimulationOrder.PAUSE);
    }

    /**
     * Opens the "Incidentes" screen (register, look up and update incidents) in its own window. When the
     * window closes its refresh timer stops. If the FXML cannot be loaded the error is shown in the status
     * label and the main screen keeps working.
     */
    @FXML
    private void onOpenIncidents() {
        try {
            javafx.fxml.FXMLLoader loader =
                    new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/incident-view.fxml"));
            javafx.scene.Scene scene = new javafx.scene.Scene(loader.load());
            IncidentController incidentScreen = loader.getController();
            incidentScreen.setSystem(AppContext.get());
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("SGMMS - Incidentes");
            stage.setScene(scene);
            stage.setOnHidden(event -> incidentScreen.stop());
            showWindow(stage);
        } catch (java.io.IOException | RuntimeException e) {
            statusLabel.setText("No se pudo abrir la pantalla de incidentes: " + e.getMessage());
        }
    }

    @FXML
    private void onResume() {
        send(SimulationOrder.RESUME);
    }

    @FXML
    private void onStop() {
        send(SimulationOrder.STOP);
    }

    /**
     * Opens the "Árbol binario" screen in its own window. If the FXML cannot be loaded the error is
     * shown in the status label and the main screen keeps working.
     */
    @FXML
    private void onOpenIncidentTree() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/incident-tree-view.fxml"));
            Scene scene = new Scene(loader.load());
            IncidentTreeController treeController = loader.getController();
            SimulationSystem system = AppContext.get();
            if (system != null) {
                treeController.setIncidentManager(system.getIncidentManager());
            }
            Stage stage = new Stage();
            stage.setTitle("SGMMS - Árbol de incidentes");
            stage.setScene(scene);
            stage.setOnHidden(event -> treeController.stop());
            showWindow(stage);
        } catch (IOException | RuntimeException e) {
            statusLabel.setText("No se pudo abrir el árbol de incidentes: " + e.getMessage());
        }
    }

    /** Applies an order; if the model rejects it, the message is shown and the application keeps running. */
    private void send(SimulationOrder order) {
        if (runner == null) {
            return;
        }
        try {
            runner.send(order);
            statusLabel.setText("Sistema listo");
        } catch (SGMMSException e) {
            statusLabel.setText(e.getMessage());
        }
    }

    /**
     * Opens the "Estadísticas" screen in its own window. When the window closes, its timer and its
     * background thread are stopped. If the FXML cannot be loaded the error is shown in the status label
     * and the main screen keeps working.
     */
    @FXML
    private void onOpenStatistics() {
        try {
            javafx.fxml.FXMLLoader loader =
                    new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/statistics-view.fxml"));
            javafx.scene.Scene scene = new javafx.scene.Scene(loader.load());
            StatisticsController statistics = loader.getController();
            SimulationSystem system = AppContext.get();
            if (system != null) {
                statistics.setIncidentManager(system.getIncidentManager());
            }
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("SGMMS - Estadísticas");
            stage.setScene(scene);
            stage.setOnHidden(event -> statistics.stop());
            showWindow(stage);
        } catch (java.io.IOException | RuntimeException e) {
            statusLabel.setText("No se pudo abrir la pantalla de estadísticas: " + e.getMessage());
        }
    }
}
