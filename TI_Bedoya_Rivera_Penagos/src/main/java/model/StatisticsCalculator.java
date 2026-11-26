package model;

import exceptions.InvalidIndicatorDataException;
import model.structures.LinkedList;

/**
 * Computes the {@link IncidentStatistics} shown in the "Estadísticas" screen (APO II, Entrega 3).
 * It does not keep state: it receives a copy of the incidents (taken inside the lock of
 * IncidentManager) and returns a new immutable object, so it is safe to call from any thread.
 */
public class StatisticsCalculator {

    /**
     * Walks the incidents once and counts them by status, type and severity. The resolution time of an
     * incident is {@code resolutionTime - generationTime} (simulation seconds).
     * <p>Time: O(n) for n incidents. Space: O(t + s) for t types and s severities.</p>
     *
     * @param incidents every incident registered (active and resolved)
     * @return the statistics; all in zero if the list is empty
     * @throws InvalidIndicatorDataException if the list is null, has a null element, or a resolved
     *                                       incident has no resolution time or one before its generation
     */
    public IncidentStatistics calculate(LinkedList<Incident> incidents) throws InvalidIndicatorDataException {
        if (incidents == null) {
            throw new InvalidIndicatorDataException("La lista de incidentes no puede ser nula.");
        }
        int types = IncidentType.values().length;
        int[] activeByType = new int[types];
        int[] resolvedByType = new int[types];
        long[] secondsByType = new long[types];
        int[] bySeverity = new int[Severity.values().length];
        int pending = 0;
        int inProgress = 0;
        int resolved = 0;
        long totalSeconds = 0;

        for (Incident incident : incidents) {
            if (incident == null) {
                throw new InvalidIndicatorDataException("La lista de incidentes contiene un elemento nulo.");
            }
            int type = incident.getType().ordinal();
            bySeverity[incident.getSeverity().ordinal()]++;
            switch (incident.getStatus()) {
                case PENDING:
                    pending++;
                    activeByType[type]++;
                    break;
                case IN_PROGRESS:
                    inProgress++;
                    activeByType[type]++;
                    break;
                default:
                    int seconds = resolutionSeconds(incident);
                    resolved++;
                    resolvedByType[type]++;
                    secondsByType[type] += seconds;
                    totalSeconds += seconds;
                    break;
            }
        }

        double[] averageByType = new double[types];
        for (int i = 0; i < types; i++) {
            averageByType[i] = resolvedByType[i] == 0 ? 0 : (double) secondsByType[i] / resolvedByType[i];
        }
        double average = resolved == 0 ? 0 : (double) totalSeconds / resolved;
        return new IncidentStatistics(pending + inProgress + resolved, pending, inProgress, resolved,
                activeByType, resolvedByType, bySeverity, average, averageByType);
    }

    private static int resolutionSeconds(Incident incident) throws InvalidIndicatorDataException {
        Integer end = incident.getResolutionTime();
        if (end == null) {
            throw new InvalidIndicatorDataException(
                    "El incidente " + incident.getId() + " está resuelto pero no tiene tiempo de resolución.");
        }
        int seconds = end - incident.getGenerationTime();
        if (seconds < 0) {
            throw new InvalidIndicatorDataException("El incidente " + incident.getId()
                    + " tiene un tiempo de resolución anterior a su generación.");
        }
        return seconds;
    }
}
