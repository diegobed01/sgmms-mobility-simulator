package controller;

import model.Incident;
import model.IncidentType;
import model.Indicators;
import model.Position;
import model.Severity;
import model.SimulationSystem;
import model.Vehicle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration: every screen receives the same simulation, so what one window does is seen by the others
 * (tree, statistics, map and indicators read the same managers).
 */
class SharedSimulationTest {

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    @Test
    void incidentRegisteredInOneScreen_isSeenByTheManagersOfTheOthers() {
        // Arrange: the incidents screen and the tree/statistics screens get the system from AppContext
        SimulationSystem incidentsScreen = AppContext.load();
        SimulationSystem treeScreen = AppContext.get();

        // Act
        Incident fire = incidentsScreen.reportIncident(IncidentType.FIRE, new Position(3, 0), Severity.HIGH, "Incendio");

        // Assert
        assertSame(fire, treeScreen.getIncidentManager().findIncidentById(fire.getId()));
        assertEquals(1, treeScreen.getIncidentManager().getActiveIncidentCount());
    }

    @Test
    void indicators_countTheIncidentsAndVehiclesOfTheSharedSimulation() {
        // Arrange
        SimulationSystem system = AppContext.load();
        system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.LOW, "Robo");
        system.reportIncident(IncidentType.FIRE, new Position(3, 0), Severity.HIGH, "Incendio");

        // Act
        Indicators indicators = system.refreshIndicators();

        // Assert
        assertEquals(2, indicators.getTotalIncidents());
        assertEquals(6, indicators.getAvailableVehicles());
    }

    @Test
    void assignedVehicle_movesAlongItsRouteWhenTheSimulationAdvances() {
        // Arrange
        SimulationSystem system = AppContext.load();
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.HIGH, "Robo");
        Vehicle patrol = new DispatchActions(system).suggest(robbery.getId());
        Position start = patrol.getPosition();
        system.assign(patrol.getId(), robbery.getId());

        // Act
        system.tick();

        // Assert
        assertNotEquals(start, patrol.getPosition());
    }
}
