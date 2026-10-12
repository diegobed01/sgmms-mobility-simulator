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
