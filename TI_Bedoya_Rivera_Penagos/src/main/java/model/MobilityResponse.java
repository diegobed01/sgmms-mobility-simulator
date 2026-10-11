package model;

public class MobilityResponse {
    private final double distance;
    private final double estimatedTime;

    public MobilityResponse(double distance, double estimatedTime) {
        this.distance = distance;
        this.estimatedTime = estimatedTime;
    }

    public double getDistance() { return distance; }
    public double getEstimatedTime() { return estimatedTime; }
}