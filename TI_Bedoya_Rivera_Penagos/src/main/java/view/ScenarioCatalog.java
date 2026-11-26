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
                return "Resumen de la ciudad e incidentes activos ordenados por prioridad. Se generan solos mientras la simulación corre.";
            case TRAFFIC_MAP:
                return "Mapa en vivo con el panel de despacho a la derecha: selecciona un incidente (en la lista o con clic en el mapa) y asígnalo o resuélvelo sin cambiar de pantalla.";
            default:
                return "Registra, consulta, asigna y resuelve incidentes con todos sus datos.";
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
