package model;

import exceptions.InvalidMapException;
import exceptions.InvalidMobilityQueryException;
import exceptions.InvalidPositionException;
import exceptions.RouteNotFoundException;

/**
 * Mobility queries over the city map (RF-11): distance and estimated time between two points
 * following the least-cost route (congestion included).
 */
public class MobilityService {

    private final RoadNetworkAnalyzer network;
    private final CityMap map;

    /**
     * Prepares the service for a map: finds a walkable cell and builds the road network over it.
     * <p>Time: O(W·H) for a map of W columns and H rows (one pass to find a walkable cell plus the
     * construction of the road network). Space: O(W·H) for the roads of the network.</p>
     *
     * @throws InvalidMapException if the map is null or has no walkable cell
     */
    public MobilityService(CityMap map) throws InvalidMapException {
        if (map == null) {
            throw new InvalidMapException("El mapa del servicio de movilidad no puede ser nulo.");
        }
        Position anyWalkable = null;
        for (int y = 0; y < map.getHeight() && anyWalkable == null; y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.isWalkable(x, y)) {
                    anyWalkable = new Position(x, y);
                    break;
                }
            }
        }
        if (anyWalkable == null) {
            throw new InvalidMapException("El mapa no tiene celdas transitables.");
        }
        // The Monitoring Center only matters for connectivity checks, not for routing queries.
        this.network = new RoadNetworkAnalyzer(map, anyWalkable);
        this.map = map;
    }

    /**
     * Estimates the response between two points: distance of the least-cost route and time = distance / speed.
     * <p>Time: O((V + E) log V) (Dijkstra). Space: O(V).</p>
     *
     * @param speed segments per second, must be greater than 0
     * @throws InvalidMobilityQueryException if a point is null, outside the map or an obstacle, or the speed is not positive
     * @throws RouteNotFoundException        if there is no route between the points
     */
    public MobilityResponse estimateResponse(Position origin, Position destination, double speed)
            throws InvalidMobilityQueryException, RouteNotFoundException {
        if (!(speed > 0) || Double.isInfinite(speed)) {
            throw new InvalidMobilityQueryException("La velocidad debe ser un número mayor que 0: " + speed + ".");
        }
        requireWalkable(origin, "El origen");
        requireWalkable(destination, "El destino");
        LeastCostRoute route;
        try {
            route = network.findLeastCostRoute(origin, destination);
        } catch (InvalidPositionException e) {
            throw new InvalidMobilityQueryException(e.getMessage());
        }
        if (!route.isReachable()) {
            throw new RouteNotFoundException("No existe una ruta entre " + origin + " y " + destination + ".");
        }
        return new MobilityResponse(route.getCost(), route.getCost() / speed);
    }

    private void requireWalkable(Position position, String name) {
        if (position == null) {
            throw new InvalidMobilityQueryException(name + " no puede ser nulo.");
        }
        if (!map.isInside(position)) {
            throw new InvalidMobilityQueryException(name + " " + position + " está fuera del mapa.");
        }
        if (!map.isWalkable(position)) {
            throw new InvalidMobilityQueryException(name + " " + position + " es una zona restringida.");
        }
    }
}
