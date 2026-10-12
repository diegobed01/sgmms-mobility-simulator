package model.structures;

import exceptions.EmptyStructureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LinkedListTest {

    private LinkedList<String> list;

    @BeforeEach
    void setUp() {
        list = new LinkedList<>();
    }

    @Test
    void newListIsEmpty() {
        assertTrue(list.isEmpty());
        assertEquals(0, list.size());
    }

    @Test
    void addFirstAndAddLastKeepOrder() {
        list.addLast("B");
        list.addFirst("A");
        list.addLast("C");
        assertEquals("A", list.getFirst());
        assertEquals("C", list.getLast());
        assertEquals("B", list.get(1));
        assertEquals(3, list.size());
    }

    @Test
    void removeLastElementUpdatesTail() {
        list.addLast("A");
        list.addLast("B");
        assertTrue(list.remove("B"));
        assertEquals("A", list.getLast());
        list.addLast("C");
        assertEquals("C", list.getLast());
        assertEquals(2, list.size());
    }

    @Test
    void removeMissingReturnsFalse() {
        list.addLast("A");
        assertFalse(list.remove("Z"));
        assertEquals(1, list.size());
    }

    @Test
    void removeFirstOnEmptyThrows() {
        assertThrows(EmptyStructureException.class, () -> list.removeFirst());
    }

    @Test
    void removeUntilEmptyResetsHeadAndTail() {
        list.addLast("A");
        list.removeFirst();
        assertTrue(list.isEmpty());
        list.addLast("B");
        assertEquals("B", list.getFirst());
        assertEquals("B", list.getLast());
    }

    @Test
    void getOutOfRangeThrows() {
        list.addLast("A");
        assertThrows(IndexOutOfBoundsException.class, () -> list.get(1));
        assertThrows(IndexOutOfBoundsException.class, () -> list.get(-1));
    }

    @Test
    void iteratorTraversesInOrder() {
        list.addLast("A");
        list.addLast("B");
        list.addLast("C");
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            sb.append(s);
        }
        assertEquals("ABC", sb.toString());
    }
}
