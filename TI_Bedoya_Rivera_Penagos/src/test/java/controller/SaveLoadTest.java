package controller;

import exceptions.PersistenceException;
import model.Incident;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationSystem;
import model.Vehicle;
import model.VehicleStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-16 - Save the shared simulation with serialization and continue it later: incidents, vehicles,
 * clock, score and IDs come back as they were.
 */
class SaveLoadTest {

    @TempDir
    File folder;

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    private String file() {
        return new File(folder, "simulacion.ser").getAbsolutePath();
    }

    @Test
    void saveAndLoad_recoversIncidentsVehiclesClockAndScore() {
        // Arrange: one incident resolved (points), one assigned (vehicle en route) and one pending
        SimulationSystem system = AppContext.load();
        DispatchActions actions = new DispatchActions(system);
        Incident resolved = system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.HIGH, "Robo");
        actions.assign(actions.suggest(resolved.getId()).getId(), resolved.getId());
        actions.startAttention(resolved.getId());
        system.tick();
        int score = actions.resolve(resolved.getId()).getUpdatedScore();
        Incident assigned = system.reportIncident(IncidentType.FIRE, new Position(3, 0), Severity.MEDIUM, "Incendio");
        String fireTruck = actions.suggest(assigned.getId()).getId();
        actions.assign(fireTruck, assigned.getId());
        Incident pending = system.reportIncident(IncidentType.ACCIDENT, new Position(9, 7), Severity.LOW, "Choque");
        int second = system.getClock().getSeconds();

        // Act
        AppContext.save(file());
        SimulationSystem recovered = AppContext.loadSaved(file());

        // Assert
        assertNotSame(system, recovered);
        assertSame(recovered, AppContext.get());
        assertEquals(score, recovered.getOperator().getScore());
        assertEquals(second, recovered.getClock().getSeconds());
        assertEquals(2, recovered.getIncidentManager().getActiveIncidentCount());
        assertEquals(fireTruck, recovered.getIncidentManager().findIncidentById(assigned.getId()).getAssignedVehicleId());
        assertEquals(IncidentStatus.PENDING, recovered.getIncidentManager().findIncidentById(pending.getId()).getStatus());
        Vehicle truck = recovered.getVehicleManager().findVehicleById(fireTruck);
        assertEquals(VehicleStatus.EN_ROUTE, truck.getStatus());
        assertEquals(6, recovered.getVehicleManager().getAllVehicles().size());
    }

    @Test
    void loadedSimulation_continuesTheIdsWithoutRepeating() {
        // Arrange
        SimulationSystem system = AppContext.load();
        system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.LOW, "Robo 1");
        Incident second = system.reportIncident(IncidentType.ROBBERY, new Position(4, 3), Severity.LOW, "Robo 2");
        AppContext.save(file());

        // Act
        SimulationSystem recovered = AppContext.loadSaved(file());
        Incident next = recovered.reportIncident(IncidentType.FIRE, new Position(3, 0), Severity.HIGH, "Nuevo");

        // Assert
        assertNotEquals(second.getId(), next.getId());
        assertEquals("INC-3", next.getId());
    }

    @Test
    void loadedSimulation_vehicleEnRouteKeepsMovingToItsIncident() {
        // Arrange
        SimulationSystem system = AppContext.load();
        Incident robbery = system.reportIncident(IncidentType.ROBBERY, new Position(3, 3), Severity.HIGH, "Robo");
        DispatchActions actions = new DispatchActions(system);
        actions.assign(actions.suggest(robbery.getId()).getId(), robbery.getId());
        AppContext.save(file());
        SimulationSystem recovered = AppContext.loadSaved(file());
        Incident restored = recovered.getIncidentManager().findIncidentById(robbery.getId());

        // Act
        for (int s = 0; s < 60 && restored.getStatus() == IncidentStatus.PENDING; s++) {
            recovered.tick();
        }

        // Assert
        assertEquals(IncidentStatus.IN_PROGRESS, restored.getStatus());
    }

    @Test
    void loadSaved_missingFile_keepsTheCurrentSimulation() {
        // Arrange
        SimulationSystem current = AppContext.load();

        // Act
        Exception e = assertThrows(PersistenceException.class,
                () -> AppContext.loadSaved(new File(folder, "no-existe.ser").getAbsolutePath()));

        // Assert
        assertTrue(e.getMessage().contains("no-existe.ser"));
        assertSame(current, AppContext.get());
    }

    @Test
    void save_withoutSimulation_explainsTheProblem() {
        // Act + Assert
        assertThrows(PersistenceException.class, () -> AppContext.save(file()));
    }
}
