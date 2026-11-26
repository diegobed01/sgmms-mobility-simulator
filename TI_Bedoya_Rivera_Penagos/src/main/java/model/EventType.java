package model;

/**
 * Types of simulation events, stored in the events queue (RF18, RF24).
 */
public enum EventType {
    INCIDENT_GENERATED,
    VEHICLE_ASSIGNED,
    VEHICLE_STATUS_CHANGED,
    INCIDENT_RESOLVED
}
