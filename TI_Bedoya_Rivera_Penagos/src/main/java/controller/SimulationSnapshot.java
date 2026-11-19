package controller;

import model.ExecutionState;
import model.Indicators;
import model.SimulationEvent;

/**
 * Photo of the simulation that the controller hands to the view on every refresh. It is immutable,
 * so it can be built in one thread and read in another without locks.
 */
public final class SimulationSnapshot {

    private final ExecutionState state;
    private final int cycle;
    private final int pendingEvents;
    private final int processedEvents;
    private final SimulationEvent lastEvent;
    private final Indicators indicators;

    /**
     * @param lastEvent the last processed event, or null if none has been processed yet
     */
    public SimulationSnapshot(ExecutionState state, int cycle, int pendingEvents, int processedEvents,
                              SimulationEvent lastEvent, Indicators indicators) {
        this.state = state;
        this.cycle = cycle;
        this.pendingEvents = pendingEvents;
        this.processedEvents = processedEvents;
        this.lastEvent = lastEvent;
        this.indicators = indicators;
    }

    public ExecutionState getState() {
        return state;
    }

    public int getCycle() {
        return cycle;
    }

    public int getPendingEvents() {
        return pendingEvents;
    }

    public int getProcessedEvents() {
        return processedEvents;
    }

    /** @return the last processed event, or null if none has been processed yet. */
    public SimulationEvent getLastEvent() {
        return lastEvent;
    }

    public Indicators getIndicators() {
        return indicators;
    }

    /**
     * Text for the status line of the view.
     * Time: O(1). Space: O(1).
     */
    public String toStatusText() {
        String stateText;
        if (state == ExecutionState.RUNNING) {
            stateText = "en ejecución";
        } else if (state == ExecutionState.PAUSED) {
            stateText = "pausada";
        } else {
            stateText = "detenida";
        }
        StringBuilder text = new StringBuilder("Simulación ").append(stateText)
                .append(" | Ciclo: ").append(cycle)
                .append(" | Eventos pendientes: ").append(pendingEvents)
                .append(" | Procesados: ").append(processedEvents);
        if (indicators != null) {
            text.append(" | Incidentes activos: ").append(indicators.getTotalIncidents());
        }
        if (lastEvent != null) {
            text.append("\nÚltimo evento: ").append(lastEvent);
        }
        return text.toString();
    }
}
