package model;

import exceptions.EmptyStructureException;
import exceptions.IncidentNotFoundException;
import exceptions.InvalidAssignmentException;
import exceptions.InvalidConfigurationException;
import exceptions.InvalidMapException;
import exceptions.InvalidStatusTransitionException;
import model.structures.LinkedList;

/**
 * The whole SGMMS model working together (system facade). It builds every component from one
 * {@link SimulationConfig} and connects them, so the view (or a system test) drives the simulation
 * through a single object:
 * <ul>
 *   <li>city graph validated with BFS at load time (CyED RF29, RF30);</li>
 *   <li>incidents in the hash table, BST, heap and dispatch queue (RF23, RF26, RF27);</li>
 *   <li>vehicles by ID (RF25); suggestion with the Floyd-Warshall matrix (RF28, RF33) and dispatch route
 *       with Dijkstra (RF32);</li>
 *   <li>one {@link #tick()} per simulation second: EN_ROUTE vehicles advance one segment of their
 *       planned route, the attention starts when they arrive and the congestion is recalculated (RF29);</li>
 *   <li>resolution scored with the routing rule (RF-14, RF35); blocked roads and isolated incidents with
 *       DFS (RF31); Prim/Kruskal corridors (RF34); indicators (RF-13, RF30, RF33a); events (RF24);
 *       the operator with its stack of movements (RF21).</li>
 * </ul>
 * <p>Methods are synchronized: the simulation thread calls tick while the view calls the rest.</p>
 */
public class SimulationSystem {

    private final CityMap map;
    private final RoadNetworkAnalyzer network;
    private final SimulationClock clock = new SimulationClock();
    private final VehicleManager vehicles;
    private final IncidentManager incidents;
    private final DispatchManager dispatch;
    private final SimulationEventQueue events = new SimulationEventQueue();
    private final ScoreCalculator scoreCalculator = new ScoreCalculator();
    private final IndicatorService indicators = new IndicatorService();
    private final EmergencyCorridorService corridors;
    private final Operator operator;
    private final VehicleMover mover;
    private ScoreResult lastScore;

    /**
     * Builds and connects every component.
     * <p>Time: O(v) to register the v vehicles (O(1) average each) plus building the components.
     * Space: O(V² + v).</p>
     *
     * @throws InvalidConfigurationException if the configuration is null or has no city graph
     *                                       (it must come from {@link ConfigLoader#loadAll})
     */
    public SimulationSystem(SimulationConfig config) throws InvalidConfigurationException {
        if (config == null || config.getNetwork() == null) {
            throw new InvalidConfigurationException(
                    "La simulación necesita una configuración cargada con su red vial (ConfigLoader.loadAll).");
        }
        this.map = config.getMap();
        this.network = config.getNetwork();
        this.vehicles = new VehicleManager(map);
        for (Vehicle v : config.getVehicles()) {
            vehicles.registerVehicle(v.getId(), v.getType(), v.getPosition());
        }
        this.operator = new Operator(map, network.getMonitoringCenter());
        this.incidents = new IncidentManager(map, clock, vehicles);
        this.dispatch = new DispatchManager(incidents, vehicles);
        dispatch.setEventQueue(events);
        dispatch.setRoadNetwork(network);
        dispatch.setResolutionListener(resolved -> lastScore = scoreCalculator.calculateScore(
                resolved, operator, dispatch.getDispatchRecord(resolved.getId())));
        this.corridors = new EmergencyCorridorService(network);
        this.mover = new VehicleMover(new RouteManager(map));
    }

    /**
     * Loads the three JSON files (RF-15) and builds the system.
     *
     * @throws InvalidConfigurationException if a file is invalid
     * @throws InvalidMapException           if some zone is not reachable from the Monitoring Center (RF30)
     */
    public static SimulationSystem fromFiles(String mapPath, String routesPath, String vehiclesPath)
            throws InvalidConfigurationException, InvalidMapException {
        return new SimulationSystem(new ConfigLoader().loadAll(mapPath, routesPath, vehiclesPath));
    }

    // ------------------------------------------------------------ incidents and dispatch

    /** Registers a new incident at the current second (RF-3). Time O(log n) average. */
    public synchronized Incident reportIncident(IncidentType type, Position location, Severity severity,
                                                String description) {
        return incidents.registerIncident(type, location, severity, description);
    }

