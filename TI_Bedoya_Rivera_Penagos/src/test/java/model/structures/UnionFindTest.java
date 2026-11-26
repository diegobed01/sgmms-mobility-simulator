package model.structures;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UnionFindTest {

    private UnionFind sets;

    @BeforeEach
    void setUp() {
        sets = new UnionFind(6);
    }

    @Test
    void everyElementStartsInItsOwnSet() {
        assertEquals(6, sets.count());
        assertEquals(6, sets.size());
        for (int i = 0; i < 6; i++) {
            assertEquals(i, sets.find(i));
        }
        assertFalse(sets.connected(0, 1));
    }

    @Test
    void unionJoinsTwoSetsAndIsTransitive() {
        assertTrue(sets.union(0, 1));
        assertTrue(sets.union(1, 2));
        assertTrue(sets.connected(0, 2));
        assertFalse(sets.connected(0, 3));
        assertEquals(4, sets.count());
    }

    @Test
    void unionOfElementsAlreadyTogetherReturnsFalse() {
        sets.union(0, 1);
        sets.union(1, 2);
        assertFalse(sets.union(2, 0), "0 and 2 are already in the same set: Kruskal would close a cycle");
        assertEquals(4, sets.count());
    }

    @Test
    void longChainEndsInASingleSet() {
        UnionFind big = new UnionFind(1000);
        for (int i = 1; i < 1000; i++) {
            big.union(i - 1, i);
        }
        assertEquals(1, big.count());
        int root = big.find(999);
        assertEquals(root, big.find(0));
        assertTrue(big.connected(0, 999));
    }

    @Test
    void indexOutOfRangeThrows() {
        assertThrows(IndexOutOfBoundsException.class, () -> sets.find(6));
        assertThrows(IndexOutOfBoundsException.class, () -> sets.union(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new UnionFind(-1));
    }
}
