package model;

import exceptions.InvalidIndicatorDataException;
import model.structures.LinkedList;

/**
 * Keeps the indicators of the Monitoring Center up to date (RF-13).
 * Methods are synchronized because the simulation threads refresh it while the view reads it.
 */
public class IndicatorService {

    private Indicators indicators = new Indicators(0, 0, 0, 0, 0, 0);

    public IndicatorService() {
    }

    /** @return the last valid snapshot of the indicators. Time O(1). */
    public synchronized Indicators getIndicators() {
        return indicators;
    }

    /**
     * Recalculates the indicators from the active incidents, the vehicles and the operator score.
     * If the data is invalid the previous values are kept.
     * <p>Time: O(i + v) for i incidents and v vehicles. Space: O(1).</p>
     *
     * @throws InvalidIndicatorDataException if a list is null or has a null element, the score is
     *                                       negative, or an incident is RESOLVED (not active)
     */
    public synchronized void refresh(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles, int score)
            throws InvalidIndicatorDataException {
        if (incidents == null) {
            throw new InvalidIndicatorDataException("La lista de incidentes no puede ser nula.");
        }
        if (vehicles == null) {
            throw new InvalidIndicatorDataException("La lista de vehículos no puede ser nula.");
        }
        if (score < 0) {
            throw new InvalidIndicatorDataException("El puntaje no puede ser negativo: " + score + ".");
        }
        int accidents = 0;
        int robberies = 0;
        int fires = 0;
        int total = 0;
        for (Incident incident : incidents) {
            if (incident == null) {
                throw new InvalidIndicatorDataException("La lista de incidentes contiene un elemento nulo.");
            }
            if (incident.getStatus() == IncidentStatus.RESOLVED) {
                throw new InvalidIndicatorDataException(
                        "El incidente " + incident.getId() + " está resuelto y no es un incidente activo.");
            }
            total++;
            switch (incident.getType()) {
                case ACCIDENT: accidents++; break;
                case ROBBERY: robberies++; break;
                default: fires++; break;
            }
        }
        int available = 0;
        for (Vehicle vehicle : vehicles) {
            if (vehicle == null) {
                throw new InvalidIndicatorDataException("La lista de vehículos contiene un elemento nulo.");
            }
            if (vehicle.getStatus() == VehicleStatus.AVAILABLE) {
                available++;
            }
        }
        indicators = new Indicators(total, accidents, robberies, fires, available, score);
    }

    /**
     * Recalculates the indicators including the graph ones (CyED RF30 and RF33a). Not implemented yet.
     */
    public synchronized void refresh(LinkedList<Incident> incidents, LinkedList<Vehicle> vehicles, int score,
                                     RoadNetworkAnalyzer network, ResponseTimeMatrix matrix)
            throws InvalidIndicatorDataException {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** @return estimated response time from the Monitoring Center to a zone (CyED RF33a). Not implemented yet. */
    public synchronized double getZoneResponseTime(Position zone) throws InvalidIndicatorDataException {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
