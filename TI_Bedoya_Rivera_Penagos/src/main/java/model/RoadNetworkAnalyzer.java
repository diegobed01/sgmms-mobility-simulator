package model;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import model.structures.AdjacencyListGraph;
import model.structures.AdjacencyMatrixGraph;
import model.structures.BfsResult;
import model.structures.DfsResult;
import model.structures.HashTable;
import model.structures.IGraph;
import model.structures.LinkedList;
import model.structures.ShortestPaths;

/**
 * Graph view of the city (RF29). The 2D map keeps the matrix for the view, and this class keeps the
 * same city as a weighted undirected {@code Graph<Position>} for the analysis:
 * <ul>
 *   <li>every walkable cell is a vertex;</li>
 *   <li>every road segment is an edge whose weight is {@code baseDistance x congestionFactor}. By
 *       default every pair of 4-adjacent cells where at least one is a road cell (ROAD or MAIN_ROAD) is a
 *       road of base distance 1: vehicles drive only on roads, and a house or shop is only joined to the
 *       roads next to it, so it can be the destination of an incident but never a shortcut. The routes
 *       file can change those distances or add longer straight segments made only of road cells.</li>
 * </ul>
 * <p>The graph is kept in two representations (dual representation, technical requirement 15):
 * adjacency lists, O(V + E) space, for BFS, DFS, Dijkstra, Prim and Kruskal; and an adjacency matrix,
 * O(V²) space, for Floyd-Warshall. Every change of a road is applied to both.</p>
 */
public class RoadNetworkAnalyzer {

    /** Congestion added to a road for each vehicle in its zone (RF29). */
    public static final double CONGESTION_STEP = 0.5;

    private final CityMap map;
    private final Position monitoringCenter;
    private final AdjacencyListGraph<Position> graph = new AdjacencyListGraph<>();
    private final AdjacencyMatrixGraph<Position> matrix = new AdjacencyMatrixGraph<>();
    private final HashTable<Road, Road> roads = new HashTable<>();
    private final HashTable<Road, Road> blocked = new HashTable<>();
    private BfsResult<Position> coverage; // BFS from the centre; null when the topology changed
    private int topologyVersion;          // grows every time a road is blocked or unblocked
    private int revision;                 // grows on every change of a weight or of the topology

