package model.structures;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BinarySearchTreeTest {

    private BinarySearchTree<Integer> tree;

    @BeforeEach
    void setUp() {
        tree = new BinarySearchTree<>(Integer::compare);
        for (int v : new int[]{50, 30, 70, 20, 40, 60, 80}) {
            tree.insert(v);
        }
    }

    @Test
    void maxIsRightmost() {
        assertEquals(80, tree.max());
    }

    @Test
    void duplicatesAreRejected() {
        assertFalse(tree.insert(50));
        assertEquals(7, tree.size());
    }

    @Test
    void removeNodeWithTwoChildren() {
        assertTrue(tree.remove(50));
        assertFalse(tree.contains(50));
        assertEquals(6, tree.size());
        assertEquals("[80, 70, 60, 40, 30, 20]", tree.toListDescending().toString());
    }

    @Test
    void removeLeafAndMissing() {
        assertTrue(tree.remove(20));
        assertFalse(tree.remove(999));
        assertEquals(6, tree.size());
    }
}
