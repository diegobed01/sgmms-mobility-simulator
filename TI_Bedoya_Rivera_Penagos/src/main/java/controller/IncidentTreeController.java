package controller;

import exceptions.EmptyStructureException;
import exceptions.InvalidIncidentException;
import javafx.animation.KeyFrame;
import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import model.Incident;
import model.IncidentManager;
import model.IncidentType;
import model.Position;
import model.Severity;
import view.TreeRenderer;

/**
 * Controller of the "Árbol binario" screen (APO II, Entrega 3). It shows the BST where the active
 * incidents are ordered by priority and lets the operator register new incidents to see how the tree
 * grows.
 * <p>
 * MVC: the model is {@link IncidentManager}, the view is the FXML plus {@link TreeRenderer}; this class
 * only reads the form, calls the model and asks the renderer to repaint.
 * </p>
 * <p>
 * Concurrency: the simulation threads change the tree while this screen is open, so it never reads the
 * tree directly. Every second a {@link Timeline} (which runs on the JavaFX thread) asks the model for a
 * copy of the layout; that copy is taken inside the {@code synchronized} methods of IncidentManager.
 * </p>
 */
public class IncidentTreeController {

    private static final Duration REFRESH_EVERY = Duration.seconds(1);

    @FXML
    private Pane canvasHolder;

    @FXML
    private Canvas treeCanvas;

    @FXML
    private ComboBox<IncidentType> typeBox;

    @FXML
    private ComboBox<Severity> severityBox;

    @FXML
    private TextField descriptionField;

    @FXML
    private TextField xField;

    @FXML
    private TextField yField;

    @FXML
    private Label highestPriorityLabel;

    @FXML
    private Label treeInfoLabel;

    @FXML
    private Label messageLabel;

    private final TreeRenderer renderer = new TreeRenderer();
    private IncidentManager incidents = new IncidentManager();
    private Timeline autoRefresh;

    @FXML
    private void initialize() {
        typeBox.setItems(FXCollections.observableArrayList(IncidentType.values()));
        severityBox.setItems(FXCollections.observableArrayList(Severity.values()));
        typeBox.getSelectionModel().selectFirst();
        severityBox.getSelectionModel().select(Severity.MEDIUM);

        treeCanvas.widthProperty().bind(canvasHolder.widthProperty());
        treeCanvas.heightProperty().bind(canvasHolder.heightProperty());
        treeCanvas.widthProperty().addListener((observable, oldValue, newValue) -> refresh());
        treeCanvas.heightProperty().addListener((observable, oldValue, newValue) -> refresh());

        autoRefresh = new Timeline(new KeyFrame(REFRESH_EVERY, event -> refresh()));
        autoRefresh.setCycleCount(Animation.INDEFINITE);
        autoRefresh.play();
        refresh();
    }

    /**
     * Uses the same IncidentManager as the rest of the application, so the tree shows the incidents of
     * the running simulation instead of the ones of this screen.
     */
    public void setIncidentManager(IncidentManager incidents) {
        if (incidents != null) {
            this.incidents = incidents;
            refresh();
        }
    }

    /** Stops the automatic refresh; the window that holds this screen calls it when it closes. */
    public void stop() {
        if (autoRefresh != null) {
            autoRefresh.stop();
        }
    }

    @FXML
    private void onRegister() {
        try {
            Position location = new Position(parseCoordinate(xField, "x"), parseCoordinate(yField, "y"));
            Incident created = incidents.registerIncident(typeBox.getValue(), location,
                    severityBox.getValue(), descriptionField.getText());
            messageLabel.setText("Incidente " + created.getId() + " registrado e insertado en el árbol.");
            descriptionField.clear();
        } catch (InvalidIncidentException e) {
            messageLabel.setText(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onRefresh() {
        refresh();
        messageLabel.setText("");
    }

    /** Asks the model for a copy of the tree and repaints the canvas and the labels. */
    private void refresh() {
        renderer.draw(treeCanvas.getGraphicsContext2D(), treeCanvas.getWidth(), treeCanvas.getHeight(),
                incidents.getPriorityTreeLayout(), incidents.getPriorityTreeHeight());
        treeInfoLabel.setText("Nodos: " + incidents.getActiveIncidentCount()
                + " | Altura: " + incidents.getPriorityTreeHeight());
        try {
            Incident top = incidents.getHighestPriorityIncident();
            highestPriorityLabel.setText("Mayor prioridad: " + top.getId() + " (" + top.getType()
                    + ", " + top.getSeverity() + ", " + top.getLocation() + ")");
        } catch (EmptyStructureException e) {
            highestPriorityLabel.setText("Mayor prioridad: no hay incidentes activos");
        }
    }

    private static int parseCoordinate(TextField field, String name) throws InvalidIncidentException {
        String text = field.getText() == null ? "" : field.getText().trim();
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new InvalidIncidentException("La coordenada " + name + " debe ser un número entero, pero es \""
                    + text + "\".");
        }
    }
}
