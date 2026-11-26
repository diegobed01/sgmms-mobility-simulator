package view;

import model.Incident;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.Severity;

/**
 * Texts of the "Incidentes" screen in Spanish. It only turns model values into words; it does not use
 * JavaFX, so it is tested with plain JUnit.
 */
public final class IncidentFormatter {

    private IncidentFormatter() {
    }

    /** @return "Accidente", "Robo" or "Incendio"; "Todos" for null (filters). Time O(1). */
    public static String label(IncidentType type) {
        if (type == null) {
            return "Todos";
        }
        switch (type) {
            case ACCIDENT:
                return "Accidente";
            case ROBBERY:
                return "Robo";
            default:
                return "Incendio";
        }
    }

    /** @return "Baja", "Media" or "Alta"; "Todas" for null. Time O(1). */
    public static String label(Severity severity) {
        if (severity == null) {
            return "Todas";
        }
        switch (severity) {
            case LOW:
                return "Baja";
            case MEDIUM:
                return "Media";
            default:
                return "Alta";
        }
    }

    /** @return "Pendiente", "En proceso" or "Resuelto"; "Sin cambio" for null (keep the state). Time O(1). */
    public static String label(IncidentStatus status) {
        if (status == null) {
            return "Sin cambio";
        }
        switch (status) {
            case PENDING:
                return "Pendiente";
            case IN_PROGRESS:
                return "En proceso";
            default:
                return "Resuelto";
        }
    }

    /** @return "(x, y)" or "-" for null. Time O(1). */
    public static String position(Position position) {
        return position == null ? "-" : "(" + position.getX() + ", " + position.getY() + ")";
    }

    /** @return the vehicle ID or "Sin asignar". Time O(1). */
    public static String vehicle(String vehicleId) {
        return vehicleId == null || vehicleId.trim().isEmpty() ? "Sin asignar" : vehicleId;
    }

    /**
     * Full description of an incident for the detail panel.
     * <p>Time: O(d) for a description of d characters. Space: O(d).</p>
     *
     * @throws IllegalArgumentException if the incident is null
     */
    public static String detail(Incident incident) {
        if (incident == null) {
            throw new IllegalArgumentException("No hay un incidente para mostrar.");
        }
        StringBuilder text = new StringBuilder()
                .append(incident.getId()).append(" - ").append(label(incident.getType()))
                .append("\nGravedad: ").append(label(incident.getSeverity()))
                .append("\nEstado: ").append(label(incident.getStatus()))
                .append("\nUbicación: ").append(position(incident.getLocation()))
                .append("\nVehículo: ").append(vehicle(incident.getAssignedVehicleId()))
                .append("\nGenerado en el segundo ").append(incident.getGenerationTime());
        if (incident.getResolutionTime() != null) {
            text.append("\nResuelto en el segundo ").append(incident.getResolutionTime());
        }
        return text.append("\n").append(incident.getDescription()).toString();
    }
}
