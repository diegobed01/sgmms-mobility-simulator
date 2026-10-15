package model;

/**
 * Notified by the DispatchManager every time an incident is resolved, so the score can be calculated
 * without the DispatchManager depending on the ScoreCalculator (RF-14).
 */
public interface ResolutionListener {

    /** @param resolved the incident, already RESOLVED, with its resolutionTime defined. */
    void incidentResolved(Incident resolved);
}
