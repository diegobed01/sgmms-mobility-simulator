package model;

/**
 * Lets the VehicleManager ask for the state of an incident without depending on the IncidentManager.
 * Counterpart of {@link VehicleLookup}: each manager knows the other only through a small interface.
 */
public interface IncidentLookup {

    /** @return the state of the incident, or null if no incident has that ID. */
    IncidentStatus statusOf(String incidentId);
}
