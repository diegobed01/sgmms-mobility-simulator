package view;

import exceptions.InvalidPositionException;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import model.CellType;
import model.CityMap;
import model.Direction;
import model.Incident;
import model.IncidentType;
import model.Position;
import model.Road;
import model.Severity;
import model.Vehicle;
import model.VehicleStatus;
import model.VehicleType;
import model.structures.LinkedList;
import view.sprites.Sprite;
import view.sprites.SpriteFactory;
import view.sprites.SpriteSheet;

/**
 * Draws the traffic map on a canvas (RF-2, RF-12). It only READS the model through a {@link MapSnapshot}: it never
 * changes the map, the vehicles or the incidents, and it does not know the controller (MVC). The controller calls
 * {@link #draw} after every change.
 * <p>
 * Each call repaints everything, in layers (from back to front): background, cells, grid lines, emergency
 * corridors, planned routes, incidents, vehicles and the operator. Cells, vehicles and the operator are
 * {@link Sprite}s made by the {@link SpriteFactory} and drawn the same way (polymorphism); the colours of
 * {@link #colorOf} are used if an image cannot be loaded. Incidents, corridors and routes are drawn as shapes.
 * </p>
 */
public class MapRenderer {

    private static final Color BACKGROUND = Color.web("#f1f3f4");
    private static final Color GRID_LINE = Color.web("#ffffff", 0.35);
    private static final Color CORRIDOR = Color.web("#00c853", 0.85);
    private static final Color BLOCKED = Color.web("#d50000");
    private static final Color ROUTE = Color.web("#1a237e", 0.8);
    private static final Color MARK_TEXT = Color.WHITE;

    /**
     * Colour of each kind of cell. Time: O(1). Space: O(1).
     *
     * @throws IllegalArgumentException if the type is null
     */
    public static Color colorOf(CellType type) {
        if (type == null) {
            throw new IllegalArgumentException("El tipo de celda no puede ser nulo.");
        }
        switch (type) {
            case ROAD:
                return Color.web("#cfd2d6");
            case OBSTACLE:
                return Color.web("#3c4043");
            case RESIDENTIAL:
                return Color.web("#a8d5a2");
            case COMMERCIAL:
                return Color.web("#f2c46d");
            case MAIN_ROAD:
                return Color.web("#7a8794");
            default:
                return BACKGROUND;
        }
    }

    /**
     * Fill colour of a vehicle: one colour per type, grey when it is out of service. The map draws vehicles with
     * sprites; this colour is kept for other views that need a flat colour. Time: O(1). Space: O(1).
     *
     * @throws IllegalArgumentException if the type or the status is null
     */
    public static Color vehicleColor(VehicleType type, VehicleStatus status) {
        if (type == null || status == null) {
            throw new IllegalArgumentException("El tipo y el estado del vehículo no pueden ser nulos.");
        }
        if (status == VehicleStatus.OUT_OF_SERVICE) {
            return Color.web("#9aa0a6");
        }
        switch (type) {
            case PATROL:
                return Color.web("#6a1b9a");
            case AMBULANCE:
                return Color.web("#00897b");
            case FIRE_TRUCK:
                return Color.web("#c62828");
            default:
                return Color.GRAY;
        }
    }

