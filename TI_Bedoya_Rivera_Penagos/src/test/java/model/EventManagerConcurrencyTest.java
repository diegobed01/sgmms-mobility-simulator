package model;

import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-20 - Concurrent access to EventManager (shared resource: events queue).
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new EventManager(LinkedList<Incident>, LinkedList<Vehicle>) as in EventManagerTest; the existing
 *    incident INC-1 is the target of every event.
 *  - Events are processed in order of occurrence (their instant), not in order of arrival.
 */
@Timeout(20)
class EventManagerConcurrencyTest {

    private EventManager manager;

    @BeforeEach
    void setUp() {
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(new Incident("INC-1", IncidentType.ROBBERY, new Position(1, 1), Severity.HIGH, "Robbery", 0, java.time.LocalDateTime.now()));
        manager = new EventManager(incidents, new LinkedList<Vehicle>());
    }

    private SimulationEvent eventAt(int time) {
        return new SimulationEvent(EventType.INCIDENT_GENERATED, time, "INC-1");
    }

    /** Thread that registers events with instants start, start+step, ... (count events). */
    private ConcurrentWorker registerer(int count, int start, int step) {
        return new ConcurrentWorker(() -> {
            for (int i = 0; i < count; i++) {
                manager.registerEvent(eventAt(start + i * step));
            }
        });
    }

    @Test
    void twoThreadsRegisteringEvents_doNotLoseEvents() throws Exception {
        // Arrange: two threads that register 100 valid events each
        ConcurrentWorker a = registerer(100, 0, 1);
        ConcurrentWorker b = registerer(100, 0, 1);

        // Act
        a.start();
        b.start();
        a.join();
        b.join();

        // Assert
        assertNull(a.getError());
        assertNull(b.getError());
        assertEquals(200, manager.getPendingCount());
    }

    @Test
    void oneThreadRegistersWhileAnotherProcesses_queueStaysConsistent() throws Exception {
        // Arrange: 100 pending events; thread A registers 100 more and thread B processes 100
        for (int i = 0; i < 100; i++) {
            manager.registerEvent(eventAt(i));
        }
        ConcurrentWorker a = registerer(100, 100, 1);
        ConcurrentWorker b = new ConcurrentWorker(() -> {
            for (int i = 0; i < 100; i++) {
                manager.processNextEvent();
            }
        });

        // Act
        a.start();
        b.start();
        a.join();
        b.join();

        // Assert
        assertNull(a.getError());
        assertNull(b.getError());
        assertEquals(100, manager.getPendingCount());
    }

    @Test
    void occurrenceOrderIsKeptDespiteConcurrentAccess() throws Exception {
        // Arrange: thread A registers even instants (0, 2, ..., 198); thread B registers odd ones (1, 3, ..., 199)
        ConcurrentWorker a = registerer(100, 0, 2);
        ConcurrentWorker b = registerer(100, 1, 2);

        // Act: both threads finish, then 200 events are processed in a single thread
        a.start();
        b.start();
        a.join();
        b.join();
        SimulationEvent[] processed = new SimulationEvent[200];
        for (int i = 0; i < processed.length; i++) {
            processed[i] = manager.processNextEvent();
        }

        // Assert: 200 distinct events, instants 0, 1, 2, ..., 199 (non-decreasing, no duplicates, no losses)
        assertNull(a.getError());
        assertNull(b.getError());
        for (int i = 0; i < processed.length; i++) {
            assertNotNull(processed[i]);
            assertEquals(i, processed[i].getTime());
            for (int j = i + 1; j < processed.length; j++) {
                assertNotSame(processed[i], processed[j]);
            }
        }
    }
}
