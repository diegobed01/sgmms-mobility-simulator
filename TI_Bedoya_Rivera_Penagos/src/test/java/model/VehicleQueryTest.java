package model;

import exceptions.IncidentNotFoundException;
import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - VehicleManager.findVehicles() y countByStatus(): las consultas de la pantalla
 * "Vehículos", y el acceso seguro desde varios hilos (concurrencia).
 */
class VehicleQueryTest {

    private VehicleManager manager;

    @BeforeEach
    void setUp() {
        manager = new VehicleManager();
        manager.registerVehicle("V-03", VehicleType.AMBULANCE, new Position(1, 1));
        manager.registerVehicle("V-01", VehicleType.PATROL, new Position(2, 2));
        manager.registerVehicle("V-04", VehicleType.FIRE_TRUCK, new Position(3, 3));
        manager.registerVehicle("V-02", VehicleType.PATROL, new Position(4, 4));
    }

    private static String ids(LinkedList<Vehicle> vehicles) {
        StringBuilder text = new StringBuilder();
        for (Vehicle vehicle : vehicles) {
            text.append(text.length() == 0 ? "" : ",").append(vehicle.getId());
        }
        return text.toString();
    }

    @Test
    void findVehicles_noFilters_returnsAllSortedById() {
        // Act
        LinkedList<Vehicle> result = manager.findVehicles(null, null);

        // Assert
        assertEquals("V-01,V-02,V-03,V-04", ids(result));
    }

    @Test
    void findVehicles_byType_keepsOnlyThatType() {
        // Act
        LinkedList<Vehicle> patrols = manager.findVehicles(VehicleType.PATROL, null);

        // Assert
        assertEquals("V-01,V-02", ids(patrols));
    }

    @Test
    void findVehicles_byTypeAndStatus_combinesBothFilters() {
        // Arrange
        manager.changeVehicleStatus("V-02", VehicleStatus.OUT_OF_SERVICE, null);

        // Act
        LinkedList<Vehicle> availablePatrols = manager.findVehicles(VehicleType.PATROL, VehicleStatus.AVAILABLE);
        LinkedList<Vehicle> outOfService = manager.findVehicles(null, VehicleStatus.OUT_OF_SERVICE);

        // Assert
        assertEquals("V-01", ids(availablePatrols));
        assertEquals("V-02", ids(outOfService));
    }

    @Test
    void findVehicles_noMatch_returnsEmptyList() {
        // Act
        LinkedList<Vehicle> result = manager.findVehicles(VehicleType.FIRE_TRUCK, VehicleStatus.ATTENDING);

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void countByStatus_afterChanges_countsEachState() {
        // Arrange
        manager.changeVehicleStatus("V-01", VehicleStatus.OUT_OF_SERVICE, null);
        manager.changeVehicleStatus("V-03", VehicleStatus.EN_ROUTE, "INC-1");

        // Act + Assert
        assertEquals(2, manager.countByStatus(VehicleStatus.AVAILABLE));
        assertEquals(1, manager.countByStatus(VehicleStatus.OUT_OF_SERVICE));
        assertEquals(1, manager.countByStatus(VehicleStatus.EN_ROUTE));
        assertEquals(0, manager.countByStatus(VehicleStatus.ATTENDING));
    }

    @Test
    void changeVehicleStatus_withIncidentLookup_stillValidatesTheIncident() {
        // Arrange: the incident status is now asked outside the lock; the rule must not change
        VehicleManager withLookup = new VehicleManager(null, id -> null);
        withLookup.registerVehicle("V-09", VehicleType.AMBULANCE, new Position(0, 0));

        // Act + Assert
        assertThrows(IncidentNotFoundException.class,
                () -> withLookup.changeVehicleStatus("V-09", VehicleStatus.EN_ROUTE, "INC-404"));
        assertEquals(VehicleStatus.AVAILABLE, withLookup.findVehicleById("V-09").getStatus());
    }

    @Test
    void findVehicles_whileAnotherThreadRegisters_neverFailsAndEndsComplete() throws Exception {
        // Arrange
        int total = 300;
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread registrar = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < total; i++) {
                    manager.registerVehicle(String.format("X-%03d", i), VehicleType.PATROL, new Position(i % 9, i % 7));
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });
        Thread screen = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < total; i++) {
                    String previous = "";
                    for (Vehicle vehicle : manager.findVehicles(null, null)) {
                        assertTrue(previous.compareTo(vehicle.getId()) < 0, "la lista debe venir ordenada");
                        previous = vehicle.getId();
                    }
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });

        // Act
        registrar.start();
        screen.start();
        start.countDown();
        registrar.join(TimeUnit.SECONDS.toMillis(20));
        screen.join(TimeUnit.SECONDS.toMillis(20));

        // Assert
        assertNull(error.get(), () -> "Falló un hilo: " + error.get());
        assertEquals(total + 4, manager.getAllVehicles().size());
    }

    @Test
    void incidentAndVehicleManagers_callingEachOtherFromTwoThreads_doNotDeadlock() throws Exception {
        // Arrange: IncidentManager asks VehicleManager inside its lock, and VehicleManager asks
        // IncidentManager when a vehicle goes EN_ROUTE. Both directions run at the same time.
        VehicleManager[] holder = new VehicleManager[1];
        IncidentManager incidents = new IncidentManager(null, new SimulationClock(), id -> holder[0].existsVehicle(id));
        VehicleManager vehicles = new VehicleManager(null, incidents::statusOf);
        holder[0] = vehicles;
        int rounds = 200;
        for (int i = 0; i < rounds; i++) {
            vehicles.registerVehicle("V-" + i, VehicleType.PATROL, new Position(0, 0));
            incidents.registerIncident(IncidentType.ROBBERY, new Position(0, 0), Severity.LOW, "Robo " + i);
        }
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread assignIncidents = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < rounds; i++) {
                    incidents.updateIncident("INC-" + (i + 1), IncidentStatus.IN_PROGRESS, "V-" + i, null);
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });
        Thread sendVehicles = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < rounds; i++) {
                    vehicles.changeVehicleStatus("V-" + i, VehicleStatus.EN_ROUTE, "INC-" + (i + 1));
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });

        // Act
        assignIncidents.start();
        sendVehicles.start();
        start.countDown();
        assignIncidents.join(10_000);
        sendVehicles.join(10_000);

        // Assert
        assertFalse(assignIncidents.isAlive() || sendVehicles.isAlive(), "los hilos quedaron bloqueados");
        assertNull(error.get(), () -> "Falló un hilo: " + error.get());
        assertEquals(rounds, vehicles.countByStatus(VehicleStatus.EN_ROUTE));
    }
}
