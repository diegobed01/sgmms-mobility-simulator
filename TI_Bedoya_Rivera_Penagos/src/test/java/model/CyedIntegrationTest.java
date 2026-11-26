package model;

import exceptions.EmptyStructureException;
import exceptions.IncidentNotFoundException;
import exceptions.IncompatibleVehicleTypeException;
import exceptions.InvalidAssignmentException;
import exceptions.VehicleNotAvailableException;
import exceptions.VehicleNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration of the CyED I - Delivery 1 structures inside the model (RF21 - RF28).
 */
class CyedIntegrationTest {

    private SimulationClock clock;
    private VehicleManager vehicles;
    private IncidentManager incidents;
    private DispatchManager dispatch;
    private SimulationEventQueue events;
    private Operator operator;

    /**
     * Stage: 5x5 map of roads; clock at 0 s; operator at (0,0).
     * Vehicles: PAT-01 (0,0), AMB-01 (4,4), AMB-02 (1,1), BOM-01 (2,2).
     */
    @BeforeEach
    void setUp() {
        CityMap map = new CityMap(new int[5][5]);
        clock = new SimulationClock();
        vehicles = new VehicleManager(map);
        incidents = new IncidentManager(map, clock, vehicles);
        dispatch = new DispatchManager(incidents, vehicles);
        events = new SimulationEventQueue();
        dispatch.setEventQueue(events);
        operator = new Operator(map, new Position(0, 0));

        vehicles.registerVehicle("PAT-01", VehicleType.PATROL, new Position(0, 0));
        vehicles.registerVehicle("AMB-01", VehicleType.AMBULANCE, new Position(4, 4));
        vehicles.registerVehicle("AMB-02", VehicleType.AMBULANCE, new Position(1, 1));
        vehicles.registerVehicle("BOM-01", VehicleType.FIRE_TRUCK, new Position(2, 2));
    }

    private Incident register(IncidentType type, Severity severity) {
        return incidents.registerIncident(type, new Position(0, 0), severity, "prueba");
    }

    /** Integration test required by the enunciado (RT-10). */
    @Test
    void generatedIncidentGoesToDispatchQueueAndMoveGoesToStack() {
        Incident incident = register(IncidentType.ROBBERY, Severity.MEDIUM);
        operator.move(Direction.DOWN);

        assertSame(incident, incidents.getNextInDispatchQueue());
        assertEquals(1, operator.getMovementCount());
        assertEquals(EventType.INCIDENT_GENERATED, events.poll().getType());
    }

    /** The queue answers "which arrived first?" and the heap "which is the most urgent?". */
    @Test
    void dispatchQueueIsFifoWhileHeapIsBySeverity() {
        Incident low = register(IncidentType.ROBBERY, Severity.LOW);
        clock.advance(5);
        Incident high = register(IncidentType.FIRE, Severity.HIGH);
        assertSame(low, incidents.getNextInDispatchQueue());
        assertSame(high, incidents.getHighestPriorityIncident());
    }

    @Test
    void assignmentLeavesDispatchQueueAndPushesAction() {
        Incident incident = register(IncidentType.ACCIDENT, Severity.HIGH);
        assertTrue(dispatch.assignVehicle("AMB-01", incident.getId(), true));

        assertNull(incidents.getNextInDispatchQueue());
        assertEquals(VehicleStatus.EN_ROUTE, vehicles.findVehicleById("AMB-01").getStatus());
        assertEquals(ActionType.ASSIGN_VEHICLE, dispatch.getLastAction().getType());
        assertEquals(1, incidents.getActiveIncidentCount());
        assertTrue(incidents.isConsistent());
    }

    @Test
    void notConfirmedAssignmentChangesNothing() {
        Incident incident = register(IncidentType.ACCIDENT, Severity.HIGH);
        assertFalse(dispatch.assignVehicle("AMB-01", incident.getId(), false));
        assertSame(incident, incidents.getNextInDispatchQueue());
        assertNull(dispatch.getLastAction());
    }

    @Test
    void incompatibleVehicleIsRejectedWithoutChanges() {
        Incident fire = register(IncidentType.FIRE, Severity.HIGH);
        assertThrows(IncompatibleVehicleTypeException.class,
                () -> dispatch.assignVehicle("AMB-01", fire.getId(), true));
        assertSame(fire, incidents.getNextInDispatchQueue());
        assertTrue(vehicles.findVehicleById("AMB-01").getStatus() == VehicleStatus.AVAILABLE);
        assertNull(dispatch.getLastAction());
    }

