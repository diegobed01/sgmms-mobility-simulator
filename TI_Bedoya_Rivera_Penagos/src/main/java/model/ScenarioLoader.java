package model;

/**
 * Loads the visual resources of a scenario.
 * The JavaFX (or Swing) implementation is provided by the view layer; tests use a fake one,
 * so the navigation logic does not depend on the graphical library.
 */
public interface ScenarioLoader {

    /**
     * @param scenario scenario to load
     * @throws Exception if the scenario cannot be loaded
     */
    void load(Scenario scenario) throws Exception;
}
