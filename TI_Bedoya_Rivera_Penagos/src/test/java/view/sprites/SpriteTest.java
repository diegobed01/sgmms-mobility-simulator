package view.sprites;

import javafx.scene.paint.Color;
import model.CellType;
import model.Direction;
import model.Position;
import model.Vehicle;
import model.VehicleStatus;
import model.VehicleType;
import model.structures.LinkedList;
import org.junit.jupiter.api.Test;
import view.MapGeometry;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprites of the map: hierarchy Sprite -> TileSprite / OperatorSprite / VehicleSprite.
 * Methods under test: getImageName(), getScale(), bounds(MapGeometry), VehicleSprite.statusColor(VehicleStatus)
 * The drawing itself needs a JavaFX window and is checked by running the application.
 */
class SpriteTest {

    private static final double DELTA = 1e-9;

    @Test
    void tileSprite_everyCellType_hasItsImageInResources() {
        // Arrange
        Position origin = new Position(0, 0);

        for (CellType type : CellType.values()) {
            // Act
            Sprite sprite = new TileSprite(origin, type);

            // Assert
            assertTrue(SpriteSheet.exists(sprite.getImageName()), "Falta la imagen de " + type);
            assertEquals(1.0, sprite.getScale(), DELTA);
        }
    }

    @Test
    void operatorSprite_eachDirection_usesItsOwnImage() {
        // Arrange
        LinkedList<String> names = new LinkedList<>();

        for (Direction direction : Direction.values()) {
            // Act
            String name = new OperatorSprite(new Position(1, 1), direction).getImageName();

            // Assert
            assertTrue(SpriteSheet.exists(name), "Falta la imagen " + name);
            assertFalse(names.contains(name), "Dos direcciones usan la misma imagen");
            names.addLast(name);
        }
    }

    @Test
    void operatorSprite_withoutDirection_looksDown() {
        // Act
        OperatorSprite sprite = new OperatorSprite(new Position(0, 0), null);

        // Assert
        assertEquals(Direction.DOWN, sprite.getFacing());
        assertEquals("operator_down", sprite.getImageName());
    }

    @Test
    void vehicleSprite_eachType_hasItsImageAndIsSmallerThanTheCell() {
        for (VehicleType type : VehicleType.values()) {
            // Arrange
            Vehicle vehicle = new Vehicle("V-" + type, type, new Position(2, 3));

            // Act
            Sprite sprite = new VehicleSprite(vehicle);

            // Assert
            assertTrue(SpriteSheet.exists(sprite.getImageName()), "Falta la imagen de " + type);
            assertTrue(sprite.getScale() < 1.0);
            assertEquals(new Position(2, 3), sprite.getPosition());
        }
    }

    @Test
    void bounds_vehicleSprite_isCentredInsideItsCell() {
        // Arrange: 10 x 8 map on 800 x 640 px -> cells of 80 px
        MapGeometry geometry = new MapGeometry(10, 8, 800, 640);
        Sprite sprite = new VehicleSprite(new Vehicle("AMB-01", VehicleType.AMBULANCE, new Position(2, 1)));

        // Act
        double[] box = sprite.bounds(geometry);

        // Assert: side 80 * 0.85 = 68, margin (80 - 68) / 2 = 6
        assertEquals(2 * 80 + 6, box[0], DELTA);
        assertEquals(80 + 6, box[1], DELTA);
        assertEquals(68, box[2], DELTA);
    }

    @Test
    void sprites_inOneList_eachAnswersWithItsOwnImage() {
        // Arrange: polymorphism, the list only knows they are Sprites
        LinkedList<Sprite> sprites = new LinkedList<>();
        sprites.addLast(new TileSprite(new Position(0, 0), CellType.RESIDENTIAL));
        sprites.addLast(new OperatorSprite(new Position(0, 0), Direction.LEFT));
        sprites.addLast(new VehicleSprite(new Vehicle("BOM-01", VehicleType.FIRE_TRUCK, new Position(0, 0))));

        // Act
        StringBuilder names = new StringBuilder();
        for (Sprite sprite : sprites) {
            names.append(sprite.getImageName()).append(' ');
        }

        // Assert
        assertEquals("residential operator_left fire_truck ", names.toString());
    }

    @Test
    void constructors_missingData_areRejected() {
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> new TileSprite(null, CellType.ROAD));
        assertThrows(IllegalArgumentException.class, () -> new TileSprite(new Position(0, 0), null));
        assertThrows(IllegalArgumentException.class, () -> new VehicleSprite(null));
    }

    @Test
    void statusColor_everyStatus_hasADifferentColour() {
        VehicleStatus[] statuses = VehicleStatus.values();

        for (int i = 0; i < statuses.length; i++) {
            Color color = VehicleSprite.statusColor(statuses[i]);
            for (int j = i + 1; j < statuses.length; j++) {
                assertNotEquals(color, VehicleSprite.statusColor(statuses[j]));
            }
        }
        assertThrows(IllegalArgumentException.class, () -> VehicleSprite.statusColor(null));
    }
}
