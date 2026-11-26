package controller;

import exceptions.SimulationControlException;
import model.EventManager;
import model.EventType;
import model.ExecutionState;
import model.Incident;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationController;
import model.SimulationEvent;
import model.SimulationOrder;
import model.Vehicle;
import model.structures.LinkedList;
import model.structures.Queue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-18 / RF-20 - SimulationRunner: the simulation threads process the events and hand the refresh to
 * the interface thread through a UiExecutor (no JavaFX window is needed).
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - A fake UiExecutor stands for Platform.runLater: either a thread of its own ("fake-ui") or a
 *    manual one that keeps the posted tasks until the test runs them.
 *  - The incident INC-1 exists in the EventManager and is the target of every event.
 *  - Only Thread.sleep is used to wait (no java.util classes).
 */
@Timeout(20)
class SimulationRunnerTest {

    private static final int INTERVAL_MS = 10;
    private static final String SIMULATION_THREAD = "sgmms-simulation";

    /** Condition that a test waits for. */
    private interface Condition {
        boolean holds();
    }

    /** Fake interface thread: runs the posted tasks, in order, in a thread named "fake-ui". */
    private static class FakeUiThread implements UiExecutor {
        private final Queue<Runnable> tasks = new Queue<>();
        private final Thread thread;
        private boolean closed;

        FakeUiThread() {
            thread = new Thread(this::loop, "fake-ui");
            thread.setDaemon(true);
            thread.start();
        }

        @Override
        public synchronized void runOnUi(Runnable task) {
            tasks.enqueue(task);
            notifyAll();
        }

        private void loop() {
            while (true) {
                Runnable task;
                synchronized (this) {
                    while (tasks.isEmpty() && !closed) {
                        try {
                            wait();
                        } catch (InterruptedException e) {
                            return;
                        }
                    }
                    if (closed) {
                        return;
                    }
                    task = tasks.dequeue();
                }
                task.run();
            }
        }

        synchronized void close() {
            closed = true;
            notifyAll();
        }
    }

    /** Fake interface thread that keeps the posted tasks until the test decides to run them. */
    private static class ManualUi implements UiExecutor {
        private final Queue<Runnable> tasks = new Queue<>();
        private int submitted;

        @Override
        public synchronized void runOnUi(Runnable task) {
            submitted++;
            tasks.enqueue(task);
        }

        synchronized int getSubmitted() {
            return submitted;
        }

        /** Runs, in the calling thread, the tasks that were already posted when it is called (not the later ones). */
        void runPending() {
            int count;
            synchronized (this) {
                count = tasks.size();
            }
            for (int i = 0; i < count; i++) {
                Runnable task;
                synchronized (this) {
                    task = tasks.dequeue();
                }
                task.run();
            }
        }
    }

    /** Listener that records what the view would have received and in which thread. */
    private static class Recorder implements SimulationRunner.Listener {
        private int updates;
        private int errors;
        private String lastError;
        private SimulationSnapshot lastSnapshot;
        private String foreignThread; // name of the first thread that was not the expected one, or null
        private final String expectedThread;

        Recorder(String expectedThread) {
            this.expectedThread = expectedThread;
        }

        private void checkThread() {
            String name = Thread.currentThread().getName();
            if (expectedThread != null && !expectedThread.equals(name) && foreignThread == null) {
                foreignThread = name;
            }
        }

        @Override
        public synchronized void onUpdate(SimulationSnapshot snapshot) {
            checkThread();
            updates++;
            lastSnapshot = snapshot;
        }

        @Override
        public synchronized void onError(String message) {
            checkThread();
            errors++;
            lastError = message;
        }

        synchronized int getUpdates() { return updates; }

        synchronized int getErrors() { return errors; }

        synchronized String getLastError() { return lastError; }

        synchronized SimulationSnapshot getLastSnapshot() { return lastSnapshot; }

        synchronized String getForeignThread() { return foreignThread; }
    }

    private SimulationController simulation;
    private EventManager events;
    private FakeUiThread fakeUi;

    @BeforeEach
    void setUp() throws Exception {
        LinkedList<Incident> incidents = new LinkedList<>();
        incidents.addLast(new Incident("INC-1", IncidentType.ROBBERY, new Position(1, 1), Severity.HIGH, "Robbery", 0,
                java.time.LocalDateTime.now()));
        events = new EventManager(incidents, new LinkedList<Vehicle>());
        simulation = new SimulationController(INTERVAL_MS);
    }

