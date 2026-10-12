package model.structures;

import exceptions.EmptyStructureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QueueTest {

    private Queue<String> queue;

    @BeforeEach
    void setUp() {
        queue = new Queue<>();
    }

    @Test
    void dequeueFollowsFifoOrder() {
        queue.enqueue("A");
        queue.enqueue("B");
        queue.enqueue("C");
        assertEquals("A", queue.dequeue());
        assertEquals("B", queue.dequeue());
        assertEquals("C", queue.dequeue());
        assertTrue(queue.isEmpty());
    }

    @Test
    void frontDoesNotRemove() {
        queue.enqueue("A");
        queue.enqueue("B");
        assertEquals("A", queue.front());
        assertEquals(2, queue.size());
    }

    @Test
    void dequeueOnEmptyThrows() {
        assertThrows(EmptyStructureException.class, () -> queue.dequeue());
    }

    @Test
    void frontOnEmptyThrows() {
        assertThrows(EmptyStructureException.class, () -> queue.front());
    }

    @Test
    void enqueueAfterEmptyingWorks() {
        queue.enqueue("A");
        queue.dequeue();
        queue.enqueue("B");
        assertEquals("B", queue.front());
        assertEquals(1, queue.size());
    }

    @Test
    void removeFromMiddleKeepsOrder() {
        queue.enqueue("A");
        queue.enqueue("B");
        queue.enqueue("C");
        assertTrue(queue.remove("B"));
        assertEquals("A", queue.dequeue());
        assertEquals("C", queue.dequeue());
    }

    @Test
    void removeLastThenEnqueueKeepsTail() {
        queue.enqueue("A");
        queue.enqueue("B");
        queue.remove("B");
        queue.enqueue("C");
        queue.dequeue();
        assertEquals("C", queue.dequeue());
    }
}
