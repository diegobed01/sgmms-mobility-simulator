package model;

import model.structures.LinkedList;

import java.io.Serializable;

/**
 * Initial configuration of a simulation loaded from the three JSON files (RF-15): the city map, the
 * routes between zones (the edges of the city graph, RF29) and the attention vehicles.
 */
public class SimulationConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    private final CityMap map;
    private final LinkedList<Route> routes;
    private final LinkedList<Vehicle> vehicles;

    public SimulationConfig(CityMap map, LinkedList<Route> routes, LinkedList<Vehicle> vehicles) {
        this.map = map;
        this.routes = routes;
        this.vehicles = vehicles;
    }

    public CityMap getMap() {
        return map;
    }

    public LinkedList<Route> getRoutes() {
        return routes;
    }

    public LinkedList<Vehicle> getVehicles() {
        return vehicles;
    }

    /** @return the city graph built and validated at load time (CyED RF29/RF30). Not implemented yet. */
    public RoadNetworkAnalyzer getNetwork() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** @return the cell of the Monitoring Center. Not implemented yet. */
    public Position getMonitoringCenter() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
