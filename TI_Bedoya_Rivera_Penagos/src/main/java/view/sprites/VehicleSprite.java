package view.sprites;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.Vehicle;
import model.VehicleStatus;

/**
 * Sprite of a vehicle: the image depends on its type (patrol, ambulance, fire truck) and a small dot in
 * the corner shows its status (green available, orange en route, red attending, grey out of service).
 */
public class VehicleSprite extends Sprite {

    private final Vehicle vehicle;

    /**
     * @throws IllegalArgumentException if the vehicle or its position is null
     */
    public VehicleSprite(Vehicle vehicle) {
        super(vehicle == null ? null : vehicle.getPosition());
        this.vehicle = vehicle;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    /** @return "patrol", "ambulance" or "fire_truck". */
    @Override
    public String getImageName() {
        return vehicle.getType().name().toLowerCase();
    }

    @Override
    public Color getFallbackColor() {
        switch (vehicle.getType()) {
            case AMBULANCE:
                return Color.WHITE;
            case FIRE_TRUCK:
                return Color.web("#c81e1e");
            default:
                return Color.web("#1e3c8c");
        }
    }

    @Override
    public double getScale() {
        return 0.85;
    }

    /**
     * Colour of the status dot. Time O(1). Space O(1).
     *
     * @throws IllegalArgumentException if the status is null
     */
    public static Color statusColor(VehicleStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("El estado del vehículo no puede ser nulo.");
        }
        switch (status) {
            case AVAILABLE:
                return Color.web("#1e8e3e");
            case EN_ROUTE:
                return Color.web("#f29900");
            case ATTENDING:
                return Color.web("#d93025");
            default:
                return Color.web("#80868b");
        }
    }

    /** Status dot in the upper right corner. */
    @Override
    protected void drawDetails(GraphicsContext gc, double x, double y, double side) {
        double dot = side * 0.3;
        gc.setFill(statusColor(vehicle.getStatus()));
        gc.fillOval(x + side - dot, y, dot, dot);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(1);
        gc.strokeOval(x + side - dot, y, dot, dot);
    }
}
