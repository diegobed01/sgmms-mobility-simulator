package view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-2 - MapGeometry: size of the cells and position of the map inside the canvas.
 *
 * ASSUMPTIONS (adjust to the real implementation):
 *  - Cells are square and the map is centered in the canvas, so it keeps its proportions.
 *  - Rows and columns count from 0; columnAt/rowAt return -1 outside the map.
 */
class MapGeometryTest {

    private static final double DELTA = 0.0001;

    @Test
    void cellSize_wideCanvas_isLimitedByTheHeight() {
        // Arrange: 4 columns x 2 rows in a 400 x 100 canvas
        MapGeometry geometry = new MapGeometry(4, 2, 400, 100);

        // Act + Assert: 100 / 2 = 50 < 400 / 4 = 100
        assertEquals(50.0, geometry.getCellSize(), DELTA);
    }

    @Test
    void cellSize_tallCanvas_isLimitedByTheWidth() {
        MapGeometry geometry = new MapGeometry(4, 2, 100, 400);

        assertEquals(25.0, geometry.getCellSize(), DELTA);
    }

    @Test
    void map_isCenteredInTheCanvas() {
        // Arrange: cells of 50 px; the map is 200 x 100 inside a 400 x 100 canvas
        MapGeometry geometry = new MapGeometry(4, 2, 400, 100);

        // Act + Assert: 100 px of margin on each side horizontally, none vertically
        assertEquals(100.0, geometry.cellX(0), DELTA);
        assertEquals(150.0, geometry.cellX(1), DELTA);
        assertEquals(0.0, geometry.cellY(0), DELTA);
        assertEquals(50.0, geometry.cellY(1), DELTA);
    }

    @Test
    void columnAndRowAt_pixelsInsideTheMap_returnTheCell() {
        MapGeometry geometry = new MapGeometry(4, 2, 400, 100);

        assertEquals(0, geometry.columnAt(100));
        assertEquals(0, geometry.columnAt(149.9));
        assertEquals(1, geometry.columnAt(150));
        assertEquals(3, geometry.columnAt(299.9));
        assertEquals(0, geometry.rowAt(0));
        assertEquals(1, geometry.rowAt(99.9));
    }

    @Test
    void columnAndRowAt_pixelsOutsideTheMap_returnMinusOne() {
        MapGeometry geometry = new MapGeometry(4, 2, 400, 100);

        assertEquals(-1, geometry.columnAt(99.9));
        assertEquals(-1, geometry.columnAt(300));
        assertEquals(-1, geometry.columnAt(-5));
        assertEquals(-1, geometry.rowAt(-0.1));
        assertEquals(-1, geometry.rowAt(100));
    }

    @Test
    void emptyCanvas_hasNoCells() {
        MapGeometry geometry = new MapGeometry(4, 2, 0, 0);

        assertEquals(0.0, geometry.getCellSize(), DELTA);
        assertEquals(-1, geometry.columnAt(0));
        assertEquals(-1, geometry.rowAt(0));
    }

    @Test
    void constructor_invalidArguments_areRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MapGeometry(0, 2, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> new MapGeometry(2, 0, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> new MapGeometry(2, 2, -1, 100));
        assertThrows(IllegalArgumentException.class, () -> new MapGeometry(2, 2, 100, -1));
    }
}
