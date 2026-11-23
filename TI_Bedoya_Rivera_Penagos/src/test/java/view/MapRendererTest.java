package view;

import javafx.scene.paint.Color;
import model.CellType;
import model.IncidentType;
import model.Severity;
import model.VehicleStatus;
import model.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-2 - MapRenderer.colorOf: each kind of cell has its own colour on the map.
 * The drawing itself needs a JavaFX window and is checked by running the application.
 */
class MapRendererTest {

    @Test
    void colorOf_everyCellType_hasADifferentColour() {
        CellType[] types = CellType.values();

        for (int i = 0; i < types.length; i++) {
            assertNotNull(MapRenderer.colorOf(types[i]));
            for (int j = i + 1; j < types.length; j++) {
                assertNotEquals(MapRenderer.colorOf(types[i]), MapRenderer.colorOf(types[j]),
                        types[i] + " y " + types[j] + " deben distinguirse en el mapa");
            }
        }
    }

    @Test
    void colorOf_obstacle_isTheDarkestCell() {
        Color obstacle = MapRenderer.colorOf(CellType.OBSTACLE);

        for (CellType type : CellType.values()) {
            if (type != CellType.OBSTACLE) {
                assertTrue(obstacle.getBrightness() < MapRenderer.colorOf(type).getBrightness());
            }
        }
    }

    @Test
    void colorOf_nullType_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.colorOf(null));
    }

    // ---------- RF-2 / RF-12: vehicle and incident layers ----------

    @Test
    void vehicleColor_everyType_hasADifferentColour() {
        VehicleType[] types = VehicleType.values();

        for (int i = 0; i < types.length; i++) {
            for (int j = i + 1; j < types.length; j++) {
                assertNotEquals(MapRenderer.vehicleColor(types[i], VehicleStatus.AVAILABLE),
                        MapRenderer.vehicleColor(types[j], VehicleStatus.AVAILABLE));
            }
        }
    }

    @Test
    void vehicleColor_outOfService_isGreyWhateverTheType() {
        Color grey = MapRenderer.vehicleColor(VehicleType.PATROL, VehicleStatus.OUT_OF_SERVICE);

        for (VehicleType type : VehicleType.values()) {
            assertEquals(grey, MapRenderer.vehicleColor(type, VehicleStatus.OUT_OF_SERVICE));
            assertNotEquals(grey, MapRenderer.vehicleColor(type, VehicleStatus.AVAILABLE));
        }
    }

    @Test
    void vehicleBorderColor_everyStatus_hasADifferentColour() {
        VehicleStatus[] statuses = VehicleStatus.values();

        for (int i = 0; i < statuses.length; i++) {
            for (int j = i + 1; j < statuses.length; j++) {
                assertNotEquals(MapRenderer.vehicleBorderColor(statuses[i]), MapRenderer.vehicleBorderColor(statuses[j]),
                        statuses[i] + " y " + statuses[j] + " deben distinguirse en el mapa");
            }
        }
    }

    @Test
    void vehicleLetter_everyType_hasADifferentLetter() {
        assertEquals("P", MapRenderer.vehicleLetter(VehicleType.PATROL));
        assertEquals("A", MapRenderer.vehicleLetter(VehicleType.AMBULANCE));
        assertEquals("B", MapRenderer.vehicleLetter(VehicleType.FIRE_TRUCK));
    }

    @Test
    void incidentColor_everyType_hasADifferentColour() {
        IncidentType[] types = IncidentType.values();

        for (int i = 0; i < types.length; i++) {
            assertNotNull(MapRenderer.incidentColor(types[i]));
            for (int j = i + 1; j < types.length; j++) {
                assertNotEquals(MapRenderer.incidentColor(types[i]), MapRenderer.incidentColor(types[j]));
            }
        }
    }

    @Test
    void incidentLetter_everyType_hasADifferentLetter() {
        assertEquals("A", MapRenderer.incidentLetter(IncidentType.ACCIDENT));
        assertEquals("R", MapRenderer.incidentLetter(IncidentType.ROBBERY));
        assertEquals("F", MapRenderer.incidentLetter(IncidentType.FIRE));
    }

    @Test
    void incidentScale_moreSeriousIncident_isBiggerAndFitsInTheCell() {
        double low = MapRenderer.incidentScale(Severity.LOW);
        double medium = MapRenderer.incidentScale(Severity.MEDIUM);
        double high = MapRenderer.incidentScale(Severity.HIGH);

        assertTrue(low > 0 && low < medium && medium < high && high <= 1.0);
    }

    @Test
    void layerHelpers_nullArguments_areRejected() {
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.vehicleColor(null, VehicleStatus.AVAILABLE));
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.vehicleColor(VehicleType.PATROL, null));
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.vehicleBorderColor(null));
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.vehicleLetter(null));
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.incidentColor(null));
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.incidentLetter(null));
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.incidentScale(null));
    }
}