    /**
     * Attends the most urgent incident with the closest compatible vehicle by graph distance and plans
     * its Dijkstra route.
     * <p>Time: O(v log v) for the suggestion + O((V + E) log V) for the route; + O(V³) once after a
     * change of the network. Space: O(v + V).</p>
     *
     * @throws EmptyStructureException    if there are no active incidents
     * @throws InvalidAssignmentException if no vehicle can reach and attend the most urgent incident
     */
    public synchronized Incident dispatchNext() throws EmptyStructureException, InvalidAssignmentException {
        return dispatch.attendNext();
    }

    /** Manual dispatch chosen by the operator (it may be a worse vehicle than the suggested one). */
    public synchronized boolean assign(String vehicleId, String incidentId) {
        return dispatch.assignVehicle(vehicleId, incidentId, true);
    }

    /**
     * One simulation second: the clock advances, every EN_ROUTE vehicle moves one segment of its
     * planned route and, when it reaches the incident, the attention starts; then the congestion of the
     * roads is recalculated from the new positions (RF29).
     * <p>Time: O(v·L + E) with L the length of the routes. Best case O(v + E) when no vehicle is
     * moving. Space: O(Z) for the congestion counters.</p>
     */
    public synchronized void tick() {
        clock.advance(1);
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (vehicle.getStatus() != VehicleStatus.EN_ROUTE || vehicle.getPlannedRoute() == null) {
                continue;
            }
            Position position = mover.advance(vehicle, vehicle.getPlannedRoute());
            Incident target = incidents.findIncidentById(vehicle.getAssignedIncidentId());
            if (position.equals(target.getLocation()) && target.getStatus() == IncidentStatus.PENDING) {
                dispatch.startAttention(target.getId());
            }
        }
        network.updateCongestion(vehicles.getAllVehicles());
    }

    /**
     * Resolves an incident being attended; the score is calculated with the routing rule (RF35).
     *
     * @return the score obtained
     * @throws IncidentNotFoundException        if the incident does not exist
     * @throws InvalidStatusTransitionException if it is not IN_PROGRESS
     */
    public synchronized ScoreResult resolve(String incidentId)
            throws IncidentNotFoundException, InvalidStatusTransitionException {
        dispatch.resolveIncident(incidentId);
        return lastScore;
    }

    /** @return the score of the last resolved incident, or null. */
    public synchronized ScoreResult getLastScore() {
        return lastScore;
    }

    // ------------------------------------------------------------ network

    /** Blocks a road in both representations of the graph (RF31). */
    public synchronized void blockRoad(Position a, Position b) throws InvalidMapException {
        network.blockRoad(a, b);
    }

    /** Unblocks a road (RF31). */
    public synchronized void unblockRoad(Position a, Position b) throws InvalidMapException {
        network.unblockRoad(a, b);
    }

    /**
     * Active incidents left in a component without AVAILABLE vehicles (RF31, DFS).
     * <p>Time: O(V + E + i + v). Space: O(V).</p>
     */
    public synchronized LinkedList<Incident> getIsolatedIncidents() {
        return network.findIsolatedIncidents(incidents.getActiveIncidents(), vehicles.getAllVehicles());
    }

    // ------------------------------------------------------------ indicators

    /**
     * Recalculates every indicator of the Monitoring Center (RF-13, RF30, RF33a).
     * <p>Time: O(i + v) while the network does not change. Space: O(1).</p>
     */
    public synchronized Indicators refreshIndicators() {
        indicators.refresh(incidents.getActiveIncidents(), vehicles.getAllVehicles(), operator.getScore(),
                network, dispatch.getResponseMatrix());
        return indicators.getIndicators();
    }

    /** @return the last calculated indicators. Time O(1). */
    public synchronized Indicators getIndicators() {
        return indicators.getIndicators();
    }

    // ------------------------------------------------------------ components

    public CityMap getMap() {
        return map;
    }

    public RoadNetworkAnalyzer getNetwork() {
        return network;
    }

    public VehicleManager getVehicleManager() {
        return vehicles;
    }

    public IncidentManager getIncidentManager() {
        return incidents;
    }

    public DispatchManager getDispatchManager() {
        return dispatch;
    }

    public EmergencyCorridorService getCorridorService() {
        return corridors;
    }

    public Operator getOperator() {
        return operator;
    }

    public SimulationClock getClock() {
        return clock;
    }

    public SimulationEventQueue getEvents() {
        return events;
    }
}
