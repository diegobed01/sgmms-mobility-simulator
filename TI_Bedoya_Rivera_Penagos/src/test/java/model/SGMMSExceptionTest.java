package exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-19 - Manage runtime errors: custom exceptions (SGMMSException and subclasses).
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - IncidentNotFoundException(String incidentId) and VehicleNotFoundException(String vehicleId)
 *    build their own message from the ID.
 *  - The other exceptions receive the message as a String.
 *  - SGMMSException is a CHECKED exception (extends Exception, not RuntimeException).
 */
class SGMMSExceptionTest {

    @Test
    void incidentNotFoundException_messageContainsTheId() {
        // Act
        IncidentNotFoundException ex = new IncidentNotFoundException("INC-999");

        // Assert
        assertTrue(ex.getMessage().contains("INC-999"));
    }

    @Test
    void domainExceptions_inheritFromSGMMSException() {
        // Act + Assert
        assertInstanceOf(SGMMSException.class, new VehicleNotFoundException("VEH-999"));
        assertInstanceOf(SGMMSException.class, new InvalidStateTransitionException("PENDING -> RESOLVED"));
        assertInstanceOf(SGMMSException.class, new InvalidMovementException("Movement outside the map"));
        assertInstanceOf(SGMMSException.class, new RouteNotFoundException("No route between the points"));
        assertInstanceOf(SGMMSException.class, new InvalidMapException("Disconnected map"));
        assertInstanceOf(SGMMSException.class, new PersistenceException("Could not write the file"));
    }

    @Test
    void sgmmsException_isACheckedDomainException() {
        // Arrange + Act
        Exception ex = new SGMMSException("error de dominio");

        // Assert: it is an Exception but not a RuntimeException (checked)
        assertTrue(ex instanceof Exception);
        assertFalse(ex instanceof RuntimeException);
    }
}
