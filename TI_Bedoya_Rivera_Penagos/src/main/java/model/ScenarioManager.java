package model;

import exceptions.NavigationException;

/**
 * Keeps track of the current scenario and handles navigation between scenarios (RF-1).
 * If a scenario cannot be loaded the current one is kept and the application does not close.
 */
public class ScenarioManager {

    private final ScenarioLoader loader;
    private Scenario currentScenario = Scenario.MONITORING_CENTER;

    /** Creates a manager whose loader does nothing (useful before the view layer exists). */
    public ScenarioManager() {
        this(scenario -> { });
    }

    public ScenarioManager(ScenarioLoader loader) {
        if (loader == null) {
            throw new IllegalArgumentException("El cargador de escenarios no puede ser nulo");
        }
        this.loader = loader;
    }

    /**
     * @return the scenario currently shown. Time O(1), space O(1).
     */
    public Scenario getCurrentScenario() {
        return currentScenario;
    }

    /**
     * Navigates to a scenario. The current scenario only changes if the target loads correctly.
     * <p>Time: best O(1), average O(1), worst O(1) plus the cost of the loader. Space: O(1).</p>
     *
     * @param target destination scenario
     * @throws NavigationException if the target is null or cannot be loaded
     */
    public void navigateTo(Scenario target) throws NavigationException {
        if (target == null) {
            throw new NavigationException("El escenario destino no puede ser nulo.");
        }
        try {
            loader.load(target);
        } catch (Exception e) {
            String cause = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            throw new NavigationException("No se pudo cargar el escenario " + target + ": " + cause, e);
        }
        currentScenario = target;
    }

    /**
     * Returns to the Monitoring Center from any scenario. Doing it while already there changes nothing.
     * <p>Time: O(1) plus the loader. Space: O(1).</p>
     *
     * @throws NavigationException if the Monitoring Center cannot be loaded
     */
    public void returnToMonitoringCenter() throws NavigationException {
        if (currentScenario != Scenario.MONITORING_CENTER) {
            navigateTo(Scenario.MONITORING_CENTER);
        }
    }
}
