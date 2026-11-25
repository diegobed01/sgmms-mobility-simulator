package model;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import model.structures.IGraph;
import model.structures.LinkedList;
import model.structures.PriorityQueue;
import model.structures.Queue;

/**
 * Graph view of the map (RF-10). Every walkable cell is a vertex and every pair of 4-adjacent walkable
 * cells is joined by a {@link Road}. It answers connectivity questions from the Monitoring Center
 * and finds least-cost routes taking the congestion of each road into account.
 */
public class RoadNetworkAnalyzer {

    /** Congestion added to a road for each vehicle in its zone (RF29). */
    public static final double CONGESTION_STEP = 0.5;

    private final CityMap map;
    private final Position monitoringCenter;
    private final Road[][] rightRoads; // rightRoads[y][x] joins (x,y) and (x+1,y)
    private final Road[][] downRoads;  // downRoads[y][x] joins (x,y) and (x,y+1)
    private int walkableCells;

    /**
     * Builds the network. Time O(W*H), space O(W*H).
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
        this.rightRoads = new Road[map.getHeight()][map.getWidth()];
        this.downRoads = new Road[map.getHeight()][map.getWidth()];
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (!map.isWalkable(x, y)) {
                    continue;
                }
                walkableCells++;
                if (map.isWalkable(x + 1, y)) {
                    rightRoads[y][x] = new Road(new Position(x, y), new Position(x + 1, y));
                }
                if (map.isWalkable(x, y + 1)) {
                    downRoads[y][x] = new Road(new Position(x, y), new Position(x, y + 1));
                }
            }
        }
    }

    public Position getMonitoringCenter() {
        return monitoringCenter;
    }

    /**
     * Returns the road that joins two cells, or null if they are not adjacent walkable cells.
     * <p>Time O(1), space O(1).</p>
     */
    public Road findRoad(Position a, Position b) {
        if (a == null || b == null || !map.isInside(a) || !map.isInside(b)) {
            return null;
        }
        int dx = b.getX() - a.getX();
        int dy = b.getY() - a.getY();
        if (Math.abs(dx) + Math.abs(dy) != 1) {
            return null;
        }
        Position first = (dx < 0 || dy < 0) ? b : a; // the one with the smaller coordinate
        return dx != 0 ? rightRoads[first.getY()][first.getX()] : downRoads[first.getY()][first.getX()];
    }

