package model;

import exceptions.InvalidPositionException;
import exceptions.RouteNotFoundException;
import model.structures.LinkedList;

import java.util.Objects;

/** Moves vehicles along their routes, one leg per simulation cycle. */
public class VehicleMover {

    private final RouteManager routes;

    public VehicleMover(RouteManager routes) {
        this.routes = Objects.requireNonNull(routes, "routes");
    }

    /**
     * Advances the vehicle exactly one leg of the route. If it is already at the destination it stays there.
     * <p>Time: O(L) with L positions in the route (it finds the vehicle in the route). Space: O(1).</p>
     *
     * @return the position of the vehicle after the move
     * @throws RouteNotFoundException if the route is null or empty, or the vehicle is not on it
     */
    public Position advance(Vehicle vehicle, LinkedList<Position> route) throws RouteNotFoundException {
        if (vehicle == null) {
            throw new RouteNotFoundException("El vehículo no puede ser nulo.");
        }
        if (route == null || route.isEmpty()) {
            throw new RouteNotFoundException("La ruta del vehículo " + vehicle.getId() + " es nula o está vacía.");
        }
        int index = 0;
        boolean found = false;
        for (Position position : route) {
            if (position.equals(vehicle.getPosition())) {
                found = true;
                break;
            }
            index++;
        }
        if (!found) {
            throw new RouteNotFoundException("El vehículo " + vehicle.getId() + " no está sobre la ruta indicada.");
        }
        if (index == route.size() - 1) {
            return vehicle.getPosition(); // already at the destination
        }
        Position next = route.get(index + 1);
        vehicle.setPosition(next);
        return next;
    }

    /**
     * Advances the vehicle one cell along the route. The routes of the road graph only keep the
     * intersections (for example (0,3) -> (5,3) -> (5,0)), so moving a whole leg per second made the
     * vehicle jump to the incident in one or two seconds. Here it walks the leg cell by cell.
     * <p>Time: O(L) with L positions in the route. Space: O(1).</p>
     *
     * @return the position of the vehicle after the move (the same one if it already arrived)
     * @throws RouteNotFoundException if the route is null or empty, or the vehicle is not on it
     */
    public Position stepOneCell(Vehicle vehicle, LinkedList<Position> route) throws RouteNotFoundException {
        if (vehicle == null) {
            throw new RouteNotFoundException("El vehículo no puede ser nulo.");
        }
        if (route == null || route.isEmpty()) {
            throw new RouteNotFoundException("La ruta del vehículo " + vehicle.getId() + " es nula o está vacía.");
        }
        Position current = vehicle.getPosition();
        Position previous = null;
        for (Position waypoint : route) {
            if (previous != null && !current.equals(waypoint) && isOnLeg(current, previous, waypoint)) {
                Position next = new Position(current.getX() + Integer.signum(waypoint.getX() - current.getX()),
                        current.getY() + (current.getX() == waypoint.getX()
                                ? Integer.signum(waypoint.getY() - current.getY()) : 0));
                vehicle.setPosition(next);
                return next;
            }
            previous = waypoint;
        }
        if (current.equals(previous)) {
            return current; // already at the destination
        }
        throw new RouteNotFoundException("El vehículo " + vehicle.getId() + " no está sobre la ruta indicada.");
    }

    /**
     * Whether the position is on the leg from start to end. A straight leg contains every cell between
     * its ends; a leg that is not straight is walked first along x and then along y.
     */
    private static boolean isOnLeg(Position p, Position start, Position end) {
        boolean xBetween = between(p.getX(), start.getX(), end.getX());
        boolean yBetween = between(p.getY(), start.getY(), end.getY());
        return (p.getY() == start.getY() && xBetween) || (p.getX() == end.getX() && yBetween);
    }

    private static boolean between(int value, int a, int b) {
        return value >= Math.min(a, b) && value <= Math.max(a, b);
    }

    /**
     * Calculates the route from the vehicle to the incident, stores it as the vehicle's planned route
     * (the AccidentDetector reads it) and advances one leg. If there is no route nothing changes.
     * <p>Time: O(W*H) for the route plus O(L) for the move. Space: O(W*H).</p>
     *
     * @return the position of the vehicle after the move
     * @throws RouteNotFoundException   if no path exists
     * @throws InvalidPositionException if the destination is not a valid walkable cell
     */
    public Position moveToIncident(Vehicle vehicle, Position destination)
            throws RouteNotFoundException, InvalidPositionException {
        LinkedList<Position> route = routes.findRoute(vehicle.getPosition(), destination);
        vehicle.setPlannedRoute(route);
        return advance(vehicle, route);
    }
}
