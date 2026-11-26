package view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - TreeGeometry: dónde se dibuja cada nodo del árbol binario en el lienzo.
 * El dibujo en sí necesita una ventana JavaFX y se revisa ejecutando la aplicación.
 */
class TreeGeometryTest {

    @Test
    void centerX_consecutiveColumns_areSeparatedByTheSameWidth() {
        // Arrange: 4 nodes on a canvas 400 px wide -> 100 px per column
        TreeGeometry geometry = new TreeGeometry(4, 2, 400, 200);

        // Act
        double first = geometry.centerX(0);
        double second = geometry.centerX(1);

        // Assert
        assertEquals(50, first, 1e-9);
        assertEquals(100, second - first, 1e-9);
    }

    @Test
    void centerY_root_isInTheMiddleOfTheFirstLevel() {
        // Arrange: 2 levels on a canvas 200 px high -> 100 px per level
        TreeGeometry geometry = new TreeGeometry(4, 2, 400, 200);

        // Act
        double root = geometry.centerY(0);
        double child = geometry.centerY(1);

        // Assert
        assertEquals(50, root, 1e-9);
        assertEquals(150, child, 1e-9);
    }

    @Test
    void lastColumnAndLevel_stayInsideTheCanvas() {
        // Arrange
        int nodes = 15;
        int levels = 4;
        TreeGeometry geometry = new TreeGeometry(nodes, levels, 700, 480);

        // Act
        double right = geometry.centerX(nodes - 1) + geometry.getRadius();
        double bottom = geometry.centerY(levels - 1) + geometry.getRadius();

        // Assert
        assertTrue(right <= 700, "el último nodo se sale por la derecha");
        assertTrue(bottom <= 480, "el último nivel se sale por abajo");
    }

    @Test
    void getRadius_isAlwaysBetweenMinAndMax() {
        // Arrange
        TreeGeometry fewNodes = new TreeGeometry(1, 1, 2000, 2000);
        TreeGeometry manyNodes = new TreeGeometry(500, 30, 300, 200);

        // Act + Assert
        assertEquals(TreeGeometry.MAX_RADIUS, fewNodes.getRadius(), 1e-9);
        assertEquals(TreeGeometry.MIN_RADIUS, manyNodes.getRadius(), 1e-9);
    }

    @Test
    void constructor_negativeValues_areRejected() {
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> new TreeGeometry(-1, 1, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> new TreeGeometry(1, 1, -5, 100));
    }

    @Test
    void shortId_incidentId_keepsOnlyTheNumber() {
        // Act + Assert
        assertEquals("12", TreeRenderer.shortId("INC-12"));
        assertEquals("ABC", TreeRenderer.shortId("ABC"));
        assertEquals("?", TreeRenderer.shortId(null));
    }
}
