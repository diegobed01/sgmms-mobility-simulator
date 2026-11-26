package model;

import model.structures.LinkedList;
import model.structures.TreeNodeInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * APO II Entrega 3 - IncidentManager.getPriorityTreeLayout(): la copia del BST que dibuja la pantalla
 * "Árbol binario", y su lectura segura mientras otro hilo registra incidentes (concurrencia).
 */
class IncidentTreeLayoutTest {

    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager();
    }

    @Test
    void getPriorityTreeLayout_noIncidents_isEmptyAndHeightZero() {
        // Act
        LinkedList<TreeNodeInfo<Incident>> layout = manager.getPriorityTreeLayout();

        // Assert
        assertTrue(layout.isEmpty());
        assertEquals(0, manager.getPriorityTreeHeight());
    }

    @Test
    void getPriorityTreeLayout_threeIncidents_hasOneNodePerActiveIncident() {
        // Arrange
        manager.registerIncident(IncidentType.ROBBERY, new Position(1, 1), Severity.LOW, "Robo menor");
        manager.registerIncident(IncidentType.FIRE, new Position(2, 2), Severity.HIGH, "Incendio");
        manager.registerIncident(IncidentType.ACCIDENT, new Position(3, 3), Severity.MEDIUM, "Choque");

        // Act
        LinkedList<TreeNodeInfo<Incident>> layout = manager.getPriorityTreeLayout();

        // Assert
        assertEquals(manager.getActiveIncidentCount(), layout.size());
        assertTrue(manager.getPriorityTreeHeight() >= 2);
    }

    @Test
    void getPriorityTreeLayout_rightmostNode_isTheHighestPriorityIncident() throws Exception {
        // Arrange
        manager.registerIncident(IncidentType.ROBBERY, new Position(1, 1), Severity.LOW, "Robo menor");
        manager.registerIncident(IncidentType.FIRE, new Position(2, 2), Severity.HIGH, "Incendio");
        manager.registerIncident(IncidentType.ACCIDENT, new Position(3, 3), Severity.MEDIUM, "Choque");

        // Act
        TreeNodeInfo<Incident> rightmost = null;
        for (TreeNodeInfo<Incident> node : manager.getPriorityTreeLayout()) {
            if (rightmost == null || node.getColumn() > rightmost.getColumn()) {
                rightmost = node;
            }
        }

        // Assert: the screen highlights the same incident that the heap returns
        assertNotNull(rightmost);
        assertSame(manager.getHighestPriorityIncident(), rightmost.getValue());
        assertEquals(Severity.HIGH, rightmost.getValue().getSeverity());
    }

    @Test
    void getPriorityTreeLayout_whileAnotherThreadRegisters_neverFailsAndEndsComplete() throws Exception {
        // Arrange
        int total = 200;
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread generator = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < total; i++) {
                    Severity severity = Severity.values()[i % 3];
                    manager.registerIncident(IncidentType.ROBBERY, new Position(i % 5, i % 7), severity, "Robo " + i);
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });
        Thread screen = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < total; i++) {
                    LinkedList<TreeNodeInfo<Incident>> layout = manager.getPriorityTreeLayout();
                    for (TreeNodeInfo<Incident> node : layout) {
                        assertNotNull(node.getValue());
                    }
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        });

        // Act
        generator.start();
        screen.start();
        start.countDown();
        generator.join(10_000);
        screen.join(10_000);

        // Assert
        assertNull(error.get(), () -> "Falló un hilo: " + error.get());
        assertEquals(total, manager.getPriorityTreeLayout().size());
        assertTrue(manager.isConsistent());
    }
}
