package view;

import model.Scenario;
import model.ScenarioManager;
import exceptions.NavigationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Escenarios" screen - what each scenario shows and how the navigation reacts.
 * Methods under test: ScenarioCatalog.title / description / fxml, ScenarioManager.navigateTo with a loader
 * that behaves like FxScenarioLoader (it fails when the FXML does not exist).
 */
class ScenarioCatalogTest {

    @Test
    void everyScenario_hasItsOwnTitleAndDescription() {
        Scenario[] scenarios = Scenario.values();

        for (int i = 0; i < scenarios.length; i++) {
            assertFalse(ScenarioCatalog.description(scenarios[i]).isBlank());
            for (int j = i + 1; j < scenarios.length; j++) {
                assertNotEquals(ScenarioCatalog.title(scenarios[i]), ScenarioCatalog.title(scenarios[j]));
            }
        }
    }

    @Test
    void fxml_trafficMap_pointsToAnExistingView() {
        // Act
        String path = ScenarioCatalog.fxml(Scenario.TRAFFIC_MAP);

        // Assert
        assertEquals("/fxml/map-view.fxml", path);
        assertNotNull(ScenarioCatalog.class.getResource(path));
        assertNull(ScenarioCatalog.fxml(Scenario.MONITORING_CENTER), "El Centro de Monitoreo lo arma la pantalla");
    }

    @Test
    void nullScenario_isRejected() {
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> ScenarioCatalog.title(null));
        assertThrows(IllegalArgumentException.class, () -> ScenarioCatalog.fxml(null));
    }

    @Test
    void navigateTo_missingView_keepsCurrentScenarioAndExplainsWhy() {
        // Arrange: a loader that, like FxScenarioLoader, fails when the FXML is not in the resources
        ScenarioManager manager = new ScenarioManager(scenario -> {
            String path = ScenarioCatalog.fxml(scenario);
            if (path != null && !path.equals("/fxml/map-view.fxml")) {
                throw new IllegalStateException("no existe la vista " + path);
            }
        });
        manager.navigateTo(Scenario.TRAFFIC_MAP);

        // Act
        NavigationException error = assertThrows(NavigationException.class,
                () -> manager.navigateTo(Scenario.INCIDENT_PANEL));

        // Assert
        assertEquals(Scenario.TRAFFIC_MAP, manager.getCurrentScenario());
        assertTrue(error.getMessage().contains("no existe la vista /fxml/incident-view.fxml"));
    }
}
