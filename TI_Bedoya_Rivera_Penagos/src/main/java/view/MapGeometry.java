package view;

/**
 * Geometry of the map drawn on a canvas: size of a square cell and the margins that center the map.
 * It does not use JavaFX, so it is tested with plain JUnit. Immutable.
 */
public final class MapGeometry {

    private final int columns;
    private final int rows;
    private final double cellSize;
    private final double offsetX;
    private final double offsetY;

    /**
     * Computes the cell size and offsets that fit the map in the canvas.
     * <p>Time: O(1). Space: O(1).</p>
     *
     * @param columns number of columns of the map (its width in cells)
     * @param rows    number of rows of the map (its height in cells)
     * @param width   width of the canvas in pixels
     * @param height  height of the canvas in pixels
     * @throws IllegalArgumentException if the map has no cells or the canvas has a negative size
     */
    public MapGeometry(int columns, int rows, double width, double height) {
        if (columns <= 0 || rows <= 0) {
            throw new IllegalArgumentException("El mapa debe tener al menos una fila y una columna, pero tiene "
                    + rows + " filas y " + columns + " columnas.");
        }
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("El tamaño del lienzo no puede ser negativo: " + width + " x " + height + ".");
        }
        this.columns = columns;
        this.rows = rows;
        this.cellSize = Math.min(width / columns, height / rows);
        this.offsetX = (width - cellSize * columns) / 2;
        this.offsetY = (height - cellSize * rows) / 2;
    }

    /** @return the side of a cell in pixels (cells are square, so the map keeps its proportions). Time O(1). */
    public double getCellSize() {
        return cellSize;
    }

    /** @return the x pixel where the column starts. Time O(1). */
    public double cellX(int column) {
        return offsetX + column * cellSize;
    }

    /** @return the y pixel where the row starts. Time O(1). */
    public double cellY(int row) {
        return offsetY + row * cellSize;
    }

    /** @return the column under the x pixel, or -1 if it is outside the map. Time O(1). */
    public int columnAt(double pixelX) {
        if (cellSize <= 0) {
            return -1;
        }
        double relative = pixelX - offsetX;
        if (relative < 0) {
            return -1;
        }
        int column = (int) (relative / cellSize);
        return column < columns ? column : -1;
    }

    /** @return the row under the y pixel, or -1 if it is outside the map. Time O(1). */
    public int rowAt(double pixelY) {
        if (cellSize <= 0) {
            return -1;
        }
        double relative = pixelY - offsetY;
        if (relative < 0) {
            return -1;
        }
        int row = (int) (relative / cellSize);
        return row < rows ? row : -1;
    }
}
