package model;

import model.structures.LinkedList;

/** Result of a least-cost route query: the total cost and the ordered positions. */
public class LeastCostRoute {

    private final double cost;
    private final LinkedList<Position> route;
    private final boolean reachable;

    LeastCostRoute(double cost, LinkedList<Position> route, boolean reachable) {
        this.cost = cost;
        this.route = route;
        this.reachable = reachable;
    }

    /** @return the total cost, or Double.POSITIVE_INFINITY if the destination is not reachable. */
    public double getCost() {
        return cost;
    }

    /** @return the route from origin to destination, or an empty list if it is not reachable. */
    public LinkedList<Position> getRoute() {
        return route;
    }

    public boolean isReachable() {
        return reachable;
    }
}
