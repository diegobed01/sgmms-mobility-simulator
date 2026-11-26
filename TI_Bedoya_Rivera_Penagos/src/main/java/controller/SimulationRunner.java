package controller;

import exceptions.SimulationControlException;
import model.EventManager;
import model.Indicators;
import model.SimulationController;
import model.SimulationEvent;
import model.SimulationOrder;

/**
 * Connects the simulation threads of the model with the view (RF-18, RF-20).
 * <p>
 * On every cycle of the {@link SimulationController}, the simulation thread processes up to
 * {@code maxEventsPerCycle} pending events of the {@link EventManager} and then asks the
 * {@link UiExecutor} to refresh the view. The simulation thread never touches the view: the
 * {@link Listener} is always called on the interface thread (with {@code Platform.runLater} in the real
 * application, see {@link FxUiExecutor}).
 * </p>
 * <p>
 * Refreshes are coalesced: while one refresh is waiting in the interface thread, the following cycles
 * do not post more, so a slow view cannot fill the JavaFX queue. The snapshot is built when the
 * refresh runs, so it always shows the latest state.
 * </p>
 * <p>
 * A task of the simulation that throws is reported once through {@link Listener#onError(String)}
 * (the same message is not repeated while it stays as the last error) and the simulation keeps running.
 * </p>
 * This class does not import JavaFX.
 */
public class SimulationRunner {

    /** Receives the updates of the simulation. Both methods are called on the interface thread. */
    public interface Listener {

        /** The simulation changed (a cycle finished or an order was applied). */
        void onUpdate(SimulationSnapshot snapshot);

        /** A task of the simulation failed; the simulation keeps running. */
        void onError(String message);
    }

    private final SimulationController simulation;
    private final EventManager events;
    private final UiExecutor ui;
    private final Listener listener;
    private final int maxEventsPerCycle;

    private final Object lock = new Object();
    private boolean refreshPending;
    private int processed;
    private SimulationEvent lastEvent;
    private String reportedError;

    /**
     * Registers the cycle task in the simulation. Nothing runs until {@link #start()}.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @param maxEventsPerCycle how many pending events are processed on each cycle at most
     * @throws SimulationControlException if an argument is null or {@code maxEventsPerCycle} is not positive
     */
    public SimulationRunner(SimulationController simulation, EventManager events, UiExecutor ui,
                            Listener listener, int maxEventsPerCycle) throws SimulationControlException {
        if (simulation == null || events == null || ui == null || listener == null) {
            throw new SimulationControlException(
                    "El controlador de simulación, el gestor de eventos, el ejecutor de la interfaz y el oyente no pueden ser nulos.");
        }
        if (maxEventsPerCycle <= 0) {
            throw new SimulationControlException(
                    "Los eventos por ciclo deben ser mayores que 0, pero fueron " + maxEventsPerCycle + ".");
        }
        this.simulation = simulation;
        this.events = events;
        this.ui = ui;
        this.listener = listener;
        this.maxEventsPerCycle = maxEventsPerCycle;
        simulation.registerTask(this::runCycle);
    }

    /** START: see {@link #send(SimulationOrder)}. Time and space: those of {@code send}. */
    public void start() throws SimulationControlException {
        send(SimulationOrder.START);
    }

    /** PAUSE: see {@link #send(SimulationOrder)}. Time and space: those of {@code send}. */
    public void pause() throws SimulationControlException {
        send(SimulationOrder.PAUSE);
    }

    /** RESUME: see {@link #send(SimulationOrder)}. Time and space: those of {@code send}. */
    public void resume() throws SimulationControlException {
        send(SimulationOrder.RESUME);
    }

    /** STOP: see {@link #send(SimulationOrder)}. Time and space: those of {@code send}. */
    public void stop() throws SimulationControlException {
        send(SimulationOrder.STOP);
    }

    /**
     * Applies an order to the simulation and, if it was accepted, refreshes the view so it shows
     * the new state. A rejected order does not change anything.
     * <p>Time: O(1) plus the cost of {@link SimulationController#sendOrder(SimulationOrder)}.
     * Space: O(1).</p>
     *
     * @throws SimulationControlException if the order is null or not valid in the current state
     */
    public void send(SimulationOrder order) throws SimulationControlException {
        simulation.sendOrder(order);
        requestRefresh();
    }

    /**
     * Builds the snapshot of the current state. It can be called from any thread (every read it
     * does is synchronized in the model).
     * <p>Time: O(1). Space: O(1).</p>
     */
    public SimulationSnapshot getSnapshot() {
        int processedCount;
        SimulationEvent last;
        synchronized (lock) {
            processedCount = processed;
            last = lastEvent;
        }
        Indicators indicators = events.getIndicators();
        return new SimulationSnapshot(simulation.getExecutionState(), simulation.getCycle(),
                events.getPendingCount(), processedCount, last, indicators);
    }

    /** Body of the cycle task, executed by the simulation thread. */
    private void runCycle() {
        try {
            for (int i = 0; i < maxEventsPerCycle; i++) {
                SimulationEvent event = events.processNextEvent();
                if (event == null) {
                    break;
                }
                synchronized (lock) {
                    processed++;
                    lastEvent = event;
                }
            }
        } finally {
            // Even if processing failed, the view must learn about it.
            requestRefresh();
        }
    }

    /** Posts one refresh to the interface thread unless one is already waiting. */
    private void requestRefresh() {
        synchronized (lock) {
            if (refreshPending) {
                return;
            }
            refreshPending = true;
        }
        try {
            ui.runOnUi(this::deliver);
        } catch (RuntimeException e) {
            synchronized (lock) {
                refreshPending = false;
            }
            throw e;
        }
    }

    /** Runs on the interface thread: builds the snapshot and notifies the listener. */
    private void deliver() {
        synchronized (lock) {
            // Cleared before reading the state, so a cycle that ends meanwhile posts a new refresh.
            refreshPending = false;
        }
        listener.onUpdate(getSnapshot());
        String error = simulation.getLastError();
        boolean isNew;
        synchronized (lock) {
            isNew = error != null && !error.equals(reportedError);
            if (isNew) {
                reportedError = error;
            }
        }
        if (isNew) {
            listener.onError(error);
        }
    }
}
