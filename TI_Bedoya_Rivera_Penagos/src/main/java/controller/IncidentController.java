package controller;

import exceptions.IncidentNotFoundException;
import exceptions.InvalidIncidentException;
import exceptions.InvalidStatusTransitionException;
import exceptions.VehicleNotFoundException;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.Duration;
import model.CityMap;
import model.Incident;
import model.IncidentManager;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationClock;
import model.VehicleManager;
import model.VehicleType;
import view.IncidentFormatter;

import java.util.function.Function;

/**
 * Controller of the "Incidentes" screen (APO II, Entrega 3): register an incident, look it up by ID and
 * update its state, vehicle and resolution time. The table lists the active incidents.
 * <p>
 * MVC: the model is {@link IncidentManager}; the view is the FXML plus {@link IncidentFormatter}; this
 * class only reads the form ({@link IncidentForm}), calls the model and shows the answer.
 * </p>
 * <p>
 * Errors: every rule of the model (invalid location, forbidden transition, unknown vehicle...) arrives as
 * an exception of the package {@code exceptions}; it is caught here and its message is shown in red, so
 * the window never closes because of a wrong value.
 * </p>
 * <p>
 * Concurrency: the simulation threads may change the incidents while this screen is open. A
 * {@link Timeline} refreshes the table every second on the JavaFX thread with the copy that
 * {@code getActiveIncidents()} builds inside the lock of the manager.
 * </p>
 */
public class IncidentController {

    private static final Duration REFRESH_EVERY = Duration.seconds(1);
    private static final String ERROR_STYLE = "-fx-text-fill: #c5221f;";
    private static final String OK_STYLE = "-fx-text-fill: #188038;";

    /** Same city as the map screen, used until the screen receives the managers of the simulation. */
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
    private ComboBox<IncidentType> typeBox;
    @FXML
    private ComboBox<Severity> severityBox;
    @FXML
    private TextField xField;
    @FXML
    private TextField yField;
    @FXML
    private TextArea descriptionArea;
    @FXML
    private TextField searchField;
    @FXML
    private Label detailLabel;
    @FXML
    private ComboBox<IncidentStatus> statusBox;
    @FXML
    private TextField vehicleField;
    @FXML
    private TextField resolutionField;
    @FXML
    private TableView<Incident> incidentTable;
    @FXML
    private TableColumn<Incident, String> idColumn;
    @FXML
    private TableColumn<Incident, String> typeColumn;
    @FXML
    private TableColumn<Incident, String> severityColumn;
    @FXML
    private TableColumn<Incident, String> statusColumn;
    @FXML
    private TableColumn<Incident, String> positionColumn;
    @FXML
    private TableColumn<Incident, String> vehicleColumn;
    @FXML
    private Label summaryLabel;
    @FXML
    private Label messageLabel;

    private IncidentManager incidents;
    private Incident current;
    private Timeline autoRefresh;

