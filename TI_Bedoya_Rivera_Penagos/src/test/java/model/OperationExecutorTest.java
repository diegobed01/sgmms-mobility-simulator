package model;

import exceptions.InvalidMovementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-19 - Manage runtime errors: OperationExecutor.execute(String operationName, Operation operation).
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - Operation is a functional interface: void run() throws Exception.
 *  - execute(...) returns an OperationResult with isSuccess() and getMessage(); it never propagates exceptions.
 *  - new OperationExecutor(); the general message is ErrorHandler.GENERAL_ERROR_MESSAGE.
 *  - new IncidentManager(), new VehicleManager(CityMap), new DispatchManager(IncidentManager, VehicleManager);
 *    registerVehicle(String, VehicleType, Position) and registerIncident(IncidentType, Position, Severity, String)
 *    return the created object; assignVehicle(String vehicleId, String incidentId, boolean confirmed).
 */
class OperationExecutorTest {

    private OperationExecutor executor;
    private IncidentManager incidentManager;
    private VehicleManager vehicleManager;
    private DispatchManager dispatchManager;

    /** 5x5 map without obstacles, empty managers. */
    @BeforeEach
    void setUp() {
        CityMap map = new CityMap(new int[][]{
                {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}, {0, 0, 0, 0, 0}});
        incidentManager = new IncidentManager();
        vehicleManager = new VehicleManager(map);
        dispatchManager = new DispatchManager(incidentManager, vehicleManager);
        executor = new OperationExecutor();
    }

    @Test
    void execute_controlledError_cancelsOperationAndDoesNotAlterData() {
        // Arrange: an AVAILABLE ambulance and a PENDING robbery (an ambulance is not compatible with a robbery)
        Vehicle ambulance = vehicleManager.registerVehicle("VEH-1", VehicleType.AMBULANCE, new Position(1, 1));
        Incident robbery = incidentManager.registerIncident(
                IncidentType.ROBBERY, new Position(2, 3), Severity.HIGH, "Robo en local");

        // Act
        OperationResult result = executor.execute("asignar vehículo",
                () -> dispatchManager.assignVehicle(ambulance.getId(), robbery.getId(), true));

        // Assert
        assertFalse(result.isSuccess());
        assertNotNull(result.getMessage());
        assertFalse(result.getMessage().trim().isEmpty());
        assertEquals(VehicleStatus.AVAILABLE, ambulance.getStatus());
        assertEquals(IncidentStatus.PENDING, robbery.getStatus());
    }

    @Test
    void execute_unexpectedError_isCapturedAndReturnsGeneralMessage() {
        // Arrange: an operation that throws a RuntimeException
        Operation failing = () -> {
            throw new RuntimeException("unexpected failure");
        };

        // Act: the exception must not propagate
        OperationResult result = null;
        try {
            result = executor.execute("operación", failing);
        } catch (RuntimeException ex) {
            fail("execute() must not propagate exceptions");
        }

        // Assert
        assertFalse(result.isSuccess());
        assertEquals(ErrorHandler.GENERAL_ERROR_MESSAGE, result.getMessage());
    }

    @Test
    void execute_afterAnError_applicationAllowsNewOperations() {
        // Arrange: first, an invalid operation
        OperationResult failed = executor.execute("operación inválida", () -> {
            throw new InvalidMovementException("Movement outside the map");
        });
        assertFalse(failed.isSuccess());

        // Act: then, a valid one
        OperationResult result = executor.execute("registrar incidente", () ->
                incidentManager.registerIncident(IncidentType.FIRE, new Position(1, 1), Severity.MEDIUM, "Incendio"));

        // Assert
        assertTrue(result.isSuccess());
        assertEquals(1, incidentManager.getActiveIncidents().size());
    }

    @Test
    void execute_validOperation_returnsSuccessWithConfirmation() {
        // Act
        OperationResult result = executor.execute("registrar incidente", () ->
                incidentManager.registerIncident(IncidentType.ROBBERY, new Position(0, 0), Severity.LOW, "Robo"));

        // Assert
        assertTrue(result.isSuccess());
        assertEquals("Registrar incidente completada.", result.getMessage());
    }

    @Test
    void execute_domainError_showsTheMessageChosenByTheErrorHandler() {
        // Arrange: a handler that answers a fixed text, to check the executor delegates on it
        ErrorHandler handler = new ErrorHandler() {
            @Override
            public String getUserMessage(Exception exception) {
                return "Mensaje claro para el operador";
            }
        };
        OperationExecutor withHandler = new OperationExecutor(handler);

        // Act
        OperationResult result = withHandler.execute("mover", () -> {
            throw new InvalidMovementException("Movement outside the map");
        });

        // Assert
        assertFalse(result.isSuccess());
        assertEquals("Mensaje claro para el operador", result.getMessage());
    }

    @Test
    void execute_nullOperation_failsWithGeneralMessage() {
        // Act
        OperationResult result = executor.execute("nada", null);

        // Assert
        assertFalse(result.isSuccess());
        assertEquals(ErrorHandler.GENERAL_ERROR_MESSAGE, result.getMessage());
    }
}
