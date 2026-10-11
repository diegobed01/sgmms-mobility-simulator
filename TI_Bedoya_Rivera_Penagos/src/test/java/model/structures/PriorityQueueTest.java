package model.structures;

import exceptions.EmptyStructureException;
import model.Incident;
import model.IncidentPriorityOrder;
import model.IncidentType;
import model.Position;
import model.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PriorityQueueTest {

    private PriorityQueue<Incident> queue;

    @BeforeEach
    void setUp() {
        queue = new PriorityQueue<>(new IncidentPriorityOrder());
    }

    private Incident incident(String id, Severity s, int generationTime) {
        return new Incident(id, IncidentType.FIRE, new Position(0, 0), s, "test", generationTime, LocalDateTime.now());
    }

    @Test
    void peekReturnsHighestSeverityWithoutRemoving() {
        queue.insert(incident("INC-1", Severity.LOW, 0));
        queue.insert(incident("INC-2", Severity.HIGH, 5));
        queue.insert(incident("INC-3", Severity.MEDIUM, 1));
        assertEquals("INC-2", queue.peekMax().getId());
        assertEquals("INC-2", queue.peekMax().getId());
        assertEquals(3, queue.size());
    }

    @Test
    void extractReturnsInPriorityOrder() {
        queue.insert(incident("INC-1", Severity.LOW, 0));
        queue.insert(incident("INC-2", Severity.HIGH, 0));
        queue.insert(incident("INC-3", Severity.MEDIUM, 0));
        assertEquals(Severity.HIGH, queue.extractMax().getSeverity());
        assertEquals(Severity.MEDIUM, queue.extractMax().getSeverity());
        assertEquals(Severity.LOW, queue.extractMax().getSeverity());
        assertTrue(queue.isEmpty());
    }

    /** Severity tie: the oldest one (smallest generationTime) must leave first. */
    @Test
    void severityTieIsBrokenByAge() {
        queue.insert(incident("INC-1", Severity.HIGH, 30));
        queue.insert(incident("INC-2", Severity.HIGH, 0));
        queue.insert(incident("INC-3", Severity.HIGH, 10));
        assertEquals(0, queue.extractMax().getGenerationTime());
        assertEquals(10, queue.extractMax().getGenerationTime());
        assertEquals(30, queue.extractMax().getGenerationTime());
    }

    /** Same severity and same generationTime: the smaller ID (registered first) wins. */
    @Test
    void fullTieIsBrokenById() {
        queue.insert(incident("INC-10", Severity.MEDIUM, 40));
        queue.insert(incident("INC-9", Severity.MEDIUM, 40));
        assertEquals("INC-9", queue.extractMax().getId());
    }

    @Test
    void extractAndPeekOnEmptyThrow() {
        assertThrows(EmptyStructureException.class, () -> queue.extractMax());
        assertThrows(EmptyStructureException.class, () -> queue.peekMax());
    }

    @Test
    void removeArbitraryElementKeepsHeapProperty() {
        Incident target = null;
        for (int i = 0; i < 20; i++) {
            Incident inc = incident("INC-" + i, Severity.values()[i % 3], i);
            if (i == 4) {
                target = inc;
            }
            queue.insert(inc);
        }
        assertTrue(queue.remove(target));
        assertFalse(queue.contains(target));
        assertEquals(19, queue.size());
        IncidentPriorityOrder order = new IncidentPriorityOrder();
        Incident previous = queue.extractMax();
        while (!queue.isEmpty()) {
            Incident current = queue.extractMax();
            assertTrue(order.compare(previous, current) > 0);
            previous = current;
        }
    }

    @Test
    void growsBeyondInitialCapacity() {
        PriorityQueue<Integer> ints = new PriorityQueue<>(Integer::compare);
        for (int i = 0; i < 100; i++) {
            ints.insert(i);
        }
        assertEquals(99, ints.peekMax());
        assertEquals(100, ints.size());
    }
}
