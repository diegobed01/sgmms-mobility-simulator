package model;

import exceptions.InvalidMapException;
import exceptions.InvalidPositionException;

/**
 * Grid representation of the city. The matrix is read by rows: grid[y][x].
 * Codes: 0 road, 1 obstacle, 2 residential, 3 commercial, 4 main road.
 * "Restricted zone" is a synonym of OBSTACLE (N5): every other cell inside the map is walkable.
 */
public class CityMap {

    private final CellType[][] cells;
    private final int width;
    private final int height;

    /**
     * Builds a map from a rectangular matrix of codes between 0 and 4.
     * <p>Time: best O(n), average O(n), worst O(n) with n = rows x columns.
     * Space: O(n) (a defensive copy of the cells).</p>
     *
     * @throws InvalidMapException if the matrix is null, empty, not rectangular or has an unknown code
     */
    public CityMap(int[][] grid) throws InvalidMapException {
        if (grid == null || grid.length == 0) {
            throw new InvalidMapException("La matriz del mapa no puede ser nula ni vacía.");
        }
        if (grid[0] == null || grid[0].length == 0) {
            throw new InvalidMapException("La matriz del mapa no puede tener filas vacías.");
        }
        this.height = grid.length;
        this.width = grid[0].length;
        this.cells = new CellType[height][width];
        for (int row = 0; row < height; row++) {
            if (grid[row] == null || grid[row].length != width) {
                throw new InvalidMapException("La matriz del mapa debe ser rectangular: la fila " + row
                        + " tiene una longitud distinta a " + width + ".");
            }
            for (int col = 0; col < width; col++) {
                cells[row][col] = CellType.fromCode(grid[row][col]);
            }
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** @return true if the coordinate is inside the map limits. Time O(1), space O(1). */
    public boolean isInside(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public boolean isInside(Position position) {
        return position != null && isInside(position.getX(), position.getY());
    }

    /**
     * Returns the cell type of a coordinate.
     * <p>Time: O(1) in every case. Space: O(1).</p>
     *
     * @throws InvalidPositionException if the coordinate is outside the map
     */
    public CellType getCellType(int x, int y) throws InvalidPositionException {
        if (!isInside(x, y)) {
            throw new InvalidPositionException("La posición (" + x + "," + y + ") está fuera del mapa de "
                    + height + " filas x " + width + " columnas.");
        }
        return cells[y][x];
    }

    public CellType getCellType(Position position) throws InvalidPositionException {
        if (position == null) {
            throw new InvalidPositionException("La posición no puede ser nula.");
        }
        return getCellType(position.getX(), position.getY());
    }
    /**
     * A cell is walkable if it is inside the map and is not an obstacle (N5).
     * It never throws: a coordinate outside the map simply is not walkable.
     * <p>Time: O(1). Space: O(1).</p>
     */
    public boolean isWalkable(int x, int y) {
        return isInside(x, y) && cells[y][x] != CellType.OBSTACLE;
    }

    public boolean isWalkable(Position position) {
        return position != null && isWalkable(position.getX(), position.getY());
    }

    /** Multiplies the weight of the road a-b by the given factor (RF-12 tests). Not implemented yet. */
    public void applyCongestion(Position a, Position b, double factor) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Congestion factor stored for the road a-b (1 if none). Not implemented yet. */
    public double getCongestionFactor(Position a, Position b) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}