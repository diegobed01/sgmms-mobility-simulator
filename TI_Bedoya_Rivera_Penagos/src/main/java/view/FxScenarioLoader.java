package view;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import model.Scenario;
import model.ScenarioLoader;

import java.lang.reflect.Method;
import java.net.URL;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * JavaFX implementation of {@link ScenarioLoader} (RF-1): it puts the content of a scenario inside the
 * central area of the scenario screen. The model ({@link model.ScenarioManager}) only knows the interface,
 * so it is tested with a fake loader and works the same with this real one (polymorphism).
 * <ul>
 *   <li>Scenarios with an FXML ({@link ScenarioCatalog#fxml}) are loaded with {@link FXMLLoader}; the new
 *   controller is passed to {@code onController} so the screen can share its managers with it.</li>
 *   <li>The Monitoring Center is built by the screen ({@code monitoringContent}).</li>
 *   <li>Before replacing a scenario, the previous controller is stopped if it has a {@code stop()} method
 *   (screens with a refresh timer), so no timer keeps running in the background.</li>
 *   <li>If the FXML is missing or broken an exception is thrown and the previous content stays, so the
 *   manager keeps the current scenario.</li>
 * </ul>
 */
public class FxScenarioLoader implements ScenarioLoader {

    private final StackPane host;
    private final Supplier<Node> monitoringContent;
    private final Consumer<Object> onController;
    private Object currentController;

    /**
     * @throws IllegalArgumentException if the host or the monitoring content is null
     */
    public FxScenarioLoader(StackPane host, Supplier<Node> monitoringContent, Consumer<Object> onController) {
        if (host == null || monitoringContent == null) {
            throw new IllegalArgumentException("El contenedor y el contenido del Centro de Monitoreo son obligatorios.");
        }
        this.host = host;
        this.monitoringContent = monitoringContent;
        this.onController = onController;
    }

    @Override
    public void load(Scenario scenario) throws Exception {
        loadView(ScenarioCatalog.fxml(scenario));
    }

    /**
     * Puts any screen inside the central area (the three scenarios and the extra tools of the menu:
     * vehicles, statistics and incident tree), so the operator works in a single window.
     *
     * @param path FXML resource, or null for the Monitoring Center
     * @throws Exception if the FXML is missing or broken; the previous content stays
     */
    public void loadView(String path) throws Exception {
        Node content;
        Object controller = null;
        if (path == null) {
            content = monitoringContent.get();
        } else {
            URL resource = FxScenarioLoader.class.getResource(path);
            if (resource == null) {
                throw new IllegalStateException("no existe la vista " + path);
            }
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            content = root;
            controller = loader.getController();
        }
        stopCurrent();
        host.getChildren().setAll(content);
        currentController = controller;
        if (controller != null && onController != null) {
            onController.accept(controller);
        }
    }

    /** Stops the controller of the scenario on screen, if it has a public stop() method. */
    public void stopCurrent() {
        if (currentController == null) {
            return;
        }
        try {
            Method stop = currentController.getClass().getMethod("stop");
            stop.invoke(currentController);
        } catch (ReflectiveOperationException e) {
            // the screen has no timer to stop
        }
        currentController = null;
    }
}
