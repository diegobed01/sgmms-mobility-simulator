package model;

/**
 * Response-time matrix of the city (CyED RF33), precomputed with Floyd-Warshall. Not implemented yet.
 */
public class ResponseTimeMatrix {

    /** Road-weight units travelled per simulation second. */
    public static final double RESPONSE_SPEED = 1.0;

    public ResponseTimeMatrix(RoadNetworkAnalyzer network) {
    }

    public double getDistance(Position from, Position to) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public double getResponseTime(Position zone) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getRecomputations() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
