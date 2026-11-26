package model;

import model.structures.LinkedList;

import java.io.Serializable;

/**
 * Initial configuration of a simulation loaded from the three JSON files (RF-15): the city map, the
 * routes between zones (the edges of the city graph, RF29) and the attention vehicles.
 * <p>When it comes from {@link ConfigLoader#loadAll}, it also carries the city graph already built and
 * validated with BFS from the Monitoring Center (CyED RF30).</p>
 */
public class SimulationConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    private final CityMap map;
    private final LinkedList<Route> routes;
    private final LinkedList<Vehicle> vehicles;
    private final transient RoadNetworkAnalyzer network; // rebuilt from map + routes, not serialized
    private final Position monitoringCenter;

    public SimulationConfig(CityMap map, LinkedList<Route> routes, LinkedList<Vehicle> vehicles) {
        this(map, routes, vehicles, null);
    }

    /** Configuration with the validated city graph (CyED RF29/RF30). */
    public SimulationConfig(CityMap map, LinkedList<Route> routes, LinkedList<Vehicle> vehicles,
                            RoadNetworkAnalyzer network) {
        this.map = map;
        this.routes = routes;
        this.vehicles = vehicles;
        this.network = network;
        this.monitoringCenter = network == null ? null : network.getMonitoringCenter();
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

    /** @return the city graph built and validated at load time (CyED RF29/RF30), or null. */
    public RoadNetworkAnalyzer getNetwork() {
        return network;
    }

    /** @return the cell of the Monitoring Center, or null without network. */
    public Position getMonitoringCenter() {
        return monitoringCenter;
    }
}