    /**
     * Sets the effective weight of a road (base distance x congestion) to the given value.
     * <p>Time O(1), space O(1).</p>
     *
     * @throws InvalidMapException if the road does not exist or the weight is not positive
     */
    public void setRoadWeight(Position a, Position b, double weight) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (!(weight > 0)) {
            throw new InvalidMapException("El peso de la vía " + road + " debe ser mayor que 0.");
        }
        road.setCongestionFactor(weight / road.getBaseDistance());
    }

    /** Sets the base distance of a road (RF-15 loads it from the routes file). @throws InvalidMapException if invalid */
    public void setBaseDistance(Position a, Position b, double distance) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (!(distance > 0)) {
            throw new InvalidMapException("La distancia de la vía " + road + " debe ser mayor que 0.");
        }
        road.setBaseDistance(distance);
    }

    /** Sets the congestion factor of a road (it multiplies the base distance). @throws InvalidMapException if invalid */
    public void setCongestionFactor(Position a, Position b, double factor) throws InvalidMapException {
        Road road = requireRoad(a, b);
        if (!(factor > 0)) {
            throw new InvalidMapException("El factor de congestión de la vía " + road + " debe ser mayor que 0.");
        }
        road.setCongestionFactor(factor);
    }

    /**
     * True if every walkable cell can be reached from the Monitoring Center.
     * <p>Time: O(W*H) in every case (breadth-first search). Space: O(W*H).</p>
     */
    public boolean isConnected() {
        return countReachable(reachableFromCenter()) == walkableCells;
    }

    /**
     * Rejects a map that has unreachable zones, naming the disconnected vertices.
     * <p>Time: O(W*H). Space: O(W*H).</p>
     *
     * @throws InvalidMapException if some walkable cell is not reachable from the Monitoring Center
     */
    public void validateMap() throws InvalidMapException {
        boolean[][] reachable = reachableFromCenter();
        StringBuilder unreachable = new StringBuilder();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.isWalkable(x, y) && !reachable[y][x]) {
                    if (unreachable.length() > 0) {
                        unreachable.append(", ");
                    }
                    unreachable.append(new Position(x, y));
                }
            }
        }
        if (unreachable.length() > 0) {
            throw new InvalidMapException("El mapa tiene zonas inalcanzables desde el Centro de Monitoreo "
                    + monitoringCenter + ": " + unreachable);
        }
    }

    /**
     * Connected components of the network once the given roads are blocked.
     * Components are listed in the order of their first cell (row by row).
     * <p>Time: O(W*H + W*H*b) with b blocked roads (each edge test searches the blocked list). Space: O(W*H).</p>
     *
     * @throws InvalidMapException if the list is null or a blocked road does not exist
     */
    public LinkedList<LinkedList<Position>> findDisconnectedComponents(LinkedList<Road> blockedRoads)
            throws InvalidMapException {
        if (blockedRoads == null) {
            throw new InvalidMapException("La lista de vías bloqueadas no puede ser nula.");
        }
        for (Road blocked : blockedRoads) {
            if (blocked == null || findRoad(blocked.getFrom(), blocked.getTo()) == null) {
                throw new InvalidMapException("La vía bloqueada " + blocked + " no existe en el mapa.");
            }
        }
        boolean[][] visited = new boolean[map.getHeight()][map.getWidth()];
        LinkedList<LinkedList<Position>> components = new LinkedList<>();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.isWalkable(x, y) && !visited[y][x]) {
                    components.addLast(collectComponent(new Position(x, y), visited, blockedRoads));
                }
            }
        }
        return components;
    }

    /**
     * Least-cost route using Dijkstra, with the weight of every road (congestion included).
     * An unreachable destination is not an error: the result has infinite cost and reachable = false.
     * <p>Time: O((V + E) log V) with V cells and E roads; best O(1) (origin equals destination). Space: O(V).</p>
     *
     * @throws InvalidPositionException if origin or destination is not a vertex (outside the map or an obstacle)
     */
    public LeastCostRoute findLeastCostRoute(Position origin, Position destination) throws InvalidPositionException {
        requireVertex(origin, "El origen");
        requireVertex(destination, "El destino");

        int width = map.getWidth();
        int total = width * map.getHeight();
        double[] cost = new double[total];
        int[] parent = new int[total];
        for (int i = 0; i < total; i++) {
            cost[i] = Double.POSITIVE_INFINITY;
            parent[i] = -1;
        }
        int start = origin.getY() * width + origin.getX();
        int goal = destination.getY() * width + destination.getX();
        cost[start] = 0.0;

        // "compare > 0 means more priority": the cheapest candidate is the most prioritary
        PriorityQueue<double[]> candidates = new PriorityQueue<>((a, b) -> Double.compare(b[0], a[0]));
        candidates.insert(new double[]{0.0, start});
        while (!candidates.isEmpty()) {
            double[] best = candidates.extractMax();
            int node = (int) best[1];
            if (best[0] > cost[node]) {
                continue; // outdated entry
            }
            if (node == goal) {
                break;
            }
            Position current = new Position(node % width, node / width);
            for (Direction direction : Direction.values()) {
                Position next = current.translate(direction);
                Road road = findRoad(current, next);
                if (road == null) {
                    continue;
                }
                int nextIndex = next.getY() * width + next.getX();
                double candidateCost = cost[node] + road.getWeight();
                if (candidateCost < cost[nextIndex]) {
                    cost[nextIndex] = candidateCost;
                    parent[nextIndex] = node;
                    candidates.insert(new double[]{candidateCost, nextIndex});
                }
            }
        }

        LinkedList<Position> route = new LinkedList<>();
        if (cost[goal] == Double.POSITIVE_INFINITY) {
            return new LeastCostRoute(Double.POSITIVE_INFINITY, route, false);
        }
        for (int node = goal; node != -1; node = parent[node]) {
            route.addFirst(new Position(node % width, node / width));
        }
        return new LeastCostRoute(cost[goal], route, true);
    }

    // ---------------------------------------------------------------- helpers

    private Road requireRoad(Position a, Position b) throws InvalidMapException {
        Road road = findRoad(a, b);
        if (road == null) {
            throw new InvalidMapException("No existe una vía entre " + a + " y " + b + ".");
        }
        return road;
    }

    private void requireVertex(Position position, String name) throws InvalidPositionException {
        if (position == null || !map.isWalkable(position)) {
            throw new InvalidPositionException(name + " " + position + " no es un vértice de la red (fuera del mapa u obstáculo).");
        }
    }

    private boolean[][] reachableFromCenter() {
        boolean[][] visited = new boolean[map.getHeight()][map.getWidth()];
        collectComponent(monitoringCenter, visited, new LinkedList<Road>());
        return visited;
    }

    private int countReachable(boolean[][] visited) {
        int count = 0;
        for (boolean[] row : visited) {
            for (boolean cell : row) {
                if (cell) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Breadth-first search from a cell, skipping blocked roads; marks the visited cells and returns them. */
    private LinkedList<Position> collectComponent(Position source, boolean[][] visited, LinkedList<Road> blocked) {
        LinkedList<Position> component = new LinkedList<>();
        Queue<Position> pending = new Queue<>();
        visited[source.getY()][source.getX()] = true;
        pending.enqueue(source);
        while (!pending.isEmpty()) {
            Position current = pending.dequeue();
            component.addLast(current);
            for (Direction direction : Direction.values()) {
                Position next = current.translate(direction);
                Road road = findRoad(current, next);
                if (road != null && !visited[next.getY()][next.getX()] && !blocked.contains(road)) {
                    visited[next.getY()][next.getX()] = true;
                    pending.enqueue(next);
                }
            }
        }
        return component;
    }

    // ---------------------------------------------------------------- CyED Entrega 2 (RF29-RF31), pending

    private static UnsupportedOperationException pending() {
        return new UnsupportedOperationException("Not implemented yet");
    }

    /** RF29: network built from the map plus the routes loaded from JSON. */
    public RoadNetworkAnalyzer(CityMap map, Position monitoringCenter, LinkedList<Route> routes) {
        throw pending();
    }

    /** RF29: the city graph with adjacency lists. */
    public IGraph<Position> getGraph() {
        throw pending();
    }

    /** RF29: the same city graph with an adjacency matrix (Floyd-Warshall). */
    public IGraph<Position> getMatrixGraph() {
        throw pending();
    }

    /** RF29: recalculates the congestion factor of every road from the vehicles in each zone. */
    public void updateCongestion(LinkedList<Vehicle> vehicles) {
        throw pending();
    }

    /** RF30: number of road segments from the Monitoring Center, or -1 if unreachable. */
    public int getHopsFromCenter(Position position) {
        throw pending();
    }

    /** RF30: percentage of zones reachable from the Monitoring Center. */
    public double getCoveragePercentage() {
        throw pending();
    }

    /** RF31: temporarily removes a road. */
    public void blockRoad(Position a, Position b) {
        throw pending();
    }

    /** RF31: restores a blocked road. */
    public void unblockRoad(Position a, Position b) {
        throw pending();
    }

    /** RF31: true if the road is blocked. */
    public boolean isBlocked(Position a, Position b) {
        throw pending();
    }

    /** RF31: connected components of the current network (blocked roads excluded). */
    public LinkedList<LinkedList<Position>> getComponents() {
        throw pending();
    }

    /** RF31: incidents whose component has no available vehicle. */
    public LinkedList<Incident> findIsolatedIncidents(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles) {
        throw pending();
    }

    /** RF31: true if the road network has at least one cycle. */
    public boolean hasCycles() {
        throw pending();
    }

    /** RF31: cells on a cycle where the planned routes of two or more moving vehicles converge. */
    public LinkedList<Position> findRiskPoints(LinkedList<Vehicle> vehicles) {
        throw pending();
    }
}