    @Test
    void busyVehicleAndAssignedIncidentAreRejected() {
        Incident first = register(IncidentType.ACCIDENT, Severity.HIGH);
        Incident second = register(IncidentType.ACCIDENT, Severity.LOW);
        dispatch.assignVehicle("AMB-01", first.getId(), true);
        assertThrows(VehicleNotAvailableException.class,
                () -> dispatch.assignVehicle("AMB-01", second.getId(), true));
        assertThrows(InvalidAssignmentException.class,
                () -> dispatch.assignVehicle("AMB-02", first.getId(), true));
    }

    @Test
    void unknownIdsThrowDomainExceptions() {
        assertThrows(VehicleNotFoundException.class, () -> vehicles.findVehicleById("XXX"));
        assertThrows(IncidentNotFoundException.class, () -> incidents.findIncidentById("XXX"));
    }

    /** Hash-BST consistency when an incident is removed from the active structures (RT-10). */
    @Test
    void resolveKeepsHashAndTreeConsistent() {
        Incident theft = register(IncidentType.ROBBERY, Severity.MEDIUM);
        register(IncidentType.FIRE, Severity.HIGH);
        dispatch.assignVehicle("PAT-01", theft.getId(), true);
        dispatch.startAttention(theft.getId());
        clock.advance(30);

        dispatch.resolveIncident(theft.getId());

        assertEquals(IncidentStatus.RESOLVED, incidents.findIncidentById(theft.getId()).getStatus()); // still in hash
        assertEquals(1, incidents.getActiveIncidentCount());                                         // out of the BST
        assertEquals(IncidentType.FIRE, incidents.getHighestPriorityIncident().getType());          // out of the heap
        assertTrue(incidents.isConsistent());
        assertEquals(VehicleStatus.AVAILABLE, vehicles.findVehicleById("PAT-01").getStatus());
        assertEquals(ActionType.RESOLVE_INCIDENT, dispatch.getLastAction().getType());
    }

    @Test
    void suggestVehiclePrefersNaturalTypeThenClosest() {
        // Accident at (0,0): PAT-01 is at distance 0 but ambulances come first;
        // AMB-02 (distance 2) beats AMB-01 (distance 8).
        Incident accident = register(IncidentType.ACCIDENT, Severity.HIGH);
        assertEquals("AMB-02", dispatch.suggestVehicle(accident.getId()).getId());
    }

    @Test
    void suggestVehicleReturnsNullWhenNoneIsCompatible() {
        vehicles.changeVehicleStatus("BOM-01", VehicleStatus.OUT_OF_SERVICE, null);
        Incident fire = register(IncidentType.FIRE, Severity.HIGH);
        assertNull(dispatch.suggestVehicle(fire.getId()));
    }

    @Test
    void attendNextAssignsMostUrgentIncident() {
        register(IncidentType.ROBBERY, Severity.LOW);
        Incident fire = register(IncidentType.FIRE, Severity.HIGH);
        Incident attended = dispatch.attendNext();
        assertSame(fire, attended);
        assertEquals("BOM-01", attended.getAssignedVehicleId());
    }

    @Test
    void attendNextWithoutIncidentsThrows() {
        assertThrows(EmptyStructureException.class, () -> dispatch.attendNext());
    }

    @Test
    void highestPriorityIgnoresResolvedIncidents() {
        Incident high = register(IncidentType.ACCIDENT, Severity.HIGH);
        Incident low = register(IncidentType.ROBBERY, Severity.LOW);
        dispatch.assignVehicle("AMB-01", high.getId(), true);
        dispatch.startAttention(high.getId());
        dispatch.resolveIncident(high.getId());
        assertSame(low, incidents.getHighestPriorityIncident());
    }

    @Test
    void emptyManagerThrowsOnPriorityQueries() {
        assertThrows(EmptyStructureException.class, () -> incidents.getHighestPriorityIncident());
        assertThrows(EmptyStructureException.class, () -> incidents.selectNextIncident());
        assertThrows(EmptyStructureException.class, () -> incidents.getIncidentsByPriority());
    }

    @Test
    void eventsAreConsumedInArrivalOrder() {
        Incident incident = register(IncidentType.ACCIDENT, Severity.HIGH);
        dispatch.assignVehicle("AMB-02", incident.getId(), true);
        assertEquals(EventType.INCIDENT_GENERATED, events.poll().getType());
        assertEquals(EventType.VEHICLE_ASSIGNED, events.poll().getType());
        assertNull(events.poll());
    }
}
