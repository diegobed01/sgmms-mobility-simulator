package model;

/**
 * Which vehicle type can attend which incident type.
 * PATROL: ROBBERY, and ACCIDENT as support (N4: it can be the only vehicle assigned to an accident).
 * AMBULANCE: ACCIDENT. FIRE_TRUCK: FIRE.
 */
public final class VehicleCompatibility {

    private VehicleCompatibility() {
    }

    /**
     * @return 0 if the vehicle is the natural choice for the incident, 1 if it can only support,
     * -1 if it is not compatible. Time O(1), space O(1).
     */
    public static int rank(VehicleType vehicleType, IncidentType incidentType) {
        if (vehicleType == null || incidentType == null) {
            return -1;
        }
        switch (incidentType) {
            case THEFT:
                return vehicleType == VehicleType.PATROL_CAR ? 0 : -1;
            case FIRE:
                return vehicleType == VehicleType.FIRE_TRUCK ? 0 : -1;
            case ACCIDENT:
                if (vehicleType == VehicleType.AMBULANCE) {
                    return 0;
                }
                return vehicleType == VehicleType.PATROL_CAR ? 1 : -1;
            default:
                return -1;
        }
    }

    public static boolean isCompatible(VehicleType vehicleType, IncidentType incidentType) {
        return rank(vehicleType, incidentType) >= 0;
    }
}
