package view;

import model.Scenario;

/**
 * What the operator sees in each scenario (RF-1): its title, a short description and the FXML file
 * that draws it. The Monitoring Center has no FXML of its own: its content is the list of incidents by
 * priority, built by the scenario screen. It does not use JavaFX, so it is tested with plain JUnit.
 */
public final class ScenarioCatalog {

    private ScenarioCatalog() {
    }

    /**
     * @throws IllegalArgumentException if the scenario is null
     */
    public static String title(Scenario scenario) {
        switch (require(scenario)) {
            case MONITORING_CENTER:
                return "Centro de Monitoreo";
            case TRAFFIC_MAP:
                return "Mapa de tráfico";
            default:
                return "Panel de incidentes";
        }
    }

    /**
     * @throws IllegalArgumentException if the scenario is null
     */
    public static String description(Scenario scenario) {
        switch (require(scenario)) {
            case MONITORING_CENTER:
                return "Incidentes activos ordenados por prioridad. Se generan solos mientras la simulación corre.";
            case TRAFFIC_MAP:
                return "Mueve al operador con W, A, S, D o las flechas. U deshace el último movimiento.";
            default:
                return "Registra, consulta y actualiza incidentes.";
        }
    }

    /**
     * FXML resource of the scenario, or null if the scenario screen builds it itself.
     *
     * @throws IllegalArgumentException if the scenario is null
     */
    public static String fxml(Scenario scenario) {
        switch (require(scenario)) {
            case MONITORING_CENTER:
                return null;
            case TRAFFIC_MAP:
                return "/fxml/map-view.fxml";
            default:
                return "/fxml/incident-view.fxml";
        }
    }

    private static Scenario require(Scenario scenario) {
        if (scenario == null) {
            throw new IllegalArgumentException("El escenario no puede ser nulo.");
        }
        return scenario;
    }
}
