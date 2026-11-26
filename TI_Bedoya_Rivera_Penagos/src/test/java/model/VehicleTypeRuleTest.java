package model;

import controller.AppContext;
import exceptions.SGMMSException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-6 - Each incident is attended only by its own vehicle type: police patrol for robbery, fire truck for
 * fire and ambulance for accident.
 */
class VehicleTypeRuleTest {

    @AfterEach
    void clear() {
        AppContext.set(null);
    }

    @Test
    void eachIncidentHasExactlyOneVehicleType() {
        // Assert
        assertTrue(VehicleCompatibility.isCompatible(VehicleType.PATROL, IncidentType.ROBBERY));
        assertTrue(VehicleCompatibility.isCompatible(VehicleType.FIRE_TRUCK, IncidentType.FIRE));
        assertTrue(VehicleCompatibility.isCompatible(VehicleType.AMBULANCE, IncidentType.ACCIDENT));

        assertFalse(VehicleCompatibility.isCompatible(VehicleType.PATROL, IncidentType.ACCIDENT));
        assertFalse(VehicleCompatibility.isCompatible(VehicleType.PATROL, IncidentType.FIRE));
        assertFalse(VehicleCompatibility.isCompatible(VehicleType.AMBULANCE, IncidentType.ROBBERY));
        assertFalse(VehicleCompatibility.isCompatible(VehicleType.AMBULANCE, IncidentType.FIRE));
        assertFalse(VehicleCompatibility.isCompatible(VehicleType.FIRE_TRUCK, IncidentType.ACCIDENT));
        assertFalse(VehicleCompatibility.isCompatible(VehicleType.FIRE_TRUCK, IncidentType.ROBBERY));
    }

    @Test
    void assigningAPatrolToAnAccident_isRejected() {
        // Arrange
        AppContext.set(null);
        SimulationSystem system = AppContext.load();
        Incident accident = system.reportIncident(IncidentType.ACCIDENT, new Position(0, 0), Severity.HIGH, "Choque");

        // Act + Assert
        assertThrows(SGMMSException.class, () -> system.assign("PAT-01", accident.getId()));
        assertEquals(IncidentStatus.PENDING, accident.getStatus());
    }

    @Test
    void suggestionForAnAccident_isAlwaysAnAmbulance_evenIfAPatrolIsCloser() {
        // Arrange: PAT-01 is at (0,3), much closer to (0,2) than any ambulance
        AppContext.set(null);
        SimulationSystem system = AppContext.load();
        Incident accident = system.reportIncident(IncidentType.ACCIDENT, new Position(0, 2), Severity.HIGH, "Choque");

        // Act
        Vehicle suggested = system.getDispatchManager().suggestVehicle(accident.getId());

        // Assert
        assertEquals(VehicleType.AMBULANCE, suggested.getType());
    }
}
