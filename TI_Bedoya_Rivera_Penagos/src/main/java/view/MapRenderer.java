package view;

import exceptions.InvalidPositionException;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import model.CellType;
import model.CityMap;
import model.Position;

/**
 * Draws the traffic map on a canvas (RF-2). It only READS the model: it never changes the map nor the
 * operator, and it does not know the controller (MVC). The controller calls {@link #draw} after every change.
 * <p>
 * Each call repaints everything, in layers: background, cells by type, grid lines and the operator.
 * </p>
 */
public class MapRenderer {

    private static final Color BACKGROUND = Color.web("#f1f3f4");
    private static final Color GRID_LINE = Color.web("#ffffff");
    private static final Color OPERATOR_FILL = Color.web("#1a73e8");
    private static final Color OPERATOR_BORDER = Color.WHITE;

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
     * Repaints the whole canvas.
     * <p>Time: O(w * h) for a map of w columns and h rows. Space: O(1).</p>
     *
     * @param gc       graphics context of the canvas
     * @param width    width of the canvas in pixels
     * @param height   height of the canvas in pixels
     * @param map      map to draw (a null map leaves only the background)
     * @param operator position of the operator, or null if it is not shown
     */
    public void draw(GraphicsContext gc, double width, double height, CityMap map, Position operator) {
        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, width, height);
        if (map == null) {
            return;
        }
        MapGeometry geometry = new MapGeometry(map.getWidth(), map.getHeight(), width, height);
        double size = geometry.getCellSize();
        drawCells(gc, map, geometry);
        drawGrid(gc, map, geometry);
        if (operator != null && map.isInside(operator)) {
            drawOperator(gc, geometry, size, operator);
        }
    }

    private void drawCells(GraphicsContext gc, CityMap map, MapGeometry geometry) {
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                try {
                    gc.setFill(colorOf(map.getCellType(x, y)));
                } catch (InvalidPositionException e) {
                    gc.setFill(BACKGROUND); // cannot happen: x and y are inside the map
                }
                gc.fillRect(geometry.cellX(x), geometry.cellY(y), geometry.getCellSize(), geometry.getCellSize());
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

    private void drawOperator(GraphicsContext gc, MapGeometry geometry, double size, Position operator) {
        double margin = size * 0.15;
        double x = geometry.cellX(operator.getX()) + margin;
        double y = geometry.cellY(operator.getY()) + margin;
        double diameter = size - 2 * margin;
        gc.setFill(OPERATOR_FILL);
        gc.fillOval(x, y, diameter, diameter);
        gc.setStroke(OPERATOR_BORDER);
        gc.setLineWidth(2);
        gc.strokeOval(x, y, diameter, diameter);
    }
}
