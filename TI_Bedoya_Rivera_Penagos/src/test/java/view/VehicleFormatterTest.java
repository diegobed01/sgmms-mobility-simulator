package view;

import model.Position;
import model.VehicleStatus;
import model.VehicleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - VehicleFormatter: textos de la pantalla "Vehículos".
 * La tabla en sí necesita una ventana JavaFX y se revisa ejecutando la aplicación.
 */
class VehicleFormatterTest {

    @Test
    void label_everyType_hasASpanishNameAndNullMeansAll() {
        // Act + Assert
        assertEquals("Patrulla", VehicleFormatter.label(VehicleType.PATROL));
        assertEquals("Ambulancia", VehicleFormatter.label(VehicleType.AMBULANCE));
        assertEquals("Camión de bomberos", VehicleFormatter.label(VehicleType.FIRE_TRUCK));
        assertEquals(VehicleFormatter.ALL, VehicleFormatter.label((VehicleType) null));
    }

    @Test
    void label_everyStatus_isDifferent() {
        // Arrange
        VehicleStatus[] statuses = VehicleStatus.values();

        // Act + Assert
        for (int i = 0; i < statuses.length; i++) {
            for (int j = i + 1; j < statuses.length; j++) {
                assertNotEquals(VehicleFormatter.label(statuses[i]), VehicleFormatter.label(statuses[j]));
            }
        }
        assertEquals(VehicleFormatter.ALL, VehicleFormatter.label((VehicleStatus) null));
    }

    @Test
    void position_andIncident_haveReadableTexts() {
        // Act + Assert
        assertEquals("(3, 4)", VehicleFormatter.position(new Position(3, 4)));
        assertEquals("-", VehicleFormatter.position(null));
        assertEquals("Ninguno", VehicleFormatter.incident(null));
        assertEquals("INC-7", VehicleFormatter.incident("INC-7"));
    }
}