    @FXML
    private void initialize() {
        incidents = createDefaultManager();

        typeBox.setItems(FXCollections.observableArrayList(IncidentType.values()));
        typeBox.getSelectionModel().selectFirst();
        showWithLabels(typeBox, IncidentFormatter::label);
        severityBox.setItems(FXCollections.observableArrayList(Severity.values()));
        severityBox.getSelectionModel().select(Severity.MEDIUM);
        showWithLabels(severityBox, IncidentFormatter::label);
        statusBox.setItems(FXCollections.observableArrayList(IncidentStatus.values()));
        statusBox.getItems().add(0, null);
        showWithLabels(statusBox, IncidentFormatter::label);

        idColumn.setCellValueFactory(cell -> text(cell.getValue().getId()));
        typeColumn.setCellValueFactory(cell -> text(IncidentFormatter.label(cell.getValue().getType())));
        severityColumn.setCellValueFactory(cell -> text(IncidentFormatter.label(cell.getValue().getSeverity())));
        statusColumn.setCellValueFactory(cell -> text(IncidentFormatter.label(cell.getValue().getStatus())));
        positionColumn.setCellValueFactory(cell -> text(IncidentFormatter.position(cell.getValue().getLocation())));
        vehicleColumn.setCellValueFactory(cell -> text(IncidentFormatter.vehicle(cell.getValue().getAssignedVehicleId())));
        incidentTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                select(selected);
            }
        });

        autoRefresh = new Timeline(new KeyFrame(REFRESH_EVERY, event -> refresh()));
        autoRefresh.setCycleCount(Animation.INDEFINITE);
        autoRefresh.play();
        refresh();
    }

    /** Uses the IncidentManager of the running simulation instead of the one of this screen. */
    public void setIncidentManager(IncidentManager incidents) {
        if (incidents != null) {
            this.incidents = incidents;
            current = null;
            detailLabel.setText("");
            refresh();
        }
    }

    /** Stops the automatic refresh; the window calls it when it closes. */
    public void stop() {
        if (autoRefresh != null) {
            autoRefresh.stop();
        }
    }

    @FXML
    private void onRegister() {
        try {
            Position location = new Position(IncidentForm.coordinate(xField.getText(), "x"),
                    IncidentForm.coordinate(yField.getText(), "y"));
            Incident created = incidents.registerIncident(typeBox.getValue(), location,
                    severityBox.getValue(), descriptionArea.getText());
            descriptionArea.clear();
            select(created);
            showOk("Incidente " + created.getId() + " registrado como pendiente.");
        } catch (InvalidIncidentException e) {
            showError(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onSearch() {
        try {
            select(incidents.findIncidentById(IncidentForm.requiredId(searchField.getText(), "incidente")));
            showOk("");
        } catch (InvalidIncidentException | IncidentNotFoundException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Applies the changes of the update panel to the selected incident. Empty fields keep the current
     * values; if the model rejects the change, nothing is modified and the reason is shown.
     */
    @FXML
    private void onUpdate() {
        if (current == null) {
            showError("Selecciona un incidente de la tabla o búscalo por su ID.");
            return;
        }
        try {
            Incident updated = incidents.updateIncident(current.getId(), statusBox.getValue(),
                    IncidentForm.optionalId(vehicleField.getText()),
                    IncidentForm.resolutionTime(resolutionField.getText()));
            select(updated);
            vehicleField.clear();
            resolutionField.clear();
            statusBox.setValue(null);
            showOk("Incidente " + updated.getId() + " actualizado: "
                    + IncidentFormatter.label(updated.getStatus()) + ".");
        } catch (InvalidIncidentException | IncidentNotFoundException | VehicleNotFoundException
                 | InvalidStatusTransitionException e) {
            showError(e.getMessage());
        }
        refresh();
    }

    /** Runs on the JavaFX thread: repaints the table with a copy of the active incidents. */
    private void refresh() {
        Incident selected = incidentTable.getSelectionModel().getSelectedItem();
        incidentTable.getItems().clear();
        int pending = 0;
        for (Incident incident : incidents.getActiveIncidents()) {
            incidentTable.getItems().add(incident);
            if (incident.getStatus() == IncidentStatus.PENDING) {
                pending++;
            }
        }
        if (selected != null && incidentTable.getItems().contains(selected)) {
            incidentTable.getSelectionModel().select(selected);
        }
        int active = incidentTable.getItems().size();
        summaryLabel.setText("Activos: " + active + "  |  Pendientes: " + pending
                + "  |  En proceso: " + (active - pending));
        if (current != null) {
            detailLabel.setText(IncidentFormatter.detail(current));
        }
    }

    private void select(Incident incident) {
        current = incident;
        detailLabel.setText(IncidentFormatter.detail(incident));
    }

    private void showOk(String message) {
        messageLabel.setStyle(OK_STYLE);
        messageLabel.setText(message);
    }

    private void showError(String message) {
        messageLabel.setStyle(ERROR_STYLE);
        messageLabel.setText(message);
    }

    /** Manager of this screen while it is not connected to the simulation: the city map and 3 vehicles. */
    private static IncidentManager createDefaultManager() {
        CityMap map = new CityMap(DEFAULT_GRID);
        VehicleManager vehicles = new VehicleManager(map);
        vehicles.registerVehicle("PAT-01", VehicleType.PATROL, new Position(5, 3));
        vehicles.registerVehicle("AMB-01", VehicleType.AMBULANCE, new Position(4, 6));
        vehicles.registerVehicle("BOM-01", VehicleType.FIRE_TRUCK, new Position(9, 0));
        return new IncidentManager(map, new SimulationClock(), vehicles);
    }

    private static ReadOnlyStringWrapper text(String value) {
        return new ReadOnlyStringWrapper(value);
    }

    /** Shows the enum values of a combo box with their Spanish names. */
    private static <T> void showWithLabels(ComboBox<T> box, Function<T, String> label) {
        box.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : label.apply(item));
            }
        });
        box.setButtonCell(box.getCellFactory().call(null));
    }
}
