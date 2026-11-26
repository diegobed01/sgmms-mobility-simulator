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
 *  - SGMMSException is the UNCHECKED base of every domain exception (extends RuntimeException), so
 *    the screens can catch any error of the system with one catch and the model does not force
 *    every caller to declare it.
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
    void sgmmsException_isTheUncheckedBaseOfTheDomain() {
        // Arrange + Act
        Exception ex = new SGMMSException("error de dominio");

        // Assert: it is a RuntimeException (unchecked) and keeps its message
        assertTrue(ex instanceof RuntimeException);
        assertEquals("error de dominio", ex.getMessage());
    }

    @Test
    void sgmmsException_keepsTheCause() {
        // Arrange
        IllegalStateException cause = new IllegalStateException("disco lleno");

        // Act
        SGMMSException ex = new SGMMSException("No se pudo guardar", cause);

        // Assert
        assertSame(cause, ex.getCause());
    }

    @Test
    void oneCatchOfSGMMSException_catchesAnyDomainError() {
        // Arrange
        Runnable failingAction = () -> {
            throw new VehicleNotFoundException("PAT-99");
        };

        // Act
        String message = null;
        try {
            failingAction.run();
        } catch (SGMMSException e) {
            message = e.getMessage();
        }

        // Assert
        assertNotNull(message);
        assertTrue(message.contains("PAT-99"));
    }
}
