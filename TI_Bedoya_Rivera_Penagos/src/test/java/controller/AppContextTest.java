package controller;

import model.SimulationSystem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-15 - The shared simulation (AppContext) is loaded from the JSON files of the resources and every
 * screen receives the same object.
 */
class AppContextTest {

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    @Test
    void resource_pointsToAnExistingFile() {
        // Act
        String path = AppContext.resource("map.json");

        // Assert
        assertTrue(new File(path).isFile());
    }

    @Test
    void resource_missingFile_throwsWithClearMessage() {
        // Act
        Exception e = assertThrows(exceptions.InvalidConfigurationException.class,
                () -> AppContext.resource("no-existe.json"));

        // Assert
        assertTrue(e.getMessage().contains("no-existe.json"));
    }

    @Test
    void load_readsTheVehiclesOfTheJsonFile() {
        // Act
        SimulationSystem system = AppContext.load();

        // Assert: vehicles.json has 6 vehicles and map.json is 10 x 8
        assertEquals(6, system.getVehicleManager().getAllVehicles().size());
        assertEquals(10, system.getMap().getWidth());
        assertEquals(8, system.getMap().getHeight());
        assertNull(AppContext.getLoadError());
    }

    @Test
    void load_twice_returnsTheSameSimulation() {
        // Arrange
        SimulationSystem first = AppContext.load();

        // Act
        SimulationSystem second = AppContext.load();

        // Assert
        assertSame(first, second);
        assertSame(first, AppContext.get());
    }

    @Test
    void get_beforeLoading_isNull() {
        // Assert
        assertNull(AppContext.get());
    }
}
