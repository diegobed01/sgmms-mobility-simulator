package controller;

import exceptions.InvalidMapException;
import model.Incident;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CyED RF31 from the Traffic Map: the operator blocks and unblocks roads; DFS reports the connected
 * components and the incidents left without an available vehicle in their component.
 * <p>Stage "walled city" (JSON in a temporary folder), Monitoring Center (0,0):</p>
 * <pre>
 *        x=0 1 2 3 4
 *   y=0    C 0 0 0 0
 *   y=1    0 1 1 1 0
 *   y=2    0 1 Z 1 0      Z = (2,2): only reachable through (2,3)-(2,4)
 *   y=3    0 1 0 1 0
 *   y=4    A 0 0 0 0      A = AMB-1 (0,4)
 * </pre>
 */
class RoadBlockActionsTest {

    private static final Position GATE_A = new Position(2, 3);
    private static final Position GATE_B = new Position(2, 4);

    @TempDir
    Path dir;

    private SimulationSystem system;

    private String write(String name, String json) throws IOException {
        Path file = dir.resolve(name);
        Files.writeString(file, json, StandardCharsets.UTF_8);
        return file.toString();
    }

    @BeforeEach
    void setUp() throws IOException {
        system = SimulationSystem.fromFiles(
                write("map.json", "{\"center\": {\"x\":0,\"y\":0}, \"grid\": ["
                        + "[0,0,0,0,0],[0,1,1,1,0],[0,1,0,1,0],[0,1,0,1,0],[0,0,0,0,0]]}"),
                write("routes.json", "{\"routes\": []}"),
                write("vehicles.json", "{\"vehicles\": [{\"id\":\"AMB-1\",\"type\":\"AMBULANCE\",\"x\":0,\"y\":4}]}"));
    }

    @Test
    void block_gateRoad_reportsTwoComponentsAndTheIsolatedIncident() {
        Incident accident = system.reportIncident(IncidentType.ACCIDENT, new Position(2, 2), Severity.HIGH, "choque");

        String message = RoadBlockActions.block(system, GATE_A, GATE_B);

        assertTrue(system.getNetwork().isBlocked(GATE_A, GATE_B));
        assertTrue(message.contains("bloqueada"), message);
        assertTrue(message.contains("2 componentes"), message);
        assertTrue(message.contains(accident.getId()), message);
    }

    @Test
    void unblock_afterBlocking_joinsTheCityAgain() {
        system.reportIncident(IncidentType.ACCIDENT, new Position(2, 2), Severity.HIGH, "choque");
        RoadBlockActions.block(system, GATE_A, GATE_B);

        String message = RoadBlockActions.unblock(system, GATE_B, GATE_A); // order does not matter

        assertFalse(system.getNetwork().isBlocked(GATE_A, GATE_B));
        assertTrue(message.contains("desbloqueada"), message);
        assertTrue(message.contains("1 componente"), message);
        assertTrue(message.contains("Todos los incidentes activos"), message);
    }

    @Test
    void block_roadOfACycle_keepsTheCityConnected() {
        // interesting: the outer ring has a cycle, so closing one of its roads does not split the city
        String message = RoadBlockActions.block(system, new Position(0, 1), new Position(0, 2));

        assertTrue(message.contains("1 componente"), message);
    }

    @Test
    void block_twice_saysItWasAlreadyBlocked() {
        RoadBlockActions.block(system, GATE_A, GATE_B);

        String message = RoadBlockActions.block(system, GATE_A, GATE_B);

        assertTrue(message.contains("ya estaba bloqueada"), message);
    }

    @Test
    void unblock_roadThatIsOpen_saysItWasNotBlocked() {
        String message = RoadBlockActions.unblock(system, GATE_A, GATE_B);

        assertTrue(message.contains("no estaba bloqueada"), message);
    }

    @Test
    void block_cellsThatAreNotARoad_isRejected() {
        // limit: (0,0) and (2,2) are not adjacent and no route joins them
        assertThrows(InvalidMapException.class,
                () -> RoadBlockActions.block(system, new Position(0, 0), new Position(2, 2)));
    }

    @Test
    void block_withoutSimulation_asksToLoadIt() {
        assertThrows(InvalidMapException.class, () -> RoadBlockActions.block(null, GATE_A, GATE_B));
        assertThrows(InvalidMapException.class, () -> RoadBlockActions.unblock(null, GATE_A, GATE_B));
    }
}
