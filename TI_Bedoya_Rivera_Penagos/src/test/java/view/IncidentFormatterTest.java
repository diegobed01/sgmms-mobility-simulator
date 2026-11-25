package view;

import model.Incident;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Incidentes" screen - texts in Spanish.
 * Methods under test: IncidentFormatter.label(...) / position / vehicle / detail
 */
class IncidentFormatterTest {

    @Test
    void labels_everyValue_hasADifferentSpanishName() {
        // Assert: no two values of the same enum share a name
        assertEquals(IncidentType.values().length, distinct(IncidentType.values()));
        assertEquals("Incendio", IncidentFormatter.label(IncidentType.FIRE));
        assertEquals("Alta", IncidentFormatter.label(Severity.HIGH));
        assertEquals("En proceso", IncidentFormatter.label(IncidentStatus.IN_PROGRESS));
        assertEquals("Sin cambio", IncidentFormatter.label((IncidentStatus) null));
    }

    @Test
    void vehicleAndPosition_missingValues_haveReadableText() {
        // Act + Assert
        assertEquals("Sin asignar", IncidentFormatter.vehicle(null));
        assertEquals("AMB-01", IncidentFormatter.vehicle("AMB-01"));
        assertEquals("(3, 4)", IncidentFormatter.position(new Position(3, 4)));
        assertEquals("-", IncidentFormatter.position(null));
    }

    @Test
    void detail_newIncident_showsItsDataInSpanish() {
        // Arrange
        Incident incident = new Incident("INC-7", IncidentType.ROBBERY, new Position(2, 0), Severity.LOW,
                "Robo en la tienda", 12, LocalDateTime.now());

        // Act
        String text = IncidentFormatter.detail(incident);

        // Assert
        assertTrue(text.startsWith("INC-7 - Robo"));
        assertTrue(text.contains("Gravedad: Baja"));
        assertTrue(text.contains("Estado: Pendiente"));
        assertTrue(text.contains("Vehículo: Sin asignar"));
        assertTrue(text.contains("segundo 12"));
        assertTrue(text.endsWith("Robo en la tienda"));
        assertThrows(IllegalArgumentException.class, () -> IncidentFormatter.detail(null));
    }

    private static int distinct(IncidentType[] types) {
        int count = 0;
        for (int i = 0; i < types.length; i++) {
            boolean repeated = false;
            for (int j = 0; j < i; j++) {
                repeated |= IncidentFormatter.label(types[i]).equals(IncidentFormatter.label(types[j]));
            }
            if (!repeated) {
                count++;
            }
        }
        return count;
    }
}
