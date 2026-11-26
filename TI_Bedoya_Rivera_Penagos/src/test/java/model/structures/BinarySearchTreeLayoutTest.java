package model.structures;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - BinarySearchTree.height() y layout(): datos que usa la pantalla "Árbol binario"
 * para dibujar el BST sin acceder a sus nodos.
 */
class BinarySearchTreeLayoutTest {

    private static BinarySearchTree<Integer> treeOf(int... values) {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>(Integer::compare);
        for (int v : values) {
            tree.insert(v);
        }
        return tree;
    }

    private static TreeNodeInfo<Integer> find(LinkedList<TreeNodeInfo<Integer>> layout, int value) {
        for (TreeNodeInfo<Integer> node : layout) {
            if (node.getValue() == value) {
                return node;
            }
        }
        fail("El valor " + value + " no está en el layout");
        return null;
    }

    @Test
    void height_emptyTree_isZero() {
        // Arrange
        BinarySearchTree<Integer> tree = treeOf();

        // Act
        int height = tree.height();

        // Assert
        assertEquals(0, height);
    }

    @Test
    void height_balancedTreeOfSeven_isThree() {
        // Arrange
        BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);

        // Act
        int height = tree.height();

        // Assert
        assertEquals(3, height);
    }

    @Test
    void height_degenerateTree_equalsSize() {
        // Arrange: inserting in order makes a "list" to the right
        BinarySearchTree<Integer> tree = treeOf(1, 2, 3, 4, 5);

        // Act
        int height = tree.height();

        // Assert
        assertEquals(5, height);
    }

    @Test
    void layout_emptyTree_returnsEmptyList() {
        // Arrange
        BinarySearchTree<Integer> tree = treeOf();

        // Act
        LinkedList<TreeNodeInfo<Integer>> layout = tree.layout();

        // Assert
        assertTrue(layout.isEmpty());
    }

    @Test
    void layout_balancedTree_rootIsFirstWithNoParent() {
        // Arrange
        BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);

        // Act
        TreeNodeInfo<Integer> root = tree.layout().getFirst();

        // Assert
        assertEquals(50, root.getValue());
        assertTrue(root.isRoot());
        assertEquals(0, root.getDepth());
        assertEquals(3, root.getColumn()); // three smaller values to its left
    }

    @Test
    void layout_everyNode_columnIsItsInOrderIndex() {
        // Arrange
        BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);
        int[] sorted = {20, 30, 40, 50, 60, 70, 80};

        // Act
        LinkedList<TreeNodeInfo<Integer>> layout = tree.layout();

        // Assert
        assertEquals(7, layout.size());
        for (int i = 0; i < sorted.length; i++) {
            assertEquals(i, find(layout, sorted[i]).getColumn(), "columna de " + sorted[i]);
        }
    }

    @Test
    void layout_children_pointToTheirParentOneLevelUp() {
        // Arrange
        BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);

        // Act
        LinkedList<TreeNodeInfo<Integer>> layout = tree.layout();

        // Assert: 20 is the left child of 30, and 30 the left child of 50
        TreeNodeInfo<Integer> twenty = find(layout, 20);
        TreeNodeInfo<Integer> thirty = find(layout, 30);
        assertEquals(2, twenty.getDepth());
        assertEquals(thirty.getColumn(), twenty.getParentColumn());
        assertEquals(thirty.getDepth(), twenty.getParentDepth());
        assertEquals(1, thirty.getDepth());
        assertEquals(find(layout, 50).getColumn(), thirty.getParentColumn());
    }

    @Test
    void layout_afterRemovingRoot_successorBecomesRoot() {
        // Arrange
        BinarySearchTree<Integer> tree = treeOf(50, 30, 70, 20, 40, 60, 80);

        // Act
        tree.remove(50);
        LinkedList<TreeNodeInfo<Integer>> layout = tree.layout();

        // Assert
        assertEquals(6, layout.size());
        assertEquals(60, layout.getFirst().getValue());
        assertTrue(layout.getFirst().isRoot());
    }
}
