package view.sprites;

import model.Position;
import model.Vehicle;
import model.VehicleType;
import org.junit.jupiter.api.Test;
import view.MapGeometry;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vehicles on the same cell (a collision and the ambulance attending it) are drawn side by side.
 * Method under test: Sprite.bounds(MapGeometry, int, int)
 */
class SharedCellSpriteTest {

    private static final double DELTA = 1e-9;
    private final MapGeometry geometry = new MapGeometry(10, 8, 800, 640);

    private static Sprite vehicleAt(Position position) {
        return new VehicleSprite(new Vehicle("AMB-01", VehicleType.AMBULANCE, position));
    }

    @Test
    void oneVehicle_inTheCell_isDrawnAsAlways() {
        // Arrange
        Sprite sprite = vehicleAt(new Position(2, 3));

        // Act
        double[] shared = sprite.bounds(geometry, 0, 1);

        // Assert
        assertArrayEquals(sprite.bounds(geometry), shared, DELTA);
    }

    @Test
    void threeVehicles_inTheCell_doNotCoverEachOther_andStayInsideIt() {
        // Arrange
        Sprite sprite = vehicleAt(new Position(2, 3));
        double cellX = geometry.cellX(2);
        double cellY = geometry.cellY(3);
        double cell = geometry.getCellSize();

        // Act
        double[][] boxes = {sprite.bounds(geometry, 0, 3), sprite.bounds(geometry, 1, 3), sprite.bounds(geometry, 2, 3)};

        // Assert
        for (int i = 0; i < boxes.length; i++) {
            assertTrue(boxes[i][0] >= cellX && boxes[i][0] + boxes[i][2] <= cellX + cell + DELTA);
            assertTrue(boxes[i][1] >= cellY && boxes[i][1] + boxes[i][2] <= cellY + cell + DELTA);
            for (int j = i + 1; j < boxes.length; j++) {
                boolean apart = boxes[i][0] + boxes[i][2] <= boxes[j][0] + DELTA
                        || boxes[j][0] + boxes[j][2] <= boxes[i][0] + DELTA
                        || boxes[i][1] + boxes[i][2] <= boxes[j][1] + DELTA
                        || boxes[j][1] + boxes[j][2] <= boxes[i][1] + DELTA;
                assertTrue(apart, "Los vehículos " + i + " y " + j + " se tapan");
            }
        }
    }
}
