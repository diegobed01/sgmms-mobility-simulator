package model;

import java.io.Serializable;

/**
 * Management action of the operator (assign vehicle, start attention, resolve incident).
 * They are pushed in the actions stack (RF22) so the Incident Panel can show the "last action" with peek().
 */
public class OperatorAction implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ActionType type;
    private final String incidentId;
    private final String vehicleId;
    private final int time;

    /**
     * @param time simulation second when the action happened
     */
    public OperatorAction(ActionType type, String incidentId, String vehicleId, int time) {
        this.type = type;
        this.incidentId = incidentId;
        this.vehicleId = vehicleId;
        this.time = time;
    }

    public ActionType getType() {
        return type;
    }

    public String getIncidentId() {
        return incidentId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public int getTime() {
        return time;
    }

    @Override
    public String toString() {
        switch (type) {
            case ASSIGN_VEHICLE:
                return "Asignó " + vehicleId + " a " + incidentId;
            case START_ATTENTION:
                return vehicleId + " inició la atención de " + incidentId;
            case RESOLVE_INCIDENT:
                return "Resolvió " + incidentId;
            default:
                return type.name();
        }
    }
}
