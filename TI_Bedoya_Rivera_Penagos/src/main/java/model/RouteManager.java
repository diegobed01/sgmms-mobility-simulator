package model;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;
import exceptions.RouteNotFoundException;
import model.structures.LinkedList;
import model.structures.Queue;

/**
 * Calculates the route with the fewest steps between two walkable cells, never crossing an obstacle
 * nor leaving the map (breadth-first search over the grid). Congestion weights are handled
 * by the RoadNetworkAnalyzer (RF-10), not here.
 */
public class RouteManager {

    private static final Direction[] ORDER = {Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT};

    private final CityMap map;

    /** @throws InvalidMapException if the map is null */
    public RouteManager(CityMap map) throws InvalidMapException {
        if (map == null) {
            throw new InvalidMapException("El mapa del gestor de rutas no puede ser nulo.");
        }
        this.map = map;
    }

    /**
     * Finds the shortest route, as the ordered list of positions from origin to destination (both included).
     * <p>Time: best O(1) (origin equals destination), average and worst O(W*H) with W*H cells.
     * Space: O(W*H) (visited and parent arrays plus the queue).</p>
     *
     * @throws InvalidPositionException if origin or destination is null, outside the map or an obstacle
     * @throws RouteNotFoundException   if no path connects them
     */
    public LinkedList<Position> findRoute(Position origin, Position destination)
            throws InvalidPositionException, RouteNotFoundException {
        requireWalkable(origin, "El origen");
        requireWalkable(destination, "El destino");

        int width = map.getWidth();
        int[] parent = new int[width * map.getHeight()];
        boolean[] visited = new boolean[parent.length];
        int start = indexOf(origin);
        int goal = indexOf(destination);
        parent[start] = -1;
        visited[start] = true;

        Queue<Position> pending = new Queue<>();
        pending.enqueue(origin);
        while (!pending.isEmpty() && !visited[goal]) {
            Position current = pending.dequeue();
            for (Direction direction : ORDER) {
                Position next = current.translate(direction);
                if (map.isWalkable(next) && !visited[indexOf(next)]) {
                    visited[indexOf(next)] = true;
                    parent[indexOf(next)] = indexOf(current);
                    pending.enqueue(next);
                }
            }
        }
        if (!visited[goal]) {
            throw new RouteNotFoundException("No existe una ruta entre " + origin + " y " + destination + ".");
        }

        LinkedList<Position> route = new LinkedList<>();
        for (int node = goal; node != -1; node = parent[node]) {
            route.addFirst(new Position(node % width, node / width));
        }
        return route;
    }

    /**
     * Number of legs of a route: positions minus one.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @throws RouteNotFoundException if the route is null or empty
     */
    public int getStepCount(LinkedList<Position> route) throws RouteNotFoundException {
        if (route == null || route.isEmpty()) {
            throw new RouteNotFoundException("La ruta no puede ser nula ni vacía.");
        }
        return route.size() - 1;
    }

    private int indexOf(Position position) {
        return position.getY() * map.getWidth() + position.getX();
    }

    private void requireWalkable(Position position, String name) throws InvalidPositionException {
        if (position == null) {
            throw new InvalidPositionException(name + " no puede ser nulo.");
        }
        if (!map.isInside(position)) {
            throw new InvalidPositionException(name + " " + position + " está fuera del mapa.");
        }
        if (!map.isWalkable(position)) {
            throw new InvalidPositionException(name + " " + position + " es una zona restringida (obstáculo).");
        }
    }
}
