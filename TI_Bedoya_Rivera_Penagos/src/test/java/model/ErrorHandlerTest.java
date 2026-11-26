package model;

import exceptions.InvalidIncidentException;
import exceptions.VehicleNotAvailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-19 - Manage runtime errors: ErrorHandler.getUserMessage(Exception).
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new ErrorHandler() and a public constant ErrorHandler.GENERAL_ERROR_MESSAGE with the general message.
 *  - VehicleNotAvailableException(String vehicleId) is a domain exception that mentions the vehicle ID.
 */
class ErrorHandlerTest {

    private ErrorHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ErrorHandler();
    }

    @Test
    void getUserMessage_expectedError_isClearAndMentionsTheCause() {
        // Arrange
        Exception ex = new VehicleNotAvailableException("VEH-1");

        // Act
        String message = handler.getUserMessage(ex);

        // Assert
        assertNotNull(message);
        assertFalse(message.trim().isEmpty());
        assertTrue(message.contains("VEH-1"));
        assertFalse(message.contains("Exception"));
        assertFalse(message.contains("VehicleNotAvailable"));
    }

    @Test
    void getUserMessage_unexpectedError_returnsGeneralMessage() {
        // Arrange
        Exception ex = new NullPointerException();

        // Act
        String message = handler.getUserMessage(ex);

        // Assert
        assertEquals(ErrorHandler.GENERAL_ERROR_MESSAGE, message);
        assertFalse(message.contains("NullPointerException"));
    }

    @Test
    void getUserMessage_nullException_returnsGeneralMessageWithoutThrowing() {
        // Act
        String message = null;
        try {
            message = handler.getUserMessage(null);
        } catch (RuntimeException ex) {
            fail("getUserMessage(null) must not throw");
        }

        // Assert
        assertEquals(ErrorHandler.GENERAL_ERROR_MESSAGE, message);
    }

    @Test
    void getUserMessage_otherDomainError_returnsItsOwnMessage() {
        // Arrange
        Exception ex = new InvalidIncidentException("La descripción del incidente no puede estar vacía.");

        // Act
        String message = handler.getUserMessage(ex);

        // Assert
        assertEquals("La descripción del incidente no puede estar vacía.", message);
        assertTrue(handler.isExpected(ex));
    }

    @Test
    void getUserMessage_domainErrorWithoutMessage_returnsGeneralMessage() {
        // Arrange
        Exception ex = new InvalidIncidentException(null);

        // Act
        String message = handler.getUserMessage(ex);

        // Assert
        assertEquals(ErrorHandler.GENERAL_ERROR_MESSAGE, message);
    }

    @Test
    void isExpected_javaException_isFalse() {
        // Act + Assert
        assertFalse(handler.isExpected(new IllegalStateException("estado")));
        assertFalse(handler.isExpected(null));
    }
}
