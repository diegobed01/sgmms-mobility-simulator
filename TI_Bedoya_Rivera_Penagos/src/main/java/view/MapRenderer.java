package view;

import exceptions.InvalidPositionException;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.CellType;
import model.CityMap;
import model.Direction;
import model.Position;
import model.Vehicle;
import model.structures.LinkedList;
import view.sprites.Sprite;
import view.sprites.SpriteFactory;
import view.sprites.SpriteSheet;

/**
 * Draws the traffic map on a canvas (RF-2). It only READS the model: it never changes the map nor the
 * operator, and it does not know the controller (MVC). The controller calls {@link #draw} after every change.
 * <p>
 * Each call repaints everything, in layers: background, cells, grid lines, vehicles and the operator.
 * Every element is a {@link Sprite} made by the {@link SpriteFactory}; the renderer draws them all the
 * same way (polymorphism). The colours of {@link #colorOf} are used if an image cannot be loaded.
 * </p>
 */
public class MapRenderer {

    private static final Color BACKGROUND = Color.web("#f1f3f4");
    private static final Color GRID_LINE = Color.web("#ffffff", 0.35);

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
     * Repaints the whole canvas with the operator looking down and no vehicles.
     * <p>Time: O(w * h) for a map of w columns and h rows. Space: O(1).</p>
     *
     * @param gc       graphics context of the canvas
     * @param width    width of the canvas in pixels
     * @param height   height of the canvas in pixels
     * @param map      map to draw (a null map leaves only the background)
     * @param operator position of the operator, or null if it is not shown
     */
    public void draw(GraphicsContext gc, double width, double height, CityMap map, Position operator) {
        draw(gc, width, height, map, operator, null, null);
    }

    /**
     * Repaints the whole canvas with sprites.
     * <p>Time: O(w * h + v) for v vehicles. Space: O(1) besides the cached images.</p>
     *
     * @param facing   direction the operator looks to (null = down)
     * @param vehicles vehicles to draw, or null for none; vehicles outside the map are skipped
     */
    public void draw(GraphicsContext gc, double width, double height, CityMap map, Position operator,
                     Direction facing, LinkedList<Vehicle> vehicles) {
        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, width, height);
        if (map == null) {
            return;
        }
        MapGeometry geometry = new MapGeometry(map.getWidth(), map.getHeight(), width, height);
        SpriteSheet sheet = SpriteSheet.getInstance();
        gc.setImageSmoothing(false); // pixel art: keep the edges sharp when the cell is bigger than 32 px
        drawCells(gc, map, geometry, sheet);
        drawGrid(gc, map, geometry);
        if (vehicles != null) {
            for (Vehicle vehicle : vehicles) {
                if (vehicle != null && map.isInside(vehicle.getPosition())) {
                    SpriteFactory.forVehicle(vehicle).draw(gc, geometry, sheet);
                }
            }
        }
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
}
