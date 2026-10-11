package model;

import java.io.Serializable;

/**
 * A road: an undirected connection between two adjacent walkable cells.
 * Its weight is the base distance multiplied by the congestion factor (both 1.0 by default).
 * Two roads are equal if they join the same two cells, in either order.
 */
public class Road implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Position from;
    private final Position to;
    private double baseDistance = 1.0;
    private double congestionFactor = 1.0;

    public Road(Position from, Position to) {
        this.from = from;
        this.to = to;
    }

    public Position getFrom() {
        return from;
    }

    public Position getTo() {
        return to;
    }

    public double getBaseDistance() {
        return baseDistance;
    }

    public double getCongestionFactor() {
        return congestionFactor;
    }

    /** @return base distance x congestion factor. */
    public double getWeight() {
        return baseDistance * congestionFactor;
    }

    void setBaseDistance(double baseDistance) {
        this.baseDistance = baseDistance;
    }

    void setCongestionFactor(double congestionFactor) {
        this.congestionFactor = congestionFactor;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Road)) {
            return false;
        }
        Road that = (Road) other;
        return (java.util.Objects.equals(from, that.from) && java.util.Objects.equals(to, that.to))
                || (java.util.Objects.equals(from, that.to) && java.util.Objects.equals(to, that.from));
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hashCode(from) + java.util.Objects.hashCode(to); // symmetric on purpose
    }

    @Override
    public String toString() {
        return from + "-" + to;
    }
}
