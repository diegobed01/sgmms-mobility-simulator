package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Action of the operator. There are two kinds of use:
 * <ul>
 *   <li>Management actions (assign vehicle, start attention, resolve incident) are pushed in the
 *       actions stack (RF22) so the Incident Panel can show the "last action" with peek().</li>
 *   <li>Every action can also be recorded in the {@link OperatorHistory} (RF-17), which stamps the
 *       date and time when it is recorded.</li>
 * </ul>
 */
public class OperatorAction implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ActionType type;
    private final String incidentId;
    private final String vehicleId;
    private final int time;
    private final String description;
    private LocalDateTime dateTime;

    /**
     * Management action with its incident and vehicle (RF22).
     *
     * @param time simulation second when the action happened
     */
    public OperatorAction(ActionType type, String incidentId, String vehicleId, int time) {
        this.type = type;
        this.incidentId = incidentId;
        this.vehicleId = vehicleId;
        this.time = time;
        this.description = null;
    }

    /**
     * Action described with free text, for the history (RF-17). It does not validate:
     * {@link OperatorHistory#recordAction(OperatorAction)} rejects invalid actions.
     */
    public OperatorAction(ActionType type, String description) {
        this.type = type;
        this.incidentId = null;
        this.vehicleId = null;
        this.time = 0;
        this.description = description;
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

    /** @return the free-text description, or the generated one for management actions. */
    public String getDescription() {
        return description != null ? description : toString();
    }

    /** @return date and time when the action was recorded in the history, or null if it was not recorded. */
    public LocalDateTime getDateTime() {
        return dateTime;
    }

    /** Stamps the moment the action is recorded. Only {@link OperatorHistory} calls it. */
    void markRecorded(LocalDateTime when) {
        this.dateTime = when;
    }

    @Override
    public String toString() {
        if (description != null) {
            return description;
        }
        if (type == null) {
            return "Acción sin tipo";
        }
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
