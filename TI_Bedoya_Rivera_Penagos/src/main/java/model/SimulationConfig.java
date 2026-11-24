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
}
