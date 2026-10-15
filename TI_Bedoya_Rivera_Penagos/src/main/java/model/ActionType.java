package model;

/**
 * Types of management actions of the operator, stored in the actions stack (RF22).
 */
public enum ActionType {
    MOVEMENT,
    ASSIGN_VEHICLE,
    START_ATTENTION,
    RESOLVE_INCIDENT
}