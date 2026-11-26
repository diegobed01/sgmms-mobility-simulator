package view;

import model.Incident;
import model.IncidentType;
import model.Indicators;
import model.Position;
import model.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Monitoring Center - texts of the indicator bar and of the list by priority.
 * Methods under test: MonitoringFormatter.values / level / priorityLine
 */
class MonitoringFormatterTest {

    @Test
    void values_indicators_followTheOrderOfTheNames() {
        // Arrange
        Indicators indicators = new Indicators(6, 1, 3, 2, 4, 120);

        // Act
        String[] values = MonitoringFormatter.values(indicators);

        // Assert
        assertEquals(MonitoringFormatter.NAMES.length, values.length);
        assertArrayEquals(new String[]{"6", "1", "3", "2", "4", "120"}, values);
    }

    @Test
    void level_dependsOnActiveIncidents() {
        // Act + Assert: limits 4/5 and 9/10
        assertEquals("Normal", MonitoringFormatter.level(new Indicators(4, 0, 0, 0, 0, 0)));
        assertEquals("Alerta", MonitoringFormatter.level(new Indicators(5, 0, 0, 0, 0, 0)));
        assertEquals("Alerta", MonitoringFormatter.level(new Indicators(9, 0, 0, 0, 0, 0)));
        assertEquals("Crítico", MonitoringFormatter.level(new Indicators(10, 0, 0, 0, 0, 0)));
    }

    @Test
    void priorityLine_incident_isWrittenInSpanish() {
        // Arrange
        Incident incident = new Incident("INC-4", IncidentType.FIRE, new Position(3, 0), Severity.HIGH,
                "Incendio", 0, LocalDateTime.now());

        // Act
        String line = MonitoringFormatter.priorityLine(incident);

        // Assert
        assertEquals("INC-4  |  Incendio  |  gravedad Alta  |  Pendiente  |  (3,0)", line);
    }

    @Test
    void missingData_isRejected() {
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> MonitoringFormatter.values(null));
        assertThrows(IllegalArgumentException.class, () -> MonitoringFormatter.level(null));
        assertThrows(IllegalArgumentException.class, () -> MonitoringFormatter.priorityLine(null));
    }
}
