package model;

import exceptions.EmptyStructureException;
import exceptions.IncidentNotFoundException;
import exceptions.InvalidAssignmentException;
import exceptions.InvalidConfigurationException;
import exceptions.InvalidIncidentException;
import exceptions.InvalidMapException;
import exceptions.InvalidStatusTransitionException;
import model.structures.LinkedList;
import model.structures.Queue;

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
    /** Movements and management actions of the operator (RF-17). */
    private final OperatorHistory history = new OperatorHistory();
    /** Collisions between vehicles and congested zones that become accidents (RF-4). */
    private final AccidentDetector accidentDetector;
    private ScoreResult lastScore;
    /** Accidents caused by collisions in {@link #tick()}, waiting to be reported by {@link #detectCollisions()}. */
    private final LinkedList<Incident> collisionAccidents = new LinkedList<>();

    /** Maximum number of vehicles in a 3 x 3 zone before it counts as critical congestion. */
    public static final int ZONE_VEHICLE_LIMIT = 3;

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
        this.operator = new Operator(map, network.getMonitoringCenter(), history);
        this.incidents = new IncidentManager(map, clock, vehicles);
        this.dispatch = new DispatchManager(incidents, vehicles);
        dispatch.setEventQueue(events);
        dispatch.setRoadNetwork(network);
        dispatch.setResolutionListener(resolved -> {
            lastScore = scoreCalculator.calculateScore(resolved, operator, dispatch.getDispatchRecord(resolved.getId()));
            clearCrash(resolved);
        });
        this.corridors = new EmergencyCorridorService(network);
        this.mover = new VehicleMover(new RouteManager(map));
        this.accidentDetector = new AccidentDetector(map, ZONE_VEHICLE_LIMIT, network);
    }

    /**
     * Continues a saved simulation (RF-16): builds the city from the configuration (map, routes and
     * graph come from the JSON files) and puts back the saved vehicles, incidents, clock and score.
     * <p>Time: O(v + i log i). Space: O(V² + v + i).</p>
     *
     * @throws InvalidConfigurationException if the configuration or the state is missing
     */
    public static SimulationSystem fromSaved(SimulationConfig config, SimulationState state)
            throws InvalidConfigurationException {
        if (state == null) {
            throw new InvalidConfigurationException("No hay un estado guardado para continuar la simulación.");
        }
        SimulationSystem system = new SimulationSystem(config);
        system.clock.setSeconds(state.getCycle());
        for (Vehicle vehicle : state.getVehicles()) {
            system.vehicles.restoreVehicle(vehicle);
        }
        for (Incident incident : state.getActiveIncidents()) {
            system.incidents.restoreIncident(incident);
        }
        system.incidents.advanceNextIdNumber(state.getNextIdCounter());
        system.restoreCrashes();
        system.operator.addScore(state.getScore());
        system.history.recordAction(new OperatorAction(ActionType.MOVEMENT,
                "Simulación recuperada en el segundo " + state.getCycle()));
        return system;
    }

    /**
     * Everything needed to continue later (RF-16): score, current second, next incident ID, active
     * incidents and vehicles. Time O(i + v). Space O(i + v).
     */
    public synchronized SimulationState toState() {
        SimulationState state = new SimulationState();
        state.setScore(operator.getScore());
        state.setCycle(clock.getSeconds());
        state.setNextIdCounter(incidents.getNextIdNumber());
        state.setActiveIncidents(incidents.getActiveIncidents());
        state.setVehicles(vehicles.getAllVehicles());
        return state;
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
        Incident attended = dispatch.attendNext();
        record(ActionType.ASSIGN_VEHICLE, attended.getId(), attended.getAssignedVehicleId());
        return attended;
    }

    /** Manual dispatch chosen by the operator (it may be a worse vehicle than the suggested one). */
    public synchronized boolean assign(String vehicleId, String incidentId) {
        boolean assigned = dispatch.assignVehicle(vehicleId, incidentId, true);
        if (assigned) {
            record(ActionType.ASSIGN_VEHICLE, incidentId, vehicleId);
        }
        return assigned;
    }

    /**
     * The operator starts the attention by hand (the vehicle arrived): the incident goes IN_PROGRESS.
     *
     * @throws IncidentNotFoundException        if the incident does not exist
     * @throws InvalidStatusTransitionException if it has no vehicle or is not PENDING
     */
    public synchronized void startAttention(String incidentId)
            throws IncidentNotFoundException, InvalidStatusTransitionException {
        dispatch.startAttention(incidentId);
        record(ActionType.START_ATTENTION, incidentId, incidents.findIncidentById(incidentId).getAssignedVehicleId());
    }

    /**
     * Accidents of this second (RF-4). The collisions between vehicles (same cell or crossing each other)
     * were already registered by {@link #tick()} at the moment they happened, with severity HIGH; they are
     * returned here so the screen can show them. Besides, the {@link AccidentDetector} adds a congested zone
     * (MEDIUM) or two routes crossing a main road at the same time (LOW), unless there already is an active
     * accident in that cell.
     * <p>Time: O(n² + Z·n + r²) of the detector plus O(a·i) to skip repeated accidents. Space: O(a).</p>
     *
     * @return the accidents registered now (empty if none)
     */
    public synchronized LinkedList<Incident> detectCollisions() {
        LinkedList<Incident> created = new LinkedList<>();
        while (!collisionAccidents.isEmpty()) {
            created.addLast(collisionAccidents.removeFirst()); // already registered by tick()
        }
        for (AccidentReport report : accidentDetector.detect(vehicles.getAllVehicles())) {
            if (report.getCriterion() == AccidentCriterion.SAME_POSITION) {
                continue; // collisions are registered by tick() at the moment they happen
            }
            if (hasActiveAccidentAt(report.getPosition())) {
                continue;
            }
            try {
                created.addLast(incidents.registerIncident(IncidentType.ACCIDENT, report.getPosition(),
                        severityOf(report.getCriterion()), "Colisión: " + report.getDescription()));
            } catch (InvalidIncidentException e) {
                // a position that cannot hold an incident is skipped; the others are still registered
            }
        }
        return created;
    }

    /**
     * RF-4: two vehicles that end up in the same cell, or that cross each other (they swap cells in the
     * same second), cause an accident at once, in the same second of the simulation. Only a vehicle that
     * moved can cause it, and a vehicle that just reached its own incident does not (it is attending the
     * scene, not crashing). One accident per cell: if there is already an active accident there, nothing
     * new is registered and the vehicles wait for that one. The crashed vehicles cannot move or be assigned
     * until the accident is resolved.
     * <p>Time: O(v^2) for v vehicles. Space: O(v^2) for the pairs already crashed.</p>
     */
    private void registerCollisions(Vehicle[] fleet, Position[] before, boolean[] arrived) {
        boolean[][] crashed = new boolean[fleet.length][fleet.length]; // one accident per pair of vehicles
        for (int i = 0; i < fleet.length; i++) {
            Position now = fleet[i].getPosition();
            boolean moved = !now.equals(before[i]);
            if (!moved || arrived[i]) {
                continue;
            }
            for (int j = 0; j < fleet.length; j++) {
                if (j == i || crashed[i][j]) {
                    continue;
                }
                Position other = fleet[j].getPosition();
                boolean sameCell = other.equals(now);
                boolean crossed = other.equals(before[i]) && before[j].equals(now);
                if (sameCell || crossed) {
                    crashed[i][j] = true;
                    crashed[j][i] = true;
                    collide(fleet[i], fleet[j], now);
                    break;
                }
            }
        }
    }

    /**
     * Registers the accident of a collision and leaves both vehicles stopped where they crashed until it is
     * resolved. If the cell already has an active accident, the two vehicles wait for that one.
     */
    private void collide(Vehicle first, Vehicle second, Position cell) {
        Incident accident = activeAccidentAt(cell);
        if (accident == null) {
            try {
                accident = incidents.registerIncident(IncidentType.ACCIDENT, cell, Severity.HIGH,
                        COLLISION_PREFIX + first.getId() + " y " + second.getId() + COLLISION_MIDDLE + cell);
                collisionAccidents.addLast(accident);
            } catch (InvalidIncidentException e) {
                return; // a cell that cannot hold an incident is skipped
            }
        }
        dispatch.immobilize(first.getId(), accident.getId());
        dispatch.immobilize(second.getId(), accident.getId());
    }

    private static final String COLLISION_PREFIX = "Colisión: ";
    private static final String COLLISION_MIDDLE = " chocaron en ";

    private boolean hasActiveAccidentAt(Position position) {
        return activeAccidentAt(position) != null;
    }

    private Incident activeAccidentAt(Position position) {
        for (Incident incident : incidents.getActiveIncidents()) {
            if (incident.getType() == IncidentType.ACCIDENT && incident.getLocation().equals(position)) {
                return incident;
            }
        }
        return null;
    }

    /**
     * When an accident is resolved, the vehicles that crashed there can move again. The ones still standing
     * on the accident cell, and the ambulance that attended it, are moved to the closest free road cells next
     * to it (only through roads, never into a house, shop or obstacle), so the road is clear; a
     * vehicle that was going to an incident plans its route again from there. No vehicle is removed.
     * <p>Time: O(c·(W·H + v)) for c crashed vehicles on a W x H map, plus O(c·(V + E) log V) to replan.
     * Space: O(W·H) for the search.</p>
     */
    private void clearCrash(Incident accident) {
        LinkedList<String> freed = dispatch.release(accident.getId());
        if (freed.isEmpty()) {
            return;
        }
        String attendedBy = accident.getAssignedVehicleId();
        if (attendedBy != null && !freed.contains(attendedBy)) {
            freed.addLast(attendedBy); // the ambulance that attended the crash also leaves the road free
        }
        // first the vehicles that still have a call (they take the closest cells and plan their route), then
        // the others, which park off those routes so nobody crashes again when the trip goes on
        LinkedList<Vehicle> going = new LinkedList<>();
        for (String vehicleId : freed) {
            Vehicle vehicle = vehicles.findVehicleById(vehicleId);
            if (isEnRoute(vehicle)) {
                moveAside(vehicle, accident.getLocation(), going);
                replan(vehicle);
                going.addLast(vehicle);
            }
        }
        for (String vehicleId : freed) {
            Vehicle vehicle = vehicles.findVehicleById(vehicleId);
            if (!isEnRoute(vehicle)) {
                moveAside(vehicle, accident.getLocation(), going);
            }
        }
        network.updateCongestion(vehicles.getAllVehicles());
    }

    /** Moves the vehicle off the accident cell (a vehicle attending another incident there stays). */
    private void moveAside(Vehicle vehicle, Position accident, LinkedList<Vehicle> going) {
        if (!vehicle.getPosition().equals(accident) || vehicle.getStatus() == VehicleStatus.ATTENDING) {
            return;
        }
        Position free = closestFreeRoad(accident, going);
        if (free == null) {
            free = closestFreeRoad(accident, new LinkedList<>()); // every free cell is on a route: take the closest
        }
        if (free != null) {
            vehicle.setPosition(free);
        }
    }

    /** Whether the cell is on the part of the route still ahead of the vehicle (its legs are straight lines). */
    private static boolean isAhead(Position cell, Vehicle vehicle) {
        Position previous = null;
        for (Position step : vehicle.getPlannedRoute()) {
            if (previous != null && between(cell.getX(), previous.getX(), step.getX())
                    && between(cell.getY(), previous.getY(), step.getY())
                    && (previous.getX() == step.getX() || previous.getY() == step.getY())) {
                return true;
            }
            previous = step;
        }
        return false;
    }

    private static boolean between(int value, int a, int b) {
        return value >= Math.min(a, b) && value <= Math.max(a, b);
    }

    /**
     * Closest road cell to {@code from} without vehicles or active incidents and outside the routes of
     * {@code going}, searching outwards along the roads with BFS (the four cells next to the accident first).
     * Only road cells are visited, so a vehicle never jumps over an obstacle nor ends inside a house or shop.
     * <p>Time: O(W·H·(v + i)). Space: O(W·H).</p>
     *
     * @return the cell, or null if every reachable road cell is taken
     */
    private Position closestFreeRoad(Position from, LinkedList<Vehicle> going) {
        boolean[][] seen = new boolean[map.getHeight()][map.getWidth()];
        Queue<Position> pending = new Queue<>();
        pending.enqueue(from);
        seen[from.getY()][from.getX()] = true;
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!pending.isEmpty()) {
            Position cell = pending.dequeue();
            if (!cell.equals(from) && isFree(cell) && !onAnyRoute(cell, going)) {
                return cell;
            }
            for (int[] step : steps) {
                Position next = new Position(cell.getX() + step[0], cell.getY() + step[1]);
                if (map.isInside(next) && !seen[next.getY()][next.getX()] && network.isDrivable(next)) {
                    seen[next.getY()][next.getX()] = true;
                    pending.enqueue(next);
                }
            }
        }
        return null;
    }

    private static boolean onAnyRoute(Position cell, LinkedList<Vehicle> going) {
        for (Vehicle vehicle : going) {
            if (vehicle.getPlannedRoute() != null && isAhead(cell, vehicle)) {
                return true;
            }
        }
        return false;
    }

    private boolean isFree(Position cell) {
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (cell.equals(vehicle.getPosition())) {
                return false;
            }
        }
        for (Incident incident : incidents.getActiveIncidents()) {
            if (cell.equals(incident.getLocation())) {
                return false;
            }
        }
        return true;
    }

    /**
     * After loading a saved game the crashed vehicles wait again for their accident: the description of a
     * collision says which two vehicles caused it ("Colisión: A y B chocaron en (x, y)"). Time O(i). Space O(1).
     */
    private void restoreCrashes() {
        for (Incident incident : incidents.getActiveIncidents()) {
            String text = incident.getDescription();
            if (incident.getType() != IncidentType.ACCIDENT || text == null || !text.startsWith(COLLISION_PREFIX)
                    || !text.contains(COLLISION_MIDDLE)) {
                continue;
            }
            String[] pair = text.substring(COLLISION_PREFIX.length(), text.indexOf(COLLISION_MIDDLE)).split(" y ");
            for (String vehicleId : pair) {
                if (pair.length == 2 && vehicles.existsVehicle(vehicleId)) {
                    dispatch.immobilize(vehicleId, incident.getId());
                }
            }
        }
    }

    /** @return the accident the vehicle is waiting for after crashing, or null if it can move (RF-4). */
    public synchronized String getBlockingAccident(String vehicleId) {
        return dispatch.getBlockingAccident(vehicleId);
    }

    private static Severity severityOf(AccidentCriterion criterion) {
        switch (criterion) {
            case SAME_POSITION:
                return Severity.HIGH;
            case CRITICAL_CONGESTION:
                return Severity.MEDIUM;
            default:
                return Severity.LOW;
        }
    }

    private void record(ActionType type, String incidentId, String vehicleId) {
        history.recordAction(new OperatorAction(type, incidentId, vehicleId, clock.getSeconds()));
    }

    /** @return the history of movements and actions of the operator (RF-17). */
    public OperatorHistory getHistory() {
        return history;
    }

    /** @return the last action of the operator in words, or a message if there is none yet. */
    public synchronized String getLastActionText() {
        return history.getSize() == 0 ? "Todavía no hay acciones del operador."
                : history.getLastAction().getDescription();
    }

    /**
     * One simulation second: the clock advances, every EN_ROUTE vehicle moves one cell along its
     * planned route and, when it reaches the incident, the attention starts. Two vehicles that meet in the
     * same cell or cross each other cause an accident right away (RF-4) and stay stopped there until it is
     * resolved. Then the congestion of the roads is
     * recalculated from the new positions (RF29).
     * <p>Time: best O(v + E) when no vehicle is moving (only the congestion is recalculated); average
     * O(v·L + E) with L the length of the routes (each moving vehicle finds its next cell); worst
     * O(v·L + E + V³) if the network changed and the response matrix is recomputed by the next query.
     * Space: O(Z) for the congestion counters.</p>
     */
    public synchronized void tick() {
        clock.advance(1);
        LinkedList<Vehicle> all = vehicles.getAllVehicles();
        Vehicle[] fleet = new Vehicle[all.size()];
        Position[] before = new Position[fleet.length];
        boolean[] arrived = new boolean[fleet.length];
        int n = 0;
        for (Vehicle vehicle : all) {
            fleet[n] = vehicle;
            before[n] = vehicle.getPosition();
            n++;
        }
        for (int i = 0; i < fleet.length; i++) {
            Vehicle vehicle = fleet[i];
            if (vehicle.getStatus() != VehicleStatus.EN_ROUTE || vehicle.getPlannedRoute() == null) {
                continue;
            }
            Position position = dispatch.isImmobilized(vehicle.getId())
                    ? vehicle.getPosition() // a vehicle that crashed waits until its accident is resolved
                    : mover.stepOneCell(vehicle, vehicle.getPlannedRoute());
            Incident target = incidents.findIncidentById(vehicle.getAssignedIncidentId());
            if (position.equals(target.getLocation())) {
                arrived[i] = true;
                if (target.getStatus() == IncidentStatus.PENDING) {
                    dispatch.startAttention(target.getId());
                }
            }
        }
        registerCollisions(fleet, before, arrived);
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
        Incident resolved = dispatch.resolveIncident(incidentId);
        record(ActionType.RESOLVE_INCIDENT, incidentId, resolved.getAssignedVehicleId());
        return lastScore;
    }

    /** @return the score of the last resolved incident, or null. */
    public synchronized ScoreResult getLastScore() {
        return lastScore;
    }

    // ------------------------------------------------------------ network

    /**
     * Blocks a road in both representations of the graph (RF31). The vehicles en route whose remaining
     * route crosses it plan a new one with Dijkstra from where they are (RF32); if the incident can no
     * longer be reached, the vehicle waits where it is until the road opens again.
     * <p>Time: O(E) to remove the edge plus O(v·L + k·(V + E) log V) for v vehicles with routes of
     * length L, k of them replanned. Space: O(V + E).</p>
     *
     * @return how many vehicles changed their route
     * @throws InvalidMapException if no road joins the two cells
     */
    public synchronized int blockRoad(Position a, Position b) throws InvalidMapException {
        network.blockRoad(a, b);
        int rerouted = 0;
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (isEnRoute(vehicle) && remainingRouteUses(vehicle, a, b)) {
                replan(vehicle);
                rerouted++;
            }
        }
        return rerouted;
    }

    /**
     * Unblocks a road (RF31). The vehicles that were waiting because their incident was unreachable
     * plan their route again.
     * <p>Time: O(deg) plus O(k·(V + E) log V) for k waiting vehicles. Space: O(V + E).</p>
     */
    public synchronized void unblockRoad(Position a, Position b) throws InvalidMapException {
        network.unblockRoad(a, b);
        for (Vehicle vehicle : vehicles.getAllVehicles()) {
            if (isEnRoute(vehicle) && !routeEndsAtIncident(vehicle)) {
                replan(vehicle);
            }
        }
    }

    private static boolean isEnRoute(Vehicle vehicle) {
        return vehicle.getStatus() == VehicleStatus.EN_ROUTE && vehicle.getPlannedRoute() != null
                && vehicle.getAssignedIncidentId() != null;
    }

    /** Whether the part of the route still ahead of the vehicle goes through the road a-b. */
    private static boolean remainingRouteUses(Vehicle vehicle, Position a, Position b) {
        boolean ahead = false;
        Position previous = null;
        for (Position step : vehicle.getPlannedRoute()) {
            if (!ahead && step.equals(vehicle.getPosition())) {
                ahead = true;
            } else if (ahead && ((previous.equals(a) && step.equals(b)) || (previous.equals(b) && step.equals(a)))) {
                return true;
            }
            previous = step;
        }
        return false;
    }

    private boolean routeEndsAtIncident(Vehicle vehicle) {
        LinkedList<Position> route = vehicle.getPlannedRoute();
        Incident target = incidents.findIncidentById(vehicle.getAssignedIncidentId());
        return !route.isEmpty() && route.get(route.size() - 1).equals(target.getLocation());
    }

    /** Dijkstra again from the current cell; an unreachable incident leaves the vehicle waiting. */
    private void replan(Vehicle vehicle) {
        Incident target = incidents.findIncidentById(vehicle.getAssignedIncidentId());
        LeastCostRoute route = network.findLeastCostRoute(vehicle.getPosition(), target.getLocation());
        LinkedList<Position> plan = route.getRoute();
        if (!route.isReachable()) {
            plan = new LinkedList<>();
            plan.addLast(vehicle.getPosition());
        }
        vehicle.setPlannedRoute(plan);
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
     * <p>Time: best and average O(i + v) while the network does not change (BFS and matrix cached, O(1)
     * per incident); worst O(i + v + V³) after a change of the network (Floyd-Warshall runs again).
     * Space: O(1) besides the caches.</p>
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
