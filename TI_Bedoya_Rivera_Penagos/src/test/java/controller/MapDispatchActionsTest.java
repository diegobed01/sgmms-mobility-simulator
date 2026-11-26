package controller;

import exceptions.EmptyStructureException;
import exceptions.SGMMSException;
import model.Incident;
import model.IncidentStatus;
import model.IncidentType;
import model.Position;
import model.Severity;
import model.SimulationSystem;
import model.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dispatch panel next to the Traffic Map: the operator attends, assigns, starts and resolves incidents
 * without leaving the map (RF-6, RF-7, RF-8, RF-14).
 * <p>Stage: open 5x5 city, Monitoring Center (0,0), AMB-1 at (0,4) and PAT-1 at (4,0).</p>
 */
class MapDispatchActionsTest {

    private static final Position CRASH = new Position(2, 2);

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
                        + "[0,0,0,0,0],[0,0,0,0,0],[0,0,0,0,0],[0,0,0,0,0],[0,0,0,0,0]]}"),
                write("routes.json", "{\"routes\": []}"),
                write("vehicles.json", "{\"vehicles\": ["
                        + "{\"id\":\"AMB-1\",\"type\":\"AMBULANCE\",\"x\":0,\"y\":4},"
                        + "{\"id\":\"PAT-1\",\"type\":\"PATROL\",\"x\":4,\"y\":0}]}"));
    }

    private Incident crash() {
        return system.reportIncident(IncidentType.ACCIDENT, CRASH, Severity.HIGH, "choque");
    }

    @Test
    void attendNext_mostUrgentIncident_getsAVehicleAndTheMessageNamesBoth() {
        Incident accident = crash();

        String message = MapDispatchActions.attendNext(system);

        assertNotNull(system.getIncidentManager().findIncidentById(accident.getId()).getAssignedVehicleId());
        assertTrue(message.contains(accident.getId()), message);
    }

    @Test
    void attendNext_withoutActiveIncidents_throwsEmptyStructure() {
        assertThrows(EmptyStructureException.class, () -> MapDispatchActions.attendNext(system));
    }

    @Test
    void assignSuggested_selectedIncident_sendsTheSuggestedVehicleOnItsWay() {
        Incident accident = crash();

        String message = MapDispatchActions.assignSuggested(system, accident.getId());

        String vehicleId = system.getIncidentManager().findIncidentById(accident.getId()).getAssignedVehicleId();
        assertNotNull(vehicleId);
        assertEquals(VehicleStatus.EN_ROUTE, system.getVehicleManager().findVehicleById(vehicleId).getStatus());
        assertTrue(message.contains(vehicleId), message);
        assertTrue(message.contains("en camino"), message);
    }

    @Test
    void startAttentionThenResolve_addsThePointsAndFreesTheVehicle() {
        Incident accident = crash();
        MapDispatchActions.assignSuggested(system, accident.getId());
        String vehicleId = system.getIncidentManager().findIncidentById(accident.getId()).getAssignedVehicleId();

        String started = MapDispatchActions.startAttention(system, accident.getId());
        String resolved = MapDispatchActions.resolve(system, accident.getId());

        assertTrue(started.contains("en proceso"), started);
        assertEquals(IncidentStatus.RESOLVED,
                system.getIncidentManager().findIncidentById(accident.getId()).getStatus());
        assertEquals(VehicleStatus.AVAILABLE, system.getVehicleManager().findVehicleById(vehicleId).getStatus());
        assertTrue(resolved.contains("resuelto"), resolved);
        assertTrue(resolved.contains("puntos"), resolved);
    }

    @Test
    void resolve_pendingIncident_isRejectedWithTheReason() {
        Incident accident = crash();

        SGMMSException error = assertThrows(SGMMSException.class,
                () -> MapDispatchActions.resolve(system, accident.getId()));

        assertTrue(error.getMessage().contains(accident.getId()), error.getMessage());
    }

    @Test
    void actionsOnTheSelection_withoutSelection_askToSelectAnIncident() {
        SGMMSException error = assertThrows(SGMMSException.class,
                () -> MapDispatchActions.assignSuggested(system, null));

        assertTrue(error.getMessage().contains("Selecciona"), error.getMessage());
    }

    @Test
    void anyAction_withoutSharedSimulation_isRejected() {
        assertThrows(SGMMSException.class, () -> MapDispatchActions.attendNext(null));
        assertThrows(SGMMSException.class, () -> MapDispatchActions.resolve(null, "INC-1"));
    }

    @Test
    void incidentAt_cellOfAnActiveIncident_returnsItsId() {
        Incident accident = crash();

        assertEquals(accident.getId(), MapDispatchActions.incidentAt(system, CRASH));
        assertNull(MapDispatchActions.incidentAt(system, new Position(4, 4)));
        assertNull(MapDispatchActions.incidentAt(null, CRASH));
    }
}
