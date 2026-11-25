package controller;

import exceptions.InvalidIncidentException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Incidentes" screen - reading the text fields.
 * Methods under test: IncidentForm.coordinate / resolutionTime / optionalId / requiredId
 */
class IncidentFormTest {

    @Test
    void coordinate_numberWithSpaces_isRead() {
        // Act
        int x = IncidentForm.coordinate("  7 ", "x");

        // Assert
        assertEquals(7, x);
    }

    @Test
    void coordinate_textOrEmpty_throwsClearMessage() {
        // Act
        InvalidIncidentException notNumber =
                assertThrows(InvalidIncidentException.class, () -> IncidentForm.coordinate("abc", "y"));
        InvalidIncidentException empty =
                assertThrows(InvalidIncidentException.class, () -> IncidentForm.coordinate(" ", "x"));

        // Assert
        assertTrue(notNumber.getMessage().contains("\"abc\""));
        assertTrue(notNumber.getMessage().contains("coordenada y"));
        assertTrue(empty.getMessage().contains("coordenada x"));
    }

    @Test
    void coordinate_negative_isRejected() {
        // Act + Assert
        assertThrows(InvalidIncidentException.class, () -> IncidentForm.coordinate("-1", "x"));
    }

    @Test
    void resolutionTime_emptyField_meansNotGiven() {
        // Act + Assert
        assertNull(IncidentForm.resolutionTime(""));
        assertNull(IncidentForm.resolutionTime(null));
        assertEquals(45, IncidentForm.resolutionTime("45"));
    }

    @Test
    void resolutionTime_invalidValues_areRejected() {
        // Act + Assert
        assertThrows(InvalidIncidentException.class, () -> IncidentForm.resolutionTime("1.5"));
        assertThrows(InvalidIncidentException.class, () -> IncidentForm.resolutionTime("-3"));
    }

    @Test
    void ids_areTrimmedAndUpperCase() {
        // Act + Assert
        assertEquals("INC-3", IncidentForm.requiredId("  inc-3 ", "incidente"));
        assertEquals("PAT-01", IncidentForm.optionalId("pat-01"));
        assertNull(IncidentForm.optionalId("   "));
        assertThrows(InvalidIncidentException.class, () -> IncidentForm.requiredId("", "incidente"));
    }
}
