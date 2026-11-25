package controller;

import exceptions.InvalidStatusTransitionException;
import exceptions.InvalidVehicleException;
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
import javafx.scene.control.TextField;
import javafx.util.Duration;
import model.Position;
import model.Vehicle;
import model.VehicleManager;
import model.VehicleStatus;
import model.VehicleType;
import view.VehicleFormatter;

import java.util.function.Function;

/**
 * Controller of the "Vehículos" screen (APO II, Entrega 3): register vehicles, look one up by ID, filter
 * the list by type and state, and put an available vehicle out of service (or back).
 * <p>
 * MVC: the model is {@link VehicleManager}; the view is the FXML plus {@link VehicleFormatter}; this
 * class reads the form, calls the model and shows the answer. Every error of the model is shown in the
 * message label and the application keeps running.
 * </p>
 * <p>
 * Concurrency: the simulation threads change the vehicles while this screen is open. The table is
 * refreshed every second by a {@link Timeline} on the JavaFX thread with a sorted copy that the model
 * builds inside its lock ({@code findVehicles}), so the screen never walks the hash table directly.
 * </p>
 */
public class VehicleController {

    private static final Duration REFRESH_EVERY = Duration.seconds(1);

    @FXML
    private TextField idField;
    @FXML
    private ComboBox<VehicleType> typeBox;
    @FXML
    private TextField xField;
    @FXML
    private TextField yField;
    @FXML
    private TextField searchField;
    @FXML
    private Label detailLabel;
    @FXML
    private ComboBox<VehicleType> typeFilter;
    @FXML
    private ComboBox<VehicleStatus> statusFilter;
    @FXML
    private TableView<Vehicle> vehicleTable;
    @FXML
    private TableColumn<Vehicle, String> idColumn;
    @FXML
    private TableColumn<Vehicle, String> typeColumn;
    @FXML
    private TableColumn<Vehicle, String> statusColumn;
    @FXML
    private TableColumn<Vehicle, String> positionColumn;
    @FXML
    private TableColumn<Vehicle, String> incidentColumn;
    @FXML
    private Label summaryLabel;
    @FXML
    private Label messageLabel;

    private VehicleManager vehicles = new VehicleManager();
    private Timeline autoRefresh;

    @FXML
    private void initialize() {
        typeBox.setItems(FXCollections.observableArrayList(VehicleType.values()));
        typeBox.getSelectionModel().selectFirst();
        showWithLabels(typeBox, VehicleFormatter::label);

        typeFilter.setItems(FXCollections.observableArrayList(VehicleType.values()));
        typeFilter.getItems().add(0, null);
        showWithLabels(typeFilter, VehicleFormatter::label);
        statusFilter.setItems(FXCollections.observableArrayList(VehicleStatus.values()));
        statusFilter.getItems().add(0, null);
        showWithLabels(statusFilter, VehicleFormatter::label);
        typeFilter.valueProperty().addListener((observable, oldValue, newValue) -> refresh());
        statusFilter.valueProperty().addListener((observable, oldValue, newValue) -> refresh());

        idColumn.setCellValueFactory(cell -> text(cell.getValue().getId()));
        typeColumn.setCellValueFactory(cell -> text(VehicleFormatter.label(cell.getValue().getType())));
        statusColumn.setCellValueFactory(cell -> text(VehicleFormatter.label(cell.getValue().getStatus())));
        positionColumn.setCellValueFactory(cell -> text(VehicleFormatter.position(cell.getValue().getPosition())));
        incidentColumn.setCellValueFactory(cell -> text(VehicleFormatter.incident(cell.getValue().getAssignedIncidentId())));
        vehicleTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                showDetail(selected);
            }
        });

        autoRefresh = new Timeline(new KeyFrame(REFRESH_EVERY, event -> refresh()));
        autoRefresh.setCycleCount(Animation.INDEFINITE);
        autoRefresh.play();
        refresh();
    }

    /** Uses the VehicleManager of the running simulation instead of the one of this screen. */
    public void setVehicleManager(VehicleManager vehicles) {
        if (vehicles != null) {
            this.vehicles = vehicles;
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
            Position location = new Position(parseCoordinate(xField, "x"), parseCoordinate(yField, "y"));
            String id = idField.getText() == null ? null : idField.getText().trim();
            Vehicle created = vehicles.registerVehicle(id, typeBox.getValue(), location);
            messageLabel.setText("Vehículo " + created.getId() + " registrado como disponible.");
            idField.clear();
            showDetail(created);
        } catch (InvalidVehicleException e) {
            messageLabel.setText(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onSearch() {
        try {
            String id = searchField.getText() == null ? null : searchField.getText().trim();
            showDetail(vehicles.findVehicleById(id));
            messageLabel.setText("");
        } catch (VehicleNotFoundException e) {
            detailLabel.setText("");
            messageLabel.setText(e.getMessage());
        }
    }

    /** Puts the selected vehicle out of service, or back to available if it already was out of service. */
    @FXML
    private void onToggleService() {
        Vehicle selected = vehicleTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Selecciona un vehículo de la tabla.");
            return;
        }
        VehicleStatus target = selected.getStatus() == VehicleStatus.OUT_OF_SERVICE
                ? VehicleStatus.AVAILABLE : VehicleStatus.OUT_OF_SERVICE;
        try {
            Vehicle changed = vehicles.changeVehicleStatus(selected.getId(), target, null);
            messageLabel.setText("Vehículo " + changed.getId() + " ahora está: "
                    + VehicleFormatter.label(changed.getStatus()) + ".");
            showDetail(changed);
        } catch (InvalidStatusTransitionException | VehicleNotFoundException e) {
            messageLabel.setText(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onClearFilters() {
        typeFilter.setValue(null);
        statusFilter.setValue(null);
    }

    /** Runs on the JavaFX thread: asks the model for a sorted copy and repaints the table and the summary. */
    private void refresh() {
        Vehicle selected = vehicleTable.getSelectionModel().getSelectedItem();
        vehicleTable.getItems().clear();
        for (Vehicle vehicle : vehicles.findVehicles(typeFilter.getValue(), statusFilter.getValue())) {
            vehicleTable.getItems().add(vehicle);
        }
        if (selected != null && vehicleTable.getItems().contains(selected)) {
            vehicleTable.getSelectionModel().select(selected);
        }
        StringBuilder summary = new StringBuilder("Total: ").append(vehicles.getAllVehicles().size());
        for (VehicleStatus status : VehicleStatus.values()) {
            summary.append("  |  ").append(VehicleFormatter.label(status)).append(": ")
                    .append(vehicles.countByStatus(status));
        }
        summaryLabel.setText(summary.toString());
    }

    private void showDetail(Vehicle vehicle) {
        detailLabel.setText(vehicle.getId() + " - " + VehicleFormatter.label(vehicle.getType())
                + "\nEstado: " + VehicleFormatter.label(vehicle.getStatus())
                + "\nUbicación: " + VehicleFormatter.position(vehicle.getPosition())
                + "\nIncidente: " + VehicleFormatter.incident(vehicle.getAssignedIncidentId()));
    }

    private static ReadOnlyStringWrapper text(String value) {
        return new ReadOnlyStringWrapper(value);
    }

    /** Shows the enum values of a combo box with their Spanish names (null is shown as "Todos"). */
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

    private static int parseCoordinate(TextField field, String name) throws InvalidVehicleException {
        String text = field.getText() == null ? "" : field.getText().trim();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new InvalidVehicleException("La coordenada " + name + " debe ser un número entero, pero es \""
                    + text + "\".");
        }
    }
}
