package model;

public class Road {
    private final Position origin;
    private final Position destination;

    public Road(Position origin, Position destination) {
        this.origin = origin;
        this.destination = destination;
    }

    public Position getOrigin() { return origin; }
    public Position getDestination() { return destination; }
}