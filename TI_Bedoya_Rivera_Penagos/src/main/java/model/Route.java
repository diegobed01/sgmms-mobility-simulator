package model;

public class Route {
    private final Position origin;
    private final Position destination;
    private final double distance;

    public Route(Position origin, Position destination, double distance) {
        this.origin = origin;
        this.destination = destination;
        this.distance = distance;
    }

    public Position getOrigin() { return origin; }
    public Position getDestination() { return destination; }
    public double getDistance() { return distance; }
}