    /**
     * Border colour of a vehicle, which shows its state: white if available, amber if en route, green if attending
     * and dark grey if out of service. Time: O(1). Space: O(1).
     *
     * @throws IllegalArgumentException if the status is null
     */
    public static Color vehicleBorderColor(VehicleStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("El estado del vehículo no puede ser nulo.");
        }
        switch (status) {
            case EN_ROUTE:
                return Color.web("#ffb300");
            case ATTENDING:
                return Color.web("#43a047");
            case OUT_OF_SERVICE:
                return Color.web("#5f6368");
            case AVAILABLE:
            default:
                return Color.WHITE;
        }
    }

    /** Letter written on a vehicle: P (patrulla), A (ambulancia), B (bomberos). Time: O(1). Space: O(1). */
    public static String vehicleLetter(VehicleType type) {
        if (type == null) {
            throw new IllegalArgumentException("El tipo de vehículo no puede ser nulo.");
        }
        switch (type) {
            case PATROL:
                return "P";
            case AMBULANCE:
                return "A";
            case FIRE_TRUCK:
                return "B";
            default:
                return "?";
        }
    }

    /**
     * Fill colour of an incident: one colour per type. Time: O(1). Space: O(1).
     *
     * @throws IllegalArgumentException if the type is null
     */
    public static Color incidentColor(IncidentType type) {
        if (type == null) {
            throw new IllegalArgumentException("El tipo de incidente no puede ser nulo.");
        }
        switch (type) {
            case ACCIDENT:
                return Color.web("#e65100");
            case ROBBERY:
                return Color.web("#ad1457");
            case FIRE:
                return Color.web("#b71c1c");
            default:
                return Color.GRAY;
        }
    }

    /** Letter written on an incident: A (accidente), R (robo), F (incendio). Time: O(1). Space: O(1). */
    public static String incidentLetter(IncidentType type) {
        if (type == null) {
            throw new IllegalArgumentException("El tipo de incidente no puede ser nulo.");
        }
        switch (type) {
            case ACCIDENT:
                return "A";
            case ROBBERY:
                return "R";
            case FIRE:
                return "F";
            default:
                return "?";
        }
    }

    /**
     * Size of the incident mark as a fraction of the cell: the more serious, the bigger. Time: O(1). Space: O(1).
     *
     * @throws IllegalArgumentException if the severity is null
     */
    public static double incidentScale(Severity severity) {
        if (severity == null) {
            throw new IllegalArgumentException("La gravedad no puede ser nula.");
        }
        switch (severity) {
            case LOW:
                return 0.55;
            case MEDIUM:
                return 0.70;
            case HIGH:
                return 0.90;
            default:
                return 0.55;
        }
    }

    /**
     * Repaints the whole canvas with the map and the operator only (RF-2), the operator looking down.
     * <p>Time: O(w * h). Space: O(1).</p>
     */
    public void draw(GraphicsContext gc, double width, double height, CityMap map, Position operator) {
        draw(gc, width, height, MapSnapshot.of(map, operator), null);
    }

    /**
     * Repaints the map, the vehicles and the operator looking to {@code facing} (no incidents or corridors).
     * <p>Time: O(w * h + v) for v vehicles. Space: O(1) besides the cached images.</p>
     *
     * @param facing   direction the operator looks to (null = down)
     * @param vehicles vehicles to draw, or null for none; vehicles outside the map are skipped
     */
    public void draw(GraphicsContext gc, double width, double height, CityMap map, Position operator,
                     Direction facing, LinkedList<Vehicle> vehicles) {
        draw(gc, width, height, new MapSnapshot(map, operator, vehicles, null, null), facing);
    }

    /**
     * Repaints the whole canvas with every layer, the operator looking down.
     * <p>Time: the same as {@link #draw(GraphicsContext, double, double, MapSnapshot, Direction)}.</p>
     */
    public void draw(GraphicsContext gc, double width, double height, MapSnapshot snapshot) {
        draw(gc, width, height, snapshot, null);
    }

    /**
     * Repaints the whole canvas with every layer.
     * <p>Time: O(w * h + r + v + i) for a map of w columns and h rows, r corridor roads, v vehicles (plus the
     * length of their planned routes) and i incidents. Space: O(1).</p>
     *
     * @param gc       graphics context of the canvas
     * @param width    width of the canvas in pixels
     * @param height   height of the canvas in pixels
     * @param snapshot what to draw (a snapshot without map leaves only the background)
     * @param facing   direction the operator looks to (null = down)
     */
    public void draw(GraphicsContext gc, double width, double height, MapSnapshot snapshot, Direction facing) {
        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, width, height);
        if (snapshot == null || snapshot.getMap() == null) {
            return;
        }
        CityMap map = snapshot.getMap();
        MapGeometry geometry = new MapGeometry(map.getWidth(), map.getHeight(), width, height);
        SpriteSheet sheet = SpriteSheet.getInstance();
        gc.setImageSmoothing(false); // pixel art: keep the edges sharp when the cell is bigger than 32 px
        drawCells(gc, map, geometry, sheet);
        drawGrid(gc, map, geometry);
        drawCorridors(gc, map, geometry, snapshot.getCorridors());
        drawBlockedRoads(gc, map, geometry, snapshot.getBlockedRoads());
        drawPlannedRoutes(gc, map, geometry, snapshot.getVehicles());
        drawIncidents(gc, map, geometry, snapshot.getIncidents());
        drawVehicles(gc, map, geometry, sheet, snapshot.getVehicles());
        Position operator = snapshot.getOperator();
        if (operator != null && map.isInside(operator)) {
            SpriteFactory.forOperator(operator, facing).draw(gc, geometry, sheet);
        }
    }

    private void drawCells(GraphicsContext gc, CityMap map, MapGeometry geometry, SpriteSheet sheet) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                try {
                    SpriteFactory.forCell(map, x, y).draw(gc, geometry, sheet);
                } catch (InvalidPositionException e) {
                    // cannot happen: x and y are inside the map
                }
            }
        }
    }

    private void drawGrid(GraphicsContext gc, CityMap map, MapGeometry geometry) {
        gc.setStroke(GRID_LINE);
        gc.setLineWidth(1);
        double left = geometry.cellX(0);
        double top = geometry.cellY(0);
        double right = geometry.cellX(map.getWidth());
        double bottom = geometry.cellY(map.getHeight());
        for (int x = 0; x <= map.getWidth(); x++) {
            gc.strokeLine(geometry.cellX(x), top, geometry.cellX(x), bottom);
        }
        for (int y = 0; y <= map.getHeight(); y++) {
            gc.strokeLine(left, geometry.cellY(y), right, geometry.cellY(y));
        }
    }

    /** Emergency corridors (RF-12): a thick green line between the centres of the two ends of each road. */
    private void drawCorridors(GraphicsContext gc, CityMap map, MapGeometry geometry, LinkedList<Road> corridors) {
        gc.setStroke(CORRIDOR);
        gc.setLineWidth(Math.max(2, geometry.getCellSize() * 0.18));
        for (Road road : corridors) {
            if (road != null && map.isInside(road.getFrom()) && map.isInside(road.getTo())) {
                gc.strokeLine(centerX(geometry, road.getFrom()), centerY(geometry, road.getFrom()),
                        centerX(geometry, road.getTo()), centerY(geometry, road.getTo()));
            }
        }
    }

    /**
     * Blocked roads (CyED RF31): a thick red line between the two cells with a red "X" in the middle,
     * so the operator sees where the vehicles can no longer pass.
     */
    private void drawBlockedRoads(GraphicsContext gc, CityMap map, MapGeometry geometry, LinkedList<Road> blocked) {
        double size = geometry.getCellSize();
        for (Road road : blocked) {
            if (road == null || !map.isInside(road.getFrom()) || !map.isInside(road.getTo())) {
                continue;
            }
            double x1 = centerX(geometry, road.getFrom());
            double y1 = centerY(geometry, road.getFrom());
            double x2 = centerX(geometry, road.getTo());
            double y2 = centerY(geometry, road.getTo());
            gc.setStroke(BLOCKED);
            gc.setLineWidth(Math.max(3, size * 0.16));
            gc.strokeLine(x1, y1, x2, y2);
            double mx = (x1 + x2) / 2;
            double my = (y1 + y2) / 2;
            double r = Math.max(5, size * 0.22);
            gc.setFill(Color.WHITE);
            gc.fillOval(mx - r * 1.2, my - r * 1.2, r * 2.4, r * 2.4);
            gc.setLineWidth(Math.max(2, size * 0.09));
            gc.strokeLine(mx - r, my - r, mx + r, my + r);
            gc.strokeLine(mx - r, my + r, mx + r, my - r);
        }
    }

    /** Planned route of the vehicles that are en route: a dashed line through the centres of its cells. */
    private void drawPlannedRoutes(GraphicsContext gc, CityMap map, MapGeometry geometry, LinkedList<Vehicle> vehicles) {
        gc.setStroke(ROUTE);
        gc.setLineWidth(Math.max(1.5, geometry.getCellSize() * 0.07));
        double dash = Math.max(3, geometry.getCellSize() * 0.2);
        gc.setLineDashes(dash, dash);
        for (Vehicle vehicle : vehicles) {
            LinkedList<Position> route = vehicle.getPlannedRoute();
            if (vehicle.getStatus() != VehicleStatus.EN_ROUTE || route == null || route.size() < 2) {
                continue;
            }
            Position previous = null;
            for (Position step : route) {
                if (previous != null && map.isInside(previous) && map.isInside(step)) {
                    gc.strokeLine(centerX(geometry, previous), centerY(geometry, previous),
                            centerX(geometry, step), centerY(geometry, step));
                }
                previous = step;
            }
        }
        gc.setLineDashes((double[]) null);
    }

    /** Active incidents: a diamond with the letter of its type; the more serious, the bigger. */
    private void drawIncidents(GraphicsContext gc, CityMap map, MapGeometry geometry, LinkedList<Incident> incidents) {
        for (Incident incident : incidents) {
            Position at = incident.getLocation();
            if (at == null || !map.isInside(at)) {
                continue;
            }
            double half = geometry.getCellSize() * incidentScale(incident.getSeverity()) / 2;
            double cx = centerX(geometry, at);
            double cy = centerY(geometry, at);
            gc.setFill(incidentColor(incident.getType()));
            gc.fillPolygon(new double[]{cx, cx + half, cx, cx - half}, new double[]{cy - half, cy, cy + half, cy}, 4);
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(1.5);
            gc.strokePolygon(new double[]{cx, cx + half, cx, cx - half}, new double[]{cy - half, cy, cy + half, cy}, 4);
            drawLetter(gc, incidentLetter(incident.getType()), cx, cy, geometry.getCellSize() * 0.32);
        }
    }

    /**
     * Vehicles: the sprite of its type, with a dot that shows its state (see the vehicle sprite). When several
     * vehicles are on the same cell (two that crashed and the ambulance that attends them) they are drawn
     * smaller, side by side, so none of them is hidden under another one.
     * <p>Time: O(v²) for v vehicles (each one counts the others on its cell). Space: O(1).</p>
     */
    private void drawVehicles(GraphicsContext gc, CityMap map, MapGeometry geometry, SpriteSheet sheet,
                              LinkedList<Vehicle> vehicles) {
        for (Vehicle vehicle : vehicles) {
            if (vehicle != null && vehicle.getPosition() != null && map.isInside(vehicle.getPosition())) {
                int slot = 0;
                int slots = 0;
                for (Vehicle other : vehicles) {
                    if (other != null && vehicle.getPosition().equals(other.getPosition())) {
                        if (other == vehicle) {
                            slot = slots;
                        }
                        slots++;
                    }
                }
                SpriteFactory.forVehicle(vehicle).draw(gc, geometry, sheet, slot, slots);
            }
        }
    }

    private void drawLetter(GraphicsContext gc, String letter, double cx, double cy, double fontSize) {
        gc.setFill(MARK_TEXT);
        gc.setFont(Font.font("System", FontWeight.BOLD, Math.max(8, fontSize)));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText(letter, cx, cy);
    }

    private static double centerX(MapGeometry geometry, Position position) {
        return geometry.cellX(position.getX()) + geometry.getCellSize() / 2;
    }

    private static double centerY(MapGeometry geometry, Position position) {
        return geometry.cellY(position.getY()) + geometry.getCellSize() / 2;
    }
}
