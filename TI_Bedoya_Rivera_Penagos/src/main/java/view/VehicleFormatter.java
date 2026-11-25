package view;

import model.Position;
import model.VehicleStatus;
import model.VehicleType;

/**
 * Texts of the "Vehículos" screen (in Spanish). It does not use JavaFX, so it is tested with plain JUnit.
 */
public final class VehicleFormatter {

    /** Text of the "any value" option of the filters. */
    public static final String ALL = "Todos";

    private VehicleFormatter() {
    }

    /** @return the name of the type shown to the operator, or {@link #ALL} for null. Time O(1). */
    public static String label(VehicleType type) {
        if (type == null) {
            return ALL;
        }
        switch (type) {
            case PATROL:
                return "Patrulla";
            case AMBULANCE:
                return "Ambulancia";
            default:
                return "Camión de bomberos";
        }
    }

    /** @return the name of the state shown to the operator, or {@link #ALL} for null. Time O(1). */
    public static String label(VehicleStatus status) {
        if (status == null) {
            return ALL;
        }
        switch (status) {
            case AVAILABLE:
                return "Disponible";
            case EN_ROUTE:
                return "En camino";
            case ATTENDING:
                return "Atendiendo";
            default:
                return "Fuera de servicio";
        }
    }

    /** @return "(x, y)", or "-" if there is no position. Time O(1). */
    public static String position(Position position) {
        return position == null ? "-" : "(" + position.getX() + ", " + position.getY() + ")";
    }

    /** @return the incident ID, or "Ninguno" when the vehicle is not assigned. Time O(1). */
    public static String incident(String incidentId) {
        return incidentId == null || incidentId.isEmpty() ? "Ninguno" : incidentId;
    }
}
