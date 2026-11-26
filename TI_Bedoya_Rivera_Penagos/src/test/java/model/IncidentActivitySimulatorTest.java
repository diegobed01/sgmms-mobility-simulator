package model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - IncidentActivitySimulator e IncidentManager.getAllIncidents(): la actividad que
 * genera y resuelve incidentes en un hilo mientras la pantalla de estadísticas lee (concurrencia).
 */
class IncidentActivitySimulatorTest {

    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager(null, new SimulationClock(), id -> id.startsWith("V-"));
    }

    @Test
    void step_once_registersOneIncidentAndAdvancesTheClock() {
        // Arrange
        IncidentActivitySimulator simulator = new IncidentActivitySimulator(manager, new Random(1), 10, 8);

        // Act
        simulator.step();

        // Assert
        assertEquals(1, manager.getAllIncidents().size());
        assertTrue(manager.getClock().getSeconds() >= 5);
    }

    @Test
    void step_manyTimes_resolvesSomeIncidentsAndKeepsThemInHistory() {
        // Arrange
        IncidentActivitySimulator simulator = new IncidentActivitySimulator(manager, new Random(42), 10, 8);

        // Act
        for (int i = 0; i < 50; i++) {
            simulator.step();
        }
        IncidentStatistics stats = new StatisticsCalculator().calculate(manager.getAllIncidents());

        // Assert
        assertEquals(50, stats.getTotal());
        assertTrue(stats.getResolved() > 0, "con 50 pasos algún incidente debe resolverse");
        assertEquals(manager.getActiveIncidentCount(), stats.getActive());
        assertTrue(stats.getAverageResolutionSeconds() >= 0);
        assertTrue(manager.isConsistent());
    }

    @Test
    void constructor_invalidArguments_areRejected() {
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> new IncidentActivitySimulator(null, new Random(), 10, 8));
        assertThrows(IllegalArgumentException.class, () -> new IncidentActivitySimulator(manager, new Random(), 0, 8));
    }

    @Test
    void statistics_whileAnotherThreadGeneratesAndResolves_areAlwaysConsistent() throws Exception {
        // Arrange
        IncidentActivitySimulator simulator = new IncidentActivitySimulator(manager, new Random(7), 10, 8);
        StatisticsCalculator calculator = new StatisticsCalculator();
        int steps = 300;
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread activity = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < steps; i++) {
                    simulator.step();
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });
        Thread screen = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < steps; i++) {
                    IncidentStatistics stats = calculator.calculate(manager.getAllIncidents());
                    assertEquals(stats.getTotal(), stats.getActive() + stats.getResolved());
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });

        // Act
        activity.start();
        screen.start();
        start.countDown();
        activity.join(10_000);
        screen.join(10_000);

        // Assert
        assertNull(error.get(), () -> "Falló un hilo: " + error.get());
        assertEquals(steps, manager.getAllIncidents().size());
        assertTrue(manager.isConsistent());
    }
}