    @AfterEach
    void tearDown() {
        // Always stop the threads so a failing test does not leave the simulation running
        try {
            simulation.sendOrder(SimulationOrder.STOP);
        } catch (Exception ignored) {
            // already stopped
        }
        if (fakeUi != null) {
            fakeUi.close();
        }
    }

    private SimulationEvent eventAt(int time) {
        return new SimulationEvent(EventType.INCIDENT_GENERATED, time, "INC-1");
    }

    private boolean waitUntil(Condition condition, int timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!condition.holds() && System.currentTimeMillis() < deadline) {
            Thread.sleep(5);
        }
        return condition.holds();
    }

    // ---------- the cycle processes the events (RF-18 inside the simulation thread) ----------

    @Test
    void cycle_processesThePendingEventsInOrderOfOccurrence() throws Exception {
        // Arrange: 5 events registered out of order, at most 2 per cycle
        int[] times = {9, 3, 7, 1, 5};
        for (int time : times) {
            events.registerEvent(eventAt(time));
        }
        fakeUi = new FakeUiThread();
        Recorder recorder = new Recorder("fake-ui");
        SimulationRunner runner = new SimulationRunner(simulation, events, fakeUi, recorder, 2);

        // Act
        runner.start();
        boolean done = waitUntil(() -> recorder.getLastSnapshot() != null
                && recorder.getLastSnapshot().getProcessedEvents() == 5, 2000);

        // Assert: all processed; the last one is the latest in time, so they came out in order of occurrence
        assertTrue(done, "los 5 eventos debieron procesarse");
        SimulationSnapshot snapshot = recorder.getLastSnapshot();
        assertEquals(0, snapshot.getPendingEvents());
        assertEquals(9, snapshot.getLastEvent().getTime());
        assertEquals(1, snapshot.getIndicators().getTotalIncidents(), "los indicadores se refrescan al procesar eventos");
        assertEquals(ExecutionState.RUNNING, snapshot.getState());
    }

    // ---------- the view is only touched from the interface thread (RF-20) ----------

    @Test
    void updates_areDeliveredInTheInterfaceThread_neverInTheSimulationThread() throws Exception {
        // Arrange
        fakeUi = new FakeUiThread();
        Recorder recorder = new Recorder("fake-ui");
        SimulationRunner runner = new SimulationRunner(simulation, events, fakeUi, recorder, 1);
        simulation.registerTask(() -> {
            throw new IllegalStateException("boom");
        });

        // Act: updates and an error are produced by the simulation thread
        runner.start();
        boolean got = waitUntil(() -> recorder.getUpdates() >= 3 && recorder.getErrors() >= 1, 2000);

        // Assert
        assertTrue(got);
        assertNull(recorder.getForeignThread(), "el oyente se llamó desde el hilo " + recorder.getForeignThread());
        assertNotEquals(SIMULATION_THREAD, Thread.currentThread().getName());
    }

    // ---------- a slow interface does not accumulate refreshes ----------

    @Test
    void refreshes_areCoalescedWhileTheInterfaceIsBusy() throws Exception {
        // Arrange: the interface thread is "busy" (it does not run what is posted)
        ManualUi ui = new ManualUi();
        Recorder recorder = new Recorder(null);
        SimulationRunner runner = new SimulationRunner(simulation, events, ui, recorder, 1);

        // Act: about 10 cycles happen while nothing is delivered
        runner.start();
        Thread.sleep(150);

        // Assert: only one refresh is waiting, and nothing reached the listener yet
        assertEquals(1, ui.getSubmitted());
        assertEquals(0, recorder.getUpdates());
        assertTrue(simulation.getCycle() > 1, "la simulación debió seguir avanzando");

        // Act: the interface thread gets free
        ui.runPending();

        // Assert: one delivery with the latest cycle, and the next cycle posts a new refresh
        assertEquals(1, recorder.getUpdates());
        assertTrue(recorder.getLastSnapshot().getCycle() > 1);
        assertTrue(waitUntil(() -> ui.getSubmitted() == 2, 1000));
    }

    // ---------- pause, stop and rejected orders ----------

    @Test
    void pause_stopsTheUpdates_andTheViewShowsPaused() throws Exception {
        // Arrange
        fakeUi = new FakeUiThread();
        Recorder recorder = new Recorder("fake-ui");
        SimulationRunner runner = new SimulationRunner(simulation, events, fakeUi, recorder, 1);
        runner.start();
        assertTrue(waitUntil(() -> recorder.getUpdates() > 0, 2000));

        // Act
        runner.pause();
        Thread.sleep(60); // lets an update that was already in flight arrive
        int before = recorder.getUpdates();
        Thread.sleep(100);

        // Assert
        assertEquals(before, recorder.getUpdates(), "en pausa no deben llegar más actualizaciones");
        assertEquals(ExecutionState.PAUSED, recorder.getLastSnapshot().getState());
    }

    @Test
    void stop_endsTheThread_andTheViewShowsStopped() throws Exception {
        // Arrange
        fakeUi = new FakeUiThread();
        Recorder recorder = new Recorder("fake-ui");
        SimulationRunner runner = new SimulationRunner(simulation, events, fakeUi, recorder, 1);
        runner.start();
        assertTrue(waitUntil(() -> recorder.getUpdates() > 0, 2000));

        // Act
        runner.stop();

        // Assert
        assertTrue(waitUntil(() -> !simulation.areThreadsAlive(), 2000));
        assertTrue(waitUntil(() -> recorder.getLastSnapshot().getState() == ExecutionState.STOPPED, 2000));
    }

    @Test
    void rejectedOrder_throwsAndTheStateDoesNotChange() throws Exception {
        // Arrange
        ManualUi ui = new ManualUi();
        Recorder recorder = new Recorder(null);
        SimulationRunner runner = new SimulationRunner(simulation, events, ui, recorder, 1);

        // Act + Assert: PAUSE is not valid while STOPPED
        assertThrows(SimulationControlException.class, runner::pause);
        assertEquals(ExecutionState.STOPPED, simulation.getExecutionState());
        assertEquals(0, ui.getSubmitted(), "una orden rechazada no refresca la vista");
    }

    // ---------- an error in a task is reported once and the simulation keeps running ----------

    @Test
    void failingTask_isReportedOnce_andTheUpdatesContinue() throws Exception {
        // Arrange
        fakeUi = new FakeUiThread();
        Recorder recorder = new Recorder("fake-ui");
        SimulationRunner runner = new SimulationRunner(simulation, events, fakeUi, recorder, 1);
        simulation.registerTask(() -> {
            throw new IllegalStateException("boom");
        });

        // Act
        runner.start();
        assertTrue(waitUntil(() -> recorder.getErrors() >= 1, 2000));
        int updatesWhenReported = recorder.getUpdates();
        Thread.sleep(150);

        // Assert: the same error is not repeated on every cycle, and the view keeps being refreshed
        assertEquals(1, recorder.getErrors());
        assertTrue(recorder.getLastError().contains("boom"));
        assertTrue(recorder.getUpdates() > updatesWhenReported);
        assertEquals(ExecutionState.RUNNING, simulation.getExecutionState());
    }

    // ---------- construction ----------

    @Test
    void constructor_invalidArguments_areRejected() {
        ManualUi ui = new ManualUi();
        Recorder recorder = new Recorder(null);

        assertThrows(SimulationControlException.class, () -> new SimulationRunner(null, events, ui, recorder, 1));
        assertThrows(SimulationControlException.class, () -> new SimulationRunner(simulation, null, ui, recorder, 1));
        assertThrows(SimulationControlException.class, () -> new SimulationRunner(simulation, events, null, recorder, 1));
        assertThrows(SimulationControlException.class, () -> new SimulationRunner(simulation, events, ui, null, 1));
        assertThrows(SimulationControlException.class, () -> new SimulationRunner(simulation, events, ui, recorder, 0));
    }

    @Test
    void snapshot_beforeStart_showsAStoppedSimulationWithoutActivity() throws Exception {
        SimulationRunner runner = new SimulationRunner(simulation, events, new ManualUi(), new Recorder(null), 1);

        SimulationSnapshot snapshot = runner.getSnapshot();

        assertEquals(ExecutionState.STOPPED, snapshot.getState());
        assertEquals(0, snapshot.getCycle());
        assertEquals(0, snapshot.getPendingEvents());
        assertEquals(0, snapshot.getProcessedEvents());
        assertNull(snapshot.getLastEvent());
        assertTrue(snapshot.toStatusText().contains("detenida"));
    }
}
