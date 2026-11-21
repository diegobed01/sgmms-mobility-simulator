package view;

import javafx.scene.paint.Color;
import model.CellType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-2 - MapRenderer.colorOf: each kind of cell has its own colour on the map.
 * The drawing itself needs a JavaFX window and is checked by running the application.
 */
class MapRendererTest {

    @Test
    void colorOf_everyCellType_hasADifferentColour() {
        CellType[] types = CellType.values();

        for (int i = 0; i < types.length; i++) {
            assertNotNull(MapRenderer.colorOf(types[i]));
            for (int j = i + 1; j < types.length; j++) {
                assertNotEquals(MapRenderer.colorOf(types[i]), MapRenderer.colorOf(types[j]),
                        types[i] + " y " + types[j] + " deben distinguirse en el mapa");
            }
        }
    }

    @Test
    void colorOf_obstacle_isTheDarkestCell() {
        Color obstacle = MapRenderer.colorOf(CellType.OBSTACLE);

        for (CellType type : CellType.values()) {
            if (type != CellType.OBSTACLE) {
                assertTrue(obstacle.getBrightness() < MapRenderer.colorOf(type).getBrightness());
            }
        }
    }

    @Test
    void colorOf_nullType_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> MapRenderer.colorOf(null));
    }
}
