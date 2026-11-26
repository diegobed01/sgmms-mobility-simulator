package model;

import exceptions.SimulationControlException;
import model.structures.LinkedList;

/**
 * Runs the simulation cycles in a background thread and controls its execution (RF-20).
 * <p>
 * Order of the states: {@code STOPPED -START-> RUNNING <-PAUSE/RESUME-> PAUSED -STOP-> STOPPED}
 * (STOP is also valid from RUNNING). An order that does not correspond to the current state is
 * rejected with a {@link SimulationControlException} and the state does not change.
 * </p>
 * <p>
 * While the simulation is RUNNING, the simulation thread executes every registered task once per
 * cycle and then waits the cycle interval. A task that throws does not stop the thread nor the
 * other tasks: the error is kept and can be read with {@link #getLastError()} so the controller of
 * the view can show it. This class does not import JavaFX (MVC): the view is updated by whoever
 * registers the tasks (with {@code Platform.runLater} in the view controller).
 * </p>
 * <p>
 * All the state is guarded by one lock, and the tasks run outside of it, so a task may call
 * {@link #sendOrder(SimulationOrder)} without blocking the controller.
 * </p>
 */
public class SimulationController {

    private static final long STOP_WAIT_MS = 2000;

    private final int cycleIntervalMs;
    private final Object lock = new Object();
    private final LinkedList<Runnable> tasks = new LinkedList<>();

    private ExecutionState state = ExecutionState.STOPPED;
    private Thread worker;
    private int generation;
    private int cycle;
    private String lastError;

    /**
     * Creates a stopped simulation. No thread is started until the START order.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @param cycleIntervalMs milliseconds between two cycles
     * @throws SimulationControlException if the interval is not positive
     */
    public SimulationController(int cycleIntervalMs) throws SimulationControlException {
        if (cycleIntervalMs <= 0) {
            throw new SimulationControlException(
                    "El intervalo del ciclo debe ser mayor que 0 ms, pero fue " + cycleIntervalMs + ".");
        }
        this.cycleIntervalMs = cycleIntervalMs;
    }

    /**
     * Registers a task that is executed on every cycle while the simulation is RUNNING.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @throws SimulationControlException if the task is null
     */
    public void registerTask(Runnable task) throws SimulationControlException {
        if (task == null) {
            throw new SimulationControlException("La tarea de simulación no puede ser nula.");
        }
        synchronized (lock) {
            tasks.addLast(task);
        }
    }

    /**
     * Applies an order to the simulation. START creates the simulation thread; STOP ends it in an
     * orderly way (waits up to two seconds for it to finish, unless the caller is that same thread).
     * <p>Time: O(1) for PAUSE and RESUME; START and STOP also pay for creating or joining the thread.
     * Space: O(1).</p>
     *
     * @throws SimulationControlException if the order is null or not valid in the current state
     *                                    (START only from STOPPED, PAUSE only from RUNNING, RESUME only
     *                                    from PAUSED, STOP from RUNNING or PAUSED)
     */
    public void sendOrder(SimulationOrder order) throws SimulationControlException {
        if (order == null) {
            throw new SimulationControlException("La orden de simulación no puede ser nula.");
        }
        Thread toJoin = null;
        synchronized (lock) {
            switch (order) {
                case START:
                    requireState(order, ExecutionState.STOPPED);
                    state = ExecutionState.RUNNING;
                    generation++;
                    int myGeneration = generation;
                    worker = new Thread(() -> runCycles(myGeneration), "sgmms-simulation");
                    worker.setDaemon(true);
                    worker.start();
                    break;
                case PAUSE:
                    requireState(order, ExecutionState.RUNNING);
                    state = ExecutionState.PAUSED;
                    break;
                case RESUME:
                    requireState(order, ExecutionState.PAUSED);
                    state = ExecutionState.RUNNING;
                    break;
                case STOP:
                    if (state == ExecutionState.STOPPED) {
                        throw new SimulationControlException("No se puede aplicar STOP: la simulación ya está detenida.");
                    }
                    state = ExecutionState.STOPPED;
                    toJoin = worker;
                    break;
                default:
                    throw new SimulationControlException("Orden de simulación desconocida: " + order + ".");
            }
            lock.notifyAll();
        }
        if (toJoin != null && toJoin != Thread.currentThread()) {
            try {
                toJoin.join(STOP_WAIT_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** @return the current state of the simulation. Time O(1). */
    public ExecutionState getExecutionState() {
        synchronized (lock) {
            return state;
        }
    }

    /** @return true while the simulation thread is alive (it also is while PAUSED). Time O(1). */
    public boolean areThreadsAlive() {
        synchronized (lock) {
            return worker != null && worker.isAlive();
        }
    }

    /** @return how many cycles have been completed while RUNNING. Time O(1). */
    public int getCycle() {
        synchronized (lock) {
            return cycle;
        }
    }

    /** @return the message of the last error thrown by a task, or null if there has been none. Time O(1). */
    public String getLastError() {
        synchronized (lock) {
            return lastError;
        }
    }

    private void requireState(SimulationOrder order, ExecutionState required) throws SimulationControlException {
        if (state != required) {
            throw new SimulationControlException("No se puede aplicar " + order + " con la simulación en estado "
                    + state + "; se requiere " + required + ".");
        }
    }

    /** Body of the simulation thread. It ends when the simulation is stopped or a newer thread replaced it. */
    private void runCycles(int myGeneration) {
        try {
            while (true) {
                LinkedList<Runnable> snapshot = new LinkedList<>();
                synchronized (lock) {
                    while (state == ExecutionState.PAUSED && generation == myGeneration) {
                        lock.wait();
                    }
                    if (state == ExecutionState.STOPPED || generation != myGeneration) {
                        return;
                    }
                    for (Runnable task : tasks) {
                        snapshot.addLast(task);
                    }
                }
                for (Runnable task : snapshot) {
                    try {
                        task.run();
                    } catch (Throwable error) {
                        recordError(error);
                    }
                }
                synchronized (lock) {
                    if (state == ExecutionState.RUNNING && generation == myGeneration) {
                        cycle++;
                    }
                    long deadline = System.currentTimeMillis() + cycleIntervalMs;
                    long remaining = cycleIntervalMs;
                    while (state == ExecutionState.RUNNING && generation == myGeneration && remaining > 0) {
                        lock.wait(remaining);
                        remaining = deadline - System.currentTimeMillis();
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void recordError(Throwable error) {
        String detail = error.getMessage() == null || error.getMessage().trim().isEmpty()
                ? "sin mensaje" : error.getMessage();
        synchronized (lock) {
            lastError = "Error en una tarea de la simulación (" + error.getClass().getSimpleName() + "): " + detail;
        }
    }
}
