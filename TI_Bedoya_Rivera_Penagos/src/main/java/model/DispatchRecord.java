package model;

import model.structures.LinkedList;

import java.io.Serializable;

/**
 * Routing decision taken when a vehicle was dispatched to an incident (CyED RF32 and RF35).
 * Not implemented yet.
 */
public class DispatchRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** A route is wasteful when its cost is above this ratio times the optimum. */
    public static final double WASTE_RATIO = 1.5;

    public DispatchRecord(String incidentId, String vehicleId, LinkedList<Position> route, double routeCost,
                          double optimalCost, int generationTime, int assignedAt) {
    }

    public String getIncidentId() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public String getVehicleId() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public LinkedList<Position> getRoute() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public double getRouteCost() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public double getOptimalCost() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int getAssignedAt() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public double getEstimatedTravelTime() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public double getEstimatedAttentionTime() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isOptimal() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isWasteful() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
