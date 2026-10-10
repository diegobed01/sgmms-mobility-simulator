package model;

import java.io.Serializable;

/**
 * City grid. For RF1 the only contract used is the map limits (100x100, x and y in 0..99).
 */
public class CityMap implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_SIZE = 100;

    private final int width;
    private final int height;
    private final CellType[][] cells;

    public CityMap() {
        this(DEFAULT_SIZE, DEFAULT_SIZE);
    }

    public CityMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.cells = new CellType[height][width];
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                cells[row][col] = CellType.ROAD;
            }
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isInside(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public CellType getCell(int x, int y) {
        return cells[y][x];
    }

    public void setCell(int x, int y, CellType type) {
        cells[y][x] = type;
    }
}