    /**
     * Builds the network from the map: one vertex per walkable cell and one road of base distance 1
     * between every pair of 4-adjacent walkable cells.
     * <p>Time O(W·H) (plus O(V²) to fill the matrix). Space O(V²) for the matrix, O(V + E) for the lists.</p>
     *
     * @param monitoringCenter cell of the Monitoring Center (must be walkable)
     * @throws InvalidMapException      if the map is null
     * @throws InvalidPositionException if the Monitoring Center is not a walkable cell
     */
    public RoadNetworkAnalyzer(CityMap map, Position monitoringCenter) throws InvalidMapException, InvalidPositionException {
        if (map == null) {
            throw new InvalidMapException("El mapa a analizar no puede ser nulo.");
        }
        if (!map.isWalkable(monitoringCenter)) {
            throw new InvalidPositionException("El Centro de Monitoreo " + monitoringCenter + " debe estar en una celda transitable.");
        }
        this.map = map;
        this.monitoringCenter = monitoringCenter;
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.isWalkable(x, y)) {
                    Position cell = new Position(x, y);
                    graph.addVertex(cell);
                    matrix.addVertex(cell);
                }
            }
        }
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (!map.isWalkable(x, y)) {
                    continue;
                }
                Position cell = new Position(x, y);
                Position right = new Position(x + 1, y);
                Position down = new Position(x, y + 1);
                // A vehicle only drives on road cells: a house or a shop is joined to the roads next to it
                // (so it can be the destination of an incident) but never to another house or shop.
                if (map.isWalkable(right) && (isDrivable(cell) || isDrivable(right))) {
                    addGridRoad(cell, right);
                }
                if (map.isWalkable(down) && (isDrivable(cell) || isDrivable(down))) {
                    addGridRoad(cell, down);
                }
            }
        }
    }

    /**
     * Builds the network from the map and applies the routes loaded from JSON (RF29): a route between
     * adjacent cells sets the base distance of that road; a route between non-adjacent cells adds a
     * new road segment.
     * <p>Time O(W·H + R). Space as the other constructor.</p>
     *
     * @throws InvalidMapException if the list is null or a route references a zone that does not exist
     *                             ("La ruta referencia una zona inexistente") or has a non-positive distance
     */
    public RoadNetworkAnalyzer(CityMap map, Position monitoringCenter, LinkedList<Route> routes)
            throws InvalidMapException, InvalidPositionException {
        this(map, monitoringCenter);
        if (routes == null) {
            throw new InvalidMapException("La lista de rutas no puede ser nula.");
        }
        for (Route route : routes) {
            if (route == null || !map.isWalkable(route.getOrigin()) || !map.isWalkable(route.getDestination())
                    || route.getOrigin().equals(route.getDestination())) {
                throw new InvalidMapException("La ruta referencia una zona inexistente: "
                        + (route == null ? "null" : route.getOrigin() + " -> " + route.getDestination()) + ".");
            }
            if (!runsOnRoads(route.getOrigin(), route.getDestination())) {
                throw new InvalidMapException("La ruta " + route.getOrigin() + " -> " + route.getDestination()
                        + " debe ir en línea recta y solo por celdas de vía (no puede atravesar casas, comercios"
                        + " ni obstáculos).");
            }
            if (!(route.getDistance() > 0) || Double.isInfinite(route.getDistance())) {
                throw new InvalidMapException("La ruta " + route.getOrigin() + " -> " + route.getDestination()
                        + " debe tener una distancia positiva.");
            }
            Road road = roads.get(new Road(route.getOrigin(), route.getDestination()));
            if (road == null) {
                road = new Road(route.getOrigin(), route.getDestination());
                road.setBaseDistance(route.getDistance());
                addRoad(road);
            } else {
                road.setBaseDistance(route.getDistance());
                sync(road);
            }
        }
    }

    public Position getMonitoringCenter() {
        return monitoringCenter;
    }

    /** @return the city graph with adjacency lists. Read it; change roads only through this class. */
    public IGraph<Position> getGraph() {
        return graph;
    }

    /** @return the same city graph with an adjacency matrix (used by Floyd-Warshall). */
    public IGraph<Position> getMatrixGraph() {
        return matrix;
    }

    /** @return number of block/unblock changes so far; RF33 uses it to know when to recompute. */
    public int getTopologyVersion() {
        return topologyVersion;
    }

    /**
     * Revision of the network: it grows every time a weight changes or a road is blocked/unblocked,
     * so caches such as the Floyd-Warshall matrix (RF33) know when they are stale. Time O(1).
     */
    public int getRevision() {
        return revision;
    }

    /** @return true if the cell is a vertex of the network (walkable cell). Time O(1) average. */
    public boolean containsZone(Position position) {
        return position != null && graph.containsVertex(position);
    }

    /** @return every road of the network, blocked ones included. Time O(E + capacity). */
    public LinkedList<Road> getRoads() {
        return roads.values();
    }

    // ---------------------------------------------------------------- roads and weights (RF29)

    /**
     * Returns the road that joins two cells, or null if there is none.
     * <p>Time O(1) average (hash lookup), space O(1).</p>
     */
    public Road findRoad(Position a, Position b) {
        if (a == null || b == null) {
            return null;
        }
        return roads.get(new Road(a, b));
    }

    /**
     * Sets the effective weight of a road (base distance x congestion) to the given value.
     * <p>Time O(1) average on the matrix, O(deg) on the lists. Space O(1).</p>
     *
     * @throws InvalidMapException if the road does not exist or the weight is not positive
     */
    public void setRoadWeight(Position a, Position b, double weight) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (!(weight > 0)) {
            throw new InvalidMapException("El peso de la vía " + road + " debe ser mayor que 0.");
        }
        road.setCongestionFactor(weight / road.getBaseDistance());
        sync(road);
    }

    /** Sets the base distance of a road. @throws InvalidMapException if invalid */
    public void setBaseDistance(Position a, Position b, double distance) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (!(distance > 0)) {
            throw new InvalidMapException("La distancia de la vía " + road + " debe ser mayor que 0.");
        }
        road.setBaseDistance(distance);
        sync(road);
    }

    /** Sets the congestion factor of a road (it multiplies the base distance). @throws InvalidMapException if invalid */
    public void setCongestionFactor(Position a, Position b, double factor) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (!(factor > 0)) {
            throw new InvalidMapException("El factor de congestión de la vía " + road + " debe ser mayor que 0.");
        }
        road.setCongestionFactor(factor);
        sync(road);
    }

    /**
     * Recalculates the congestion factor of every road from the vehicles in each zone (RF29):
     * {@code factor = 1 + CONGESTION_STEP x n}, where n is the number of vehicles in the busier of the
     * two zones of its ends. Zones are the {@link AccidentDetector#ZONE_SIZE} x ZONE_SIZE blocks used by
     * the "critical congestion" accident criterion.
     * <p>Time O(n + E) with n vehicles. Space O(Z) for the counters of the Z zones.</p>
     *
     * @throws InvalidMapException if the list is null
     */
    public void updateCongestion(LinkedList<Vehicle> vehicles) throws InvalidMapException {
        if (vehicles == null) {
            throw new InvalidMapException("La lista de vehículos no puede ser nula.");
        }
        int size = AccidentDetector.ZONE_SIZE;
        int zonesX = (map.getWidth() + size - 1) / size;
        int zonesY = (map.getHeight() + size - 1) / size;
        int[][] count = new int[zonesY][zonesX];
        for (Vehicle v : vehicles) {
            Position p = v == null ? null : v.getPosition();
            if (p != null && map.isInside(p)) {
                count[p.getY() / size][p.getX() / size]++;
            }
        }
        for (Road road : roads.values()) {
            int n = Math.max(count[road.getFrom().getY() / size][road.getFrom().getX() / size],
                    count[road.getTo().getY() / size][road.getTo().getX() / size]);
            road.setCongestionFactor(1 + CONGESTION_STEP * n);
            sync(road);
        }
    }

    // ---------------------------------------------------------------- connectivity and coverage (RF30)

    /**
     * True if every zone can be reached from the Monitoring Center.
     * <p>Time: O(V + E) the first time (BFS on the lists), O(1) while the topology does not change.
     * Space O(V).</p>
     */
    public boolean isConnected() {
        return coverage().reachedAll();
    }

    /**
     * Rejects a map that has unreachable zones, naming the disconnected vertices (RF30).
     * <p>Time: best O(1) when the BFS is cached and the topology did not change; average and worst
     * O(V + E) (BFS from the Monitoring Center over the adjacency lists). Space O(V).</p>
     *
     * @throws InvalidMapException if some zone is not reachable from the Monitoring Center
     */
    public void validateMap() throws InvalidMapException {
        LinkedList<Position> unreachable = coverage().getUnreachable();
        if (!unreachable.isEmpty()) {
            StringBuilder names = new StringBuilder();
            for (Position p : unreachable) {
                if (names.length() > 0) {
                    names.append(", ");
                }
                names.append(p);
            }
            throw new InvalidMapException("El mapa tiene zonas inalcanzables desde el Centro de Monitoreo "
                    + monitoringCenter + ": " + names);
        }
    }

    /**
     * Number of road segments of the shortest path from the Monitoring Center (RF30 coverage indicator).
     * <p>Time O(1) average once the BFS is computed. Space O(1).</p>
     *
     * @return the number of segments, or -1 if the zone cannot be reached
     * @throws InvalidPositionException if the position is not a zone of the map
     */
    public int getHopsFromCenter(Position position) throws InvalidPositionException {
        requireVertex(position, "La zona");
        return coverage().getDistance(position);
    }

    /** @return percentage (0-100) of zones reachable from the Monitoring Center. Time O(1) after the BFS. */
    public double getCoveragePercentage() {
        int total = graph.vertexCount();
        return total == 0 ? 0.0 : 100.0 * coverage().getReachableCount() / total;
    }

    // ---------------------------------------------------------------- blocked roads and components (RF31)

    /**
     * Blocks a road: its edge is removed temporarily from both representations.
     * <p>Time O(deg) on the lists, O(1) on the matrix. Space O(1).</p>
     *
     * @throws InvalidMapException if the road does not exist
     */
    public void blockRoad(Position a, Position b) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (blocked.containsKey(road)) {
            return;
        }
        blocked.put(road, road);
        graph.removeEdge(road.getFrom(), road.getTo());
        matrix.removeEdge(road.getFrom(), road.getTo());
        topologyChanged();
    }

    /**
     * Unblocks a road, restoring its edge with its current weight.
     * <p>Time O(deg) on the lists, O(1) on the matrix. Space O(1).</p>
     *
     * @throws InvalidMapException if the road does not exist
     */
    public void unblockRoad(Position a, Position b) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (blocked.remove(road) != null) {
            sync(road);
            topologyChanged();
        }
    }

    /**
     * Roads blocked by the operator, so the map can draw them.
     * <p>Time: O(b + capacity) to walk the hash table. Space: O(b).</p>
     */
    public LinkedList<Road> getBlockedRoads() {
        LinkedList<Road> list = new LinkedList<>();
        for (Road road : blocked.keys()) {
            list.addLast(road);
        }
        return list;
    }

    /** @return true if the road exists and is blocked. Time O(1) average. */
    public boolean isBlocked(Position a, Position b) {
        return a != null && b != null && blocked.containsKey(new Road(a, b));
    }

    /**
     * Connected components of the current network, blocked roads excluded (RF31, DFS).
     * <p>Time O(V + E). Space O(V).</p>
     */
    public LinkedList<LinkedList<Position>> getComponents() {
        return graph.dfs().getComponents();
    }

    /**
     * Connected components once the given roads are blocked; the network is left as it was.
     * <p>Time O(V + E + b) with b roads to block. Space O(V).</p>
     *
     * @throws InvalidMapException if the list is null or a road does not exist
     */
    public LinkedList<LinkedList<Position>> findDisconnectedComponents(LinkedList<Road> blockedRoads)
            throws InvalidMapException {
        if (blockedRoads == null) {
            throw new InvalidMapException("La lista de vías bloqueadas no puede ser nula.");
        }
        LinkedList<Road> newlyBlocked = new LinkedList<>();
        for (Road r : blockedRoads) {
            if (r == null || findRoad(r.getFrom(), r.getTo()) == null) {
                throw new InvalidMapException("La vía bloqueada " + r + " no existe en el mapa.");
            }
        }
        try {
            for (Road r : blockedRoads) {
                if (!isBlocked(r.getFrom(), r.getTo())) {
                    blockRoad(r.getFrom(), r.getTo());
                    newlyBlocked.addLast(r);
                }
            }
            return getComponents();
        } finally {
            for (Road r : newlyBlocked) {
                unblockRoad(r.getFrom(), r.getTo());
            }
        }
    }

    /**
     * Incidents that are in a component with no AVAILABLE vehicle, so no vehicle can reach them (RF31).
     * <p>Time O(V + E + n + i) with n vehicles and i incidents (one DFS). Space O(V).</p>
     *
     * @throws InvalidMapException if a list is null
     */
    public LinkedList<Incident> findIsolatedIncidents(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles)
            throws InvalidMapException {
        if (incidents == null || vehicles == null) {
            throw new InvalidMapException("Las listas de incidentes y vehículos no pueden ser nulas.");
        }
        DfsResult<Position> dfs = graph.dfs();
        boolean[] served = new boolean[dfs.getComponentCount()];
        for (Vehicle v : vehicles) {
            if (v != null && v.getStatus() == VehicleStatus.AVAILABLE && graph.containsVertex(v.getPosition())) {
                served[dfs.componentOf(v.getPosition())] = true;
            }
        }
        LinkedList<Incident> isolated = new LinkedList<>();
        for (Incident incident : incidents) {
            if (incident == null) {
                continue;
            }
            Position at = incident.getLocation();
            if (!graph.containsVertex(at) || !served[dfs.componentOf(at)]) {
                isolated.addLast(incident);
            }
        }
        return isolated;
    }

    // ---------------------------------------------------------------- cycles and risk points (RF31)

    /** @return true if the road network has at least one cycle. Time O(V + E) (DFS). Space O(V). */
    public boolean hasCycles() {
        return graph.dfs().hasCycle();
    }

    /**
     * Risk points (RF31): cells that lie on a cycle of the road network and where the planned routes of
     * two or more moving vehicles (EN_ROUTE) converge. The "two routes cross at a critical point" accident
     * criterion uses them.
     * <p>Time O(V + E + L) with L the total length of the routes (one DFS plus hash counters).
     * Space O(V).</p>
     *
     * @return the risk points, in the order they first appear in the routes
     * @throws InvalidMapException if the list is null
     */
    public LinkedList<Position> findRiskPoints(LinkedList<Vehicle> vehicles) throws InvalidMapException {
        if (vehicles == null) {
            throw new InvalidMapException("La lista de vehículos no puede ser nula.");
        }
        DfsResult<Position> dfs = graph.dfs();
        HashTable<Position, Integer> routesThrough = new HashTable<>();
        LinkedList<Position> firstSeen = new LinkedList<>();
        for (Vehicle v : vehicles) {
            if (v == null || v.getStatus() != VehicleStatus.EN_ROUTE || v.getPlannedRoute() == null) {
                continue;
            }
            HashTable<Position, Boolean> counted = new HashTable<>(); // a route counts once per cell
            for (Position cell : v.getPlannedRoute()) {
                if (cell == null || counted.containsKey(cell) || !graph.containsVertex(cell) || !dfs.isOnCycle(cell)) {
                    continue;
                }
                counted.put(cell, Boolean.TRUE);
                Integer n = routesThrough.get(cell);
                if (n == null) {
                    firstSeen.addLast(cell);
                    routesThrough.put(cell, 1);
                } else {
                    routesThrough.put(cell, n + 1);
                }
            }
        }
        LinkedList<Position> risk = new LinkedList<>();
        for (Position cell : firstSeen) {
            if (routesThrough.get(cell) >= 2) {
                risk.addLast(cell);
            }
        }
        return risk;
    }

    // ---------------------------------------------------------------- least-cost route

    /**
     * Least-cost route using Dijkstra on the adjacency lists, with the weight of every road (congestion
     * included). An unreachable destination is not an error: the result has infinite cost and
     * reachable = false.
     * <p>Time: best O(V) (origin equals destination: only the initialisation of the distances); average
     * and worst O((V + E) log V) (Dijkstra with the custom min-heap and lazy deletion). Space O(V + E).</p>
     *
     * @throws InvalidPositionException if origin or destination is not a vertex (outside the map or an obstacle)
     */
    public LeastCostRoute findLeastCostRoute(Position origin, Position destination) throws InvalidPositionException {
        requireVertex(origin, "El origen");
        requireVertex(destination, "El destino");
        ShortestPaths<Position> paths = graph.dijkstra(origin);
        if (!paths.isReachable(destination)) {
            return new LeastCostRoute(Double.POSITIVE_INFINITY, new LinkedList<>(), false);
        }
        LinkedList<Position> path = paths.getPath(destination);
        double cost = paths.getDistance(destination);
        LinkedList<Position> driven = aroundBuildings(path);
        if (driven != path) {
            cost = costOf(driven, cost);
        }
        return new LeastCostRoute(cost, driven, true);
    }

    /**
     * Whether a vehicle can drive on the cell: only ROAD and MAIN_ROAD. Houses, shops and obstacles are
     * not roads (a house or shop can only be the first or last cell of a route, where the incident is).
     */
    public boolean isDrivable(Position cell) {
        try {
            if (cell == null || !map.isInside(cell)) {
                return false;
            }
            CellType type = map.getCellType(cell);
            return type == CellType.ROAD || type == CellType.MAIN_ROAD;
        } catch (InvalidPositionException e) {
            return false;
        }
    }

    /** A road of the routes file must be a straight line whose cells are all road cells. */
    private boolean runsOnRoads(Position from, Position to) {
        if (from.getX() != to.getX() && from.getY() != to.getY()) {
            return false;
        }
        int dx = Integer.signum(to.getX() - from.getX());
        int dy = Integer.signum(to.getY() - from.getY());
        Position cell = from;
        while (true) {
            if (!isDrivable(cell)) {
                return false;
            }
            if (cell.equals(to)) {
                return true;
            }
            cell = new Position(cell.getX() + dx, cell.getY() + dy);
        }
    }

    /**
     * A house or shop joined to two roads that turn the corner around it could be used as a shortcut of
     * the same cost as the road cell on the other side of the corner. Dijkstra may pick either one, so
     * the house is replaced by that road cell. Only the first and the last cell may stay a building.
     * <p>Time O(L) for a route of L cells. Space O(L).</p>
     *
     * @return the same list if nothing changed, otherwise a new route
     */
    private LinkedList<Position> aroundBuildings(LinkedList<Position> path) {
        int size = path.size();
        Position[] cells = new Position[size];
        int i = 0;
        for (Position cell : path) {
            cells[i++] = cell;
        }
        boolean changed = false;
        for (i = 1; i < size - 1; i++) {
            if (isDrivable(cells[i])) {
                continue;
            }
            Position before = cells[i - 1];
            Position after = cells[i + 1];
            Position corner = cells[i].getX() == before.getX()
                    ? new Position(after.getX(), before.getY())
                    : new Position(before.getX(), after.getY());
            if (isDrivable(corner) && usable(before, corner) && usable(corner, after)) {
                cells[i] = corner;
                changed = true;
            }
        }
        if (!changed) {
            return path;
        }
        LinkedList<Position> result = new LinkedList<>();
        for (Position cell : cells) {
            result.addLast(cell);
        }
        return result;
    }

    private boolean usable(Position a, Position b) {
        Road road = findRoad(a, b);
        return road != null && !isBlocked(a, b);
    }

    /** Sum of the weights of the roads of the route, or the given cost if a road is missing. */
    private double costOf(LinkedList<Position> route, double fallback) {
        double total = 0;
        Position previous = null;
        for (Position cell : route) {
            if (previous != null) {
                Road road = findRoad(previous, cell);
                if (road == null) {
                    return fallback;
                }
                total += road.getWeight();
            }
            previous = cell;
        }
        return total;
    }

    // ---------------------------------------------------------------- helpers

    /** Grid road of base distance 1 with the congestion stored on the map (CityMap.applyCongestion). */
    private void addGridRoad(Position a, Position b) {
        Road road = new Road(a, b);
        road.setCongestionFactor(map.getCongestionFactor(a, b));
        addRoad(road);
    }

    private void addRoad(Road road) {
        roads.put(road, road);
        sync(road);
    }

    /** Copies the current weight of a road to both representations (skipped while it is blocked). */
    private void sync(Road road) {
        revision++;
        if (blocked.containsKey(road)) {
            return;
        }
        graph.addEdge(road.getFrom(), road.getTo(), road.getWeight());
        matrix.addEdge(road.getFrom(), road.getTo(), road.getWeight());
    }

    private void topologyChanged() {
        coverage = null;
        topologyVersion++;
        revision++;
    }

    private BfsResult<Position> coverage() {
        if (coverage == null) {
            coverage = graph.bfs(monitoringCenter);
        }
        return coverage;
    }

    private Road requireRoad(Position a, Position b) throws InvalidMapException {
        Road road = findRoad(a, b);
        if (road == null) {
            throw new InvalidMapException("No existe una vía entre " + a + " y " + b + ".");
        }
        return road;
    }

    private void requireVertex(Position position, String name) throws InvalidPositionException {
        if (position == null || !graph.containsVertex(position)) {
            throw new InvalidPositionException(name + " " + position + " no es un vértice de la red (fuera del mapa u obstáculo).");
        }
    }
}
