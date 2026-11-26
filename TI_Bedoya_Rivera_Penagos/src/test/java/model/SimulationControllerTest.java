package model;

import exceptions.SimulationControlException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-20 - Run concurrent processes: SimulationController.
 * Covers sendOrder(SimulationOrder) / getExecutionState(), simulation cycles and errors in threads.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - new SimulationController(int cycleIntervalMs): initial state STOPPED; interval <= 0 is rejected.
 *  - sendOrder(SimulationOrder), getExecutionState() (ExecutionState), areThreadsAlive(), getCycle(),
 *    getLastError() (String message of the last error in a thread, or null if none) and
 *    registerTask(Runnable): a task executed on every cycle while the simulation is RUNNING.
 *  - SimulationControlException extends SGMMSException (checked), so these tests declare "throws Exception".
 *  - Only Thread.sleep is used to wait (no java.util classes).
 */
@Timeout(10)
class SimulationControllerTest {

    private static final int INTERVAL_MS = 10;

    private SimulationController controller;

    /** Small thread-safe counter used by the "normal task" (avoids java.util.concurrent). */
    private static class Counter {
        private int value;

        synchronized void increment() { value++; }

        synchronized int get() { return value; }
    }

    @AfterEach
    void tearDown() {
        // Always stop the threads so a failing test does not leave the simulation running
        if (controller != null) {
            try {
                controller.sendOrder(SimulationOrder.STOP);
            } catch (Exception ignored) {
                // already stopped
            }
        }
    }

    private void waitUntilThreadsStop(int timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (controller.areThreadsAlive() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
    }

    // ---------- sendOrder(SimulationOrder) / getExecutionState() ----------

    @Test
    void sendOrder_start_putsSimulationInRunning() throws Exception {
        // Arrange: interval of 10 ms, initial state STOPPED
        controller = new SimulationController(INTERVAL_MS);
        assertEquals(ExecutionState.STOPPED, controller.getExecutionState());

        // Act
        controller.sendOrder(SimulationOrder.START);

        // Assert
        assertEquals(ExecutionState.RUNNING, controller.getExecutionState());
    }

    @Test
    void sendOrder_pauseThenResume_changesStateToPausedThenRunning() throws Exception {
        // Arrange: simulation RUNNING
        controller = new SimulationController(INTERVAL_MS);
        controller.sendOrder(SimulationOrder.START);

        // Act + Assert
        controller.sendOrder(SimulationOrder.PAUSE);
        assertEquals(ExecutionState.PAUSED, controller.getExecutionState());

        controller.sendOrder(SimulationOrder.RESUME);
        assertEquals(ExecutionState.RUNNING, controller.getExecutionState());
    }

    @Test
    void sendOrder_stop_endsThreadsInAnOrderlyWay() throws Exception {
        // Arrange: simulation RUNNING
        controller = new SimulationController(INTERVAL_MS);
        controller.sendOrder(SimulationOrder.START);

        // Act: STOP and wait for the threads to finish
        controller.sendOrder(SimulationOrder.STOP);
        waitUntilThreadsStop(2000);

        // Assert
        assertEquals(ExecutionState.STOPPED, controller.getExecutionState());
        assertFalse(controller.areThreadsAlive());
    }

    @Test
    void sendOrder_pauseWhileStopped_isRejected() throws Exception {
        // Arrange: simulation STOPPED
        controller = new SimulationController(INTERVAL_MS);

        // Act + Assert
        assertThrows(SimulationControlException.class, () -> controller.sendOrder(SimulationOrder.PAUSE));
        assertEquals(ExecutionState.STOPPED, controller.getExecutionState());
    }

    @Test
    void sendOrder_resumeWhileRunning_isRejected() throws Exception {
        // Arrange: simulation RUNNING
        controller = new SimulationController(INTERVAL_MS);
        controller.sendOrder(SimulationOrder.START);

        // Act + Assert
        assertThrows(SimulationControlException.class, () -> controller.sendOrder(SimulationOrder.RESUME));
        assertEquals(ExecutionState.RUNNING, controller.getExecutionState());
    }

    @Test
    void constructor_nonPositiveInterval_isRejected() {
        // Act + Assert
        assertThrows(SimulationControlException.class, () -> new SimulationController(0));
    }

    // ---------- Simulation cycles and errors in threads ----------

    @Test
    void getCycle_whileRunning_advances() throws Exception {
        // Arrange
        controller = new SimulationController(INTERVAL_MS);
        controller.sendOrder(SimulationOrder.START);

        // Act
        Thread.sleep(100);

        // Assert
        assertTrue(controller.getCycle() > 0);
    }

    @Test
    void getCycle_whilePaused_doesNotAdvance() throws Exception {
        // Arrange: RUNNING for a while, then PAUSE
        controller = new SimulationController(INTERVAL_MS);
        controller.sendOrder(SimulationOrder.START);
        Thread.sleep(50);
        controller.sendOrder(SimulationOrder.PAUSE);
        Thread.sleep(30); // lets a cycle that was already in progress finish

        // Act: two readings separated by 50 ms
        int first = controller.getCycle();
        Thread.sleep(50);
        int second = controller.getCycle();

        // Assert
        assertEquals(first, second);
    }

    @Test
    void failingTask_isReportedAndTheApplicationKeepsRunning() throws Exception {
        // Arrange: one task that throws and one normal task
        controller = new SimulationController(INTERVAL_MS);
        Counter normalTaskRuns = new Counter();
        controller.registerTask(() -> {
            throw new IllegalStateException("task failure");
        });
        controller.registerTask(normalTaskRuns::increment);

        // Act
        controller.sendOrder(SimulationOrder.START);
        Thread.sleep(100);

        // Assert: error reported, normal task still running, application not closed
        String error = controller.getLastError();
        assertNotNull(error);
        assertFalse(error.trim().isEmpty());
        assertTrue(normalTaskRuns.get() > 0);
        assertEquals(ExecutionState.RUNNING, controller.getExecutionState());
    }
}
