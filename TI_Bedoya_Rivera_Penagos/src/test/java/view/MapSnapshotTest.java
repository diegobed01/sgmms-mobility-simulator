package view;

import exceptions.InvalidIncidentException;
import exceptions.InvalidVehicleException;
import model.CityMap;
import model.Incident;
import model.IncidentManager;
import model.IncidentType;
import model.Position;
import model.Road;
import model.Severity;
import model.Vehicle;
import model.VehicleManager;
import model.VehicleType;
import model.structures.LinkedList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RF-2 / RF-12 - MapSnapshot: the data the view draws and the description of a cell.
 * Convention: Position(x, y) where x = column and y = row.
 */
class MapSnapshotTest {

    private CityMap map;
    private IncidentManager incidents;
    private VehicleManager vehicles;

    /** 3 rows x 3 columns: road everywhere except an obstacle at (1, 1) and a commercial cell at (2, 2). */
    @BeforeEach
    void setup() {
        map = new CityMap(new int[][]{
                {0, 0, 0},
                {0, 1, 0},
                {0, 0, 3}
        });
        incidents = new IncidentManager(map);
        vehicles = new VehicleManager(map, incidents);
    }

    @Test
    void of_onlyMapAndOperator_hasEmptyLayers() {
        MapSnapshot snapshot = MapSnapshot.of(map, new Position(0, 0));

        assertSame(map, snapshot.getMap());
        assertEquals(new Position(0, 0), snapshot.getOperator());
        assertTrue(snapshot.getVehicles().isEmpty());
        assertTrue(snapshot.getIncidents().isEmpty());
        assertTrue(snapshot.getCorridors().isEmpty());
    }

    @Test
    void constructor_nullLists_areReadAsEmpty() {
        MapSnapshot snapshot = new MapSnapshot(map, null, null, null, null);

        assertNull(snapshot.getOperator());
        assertNotNull(snapshot.getVehicles());
        assertNotNull(snapshot.getIncidents());
        assertNotNull(snapshot.getCorridors());
    }

    @Test
    void constructor_keepsTheListsItIsGiven() {
        LinkedList<Road> corridors = new LinkedList<>();
        corridors.addLast(new Road(new Position(0, 0), new Position(1, 0)));

        MapSnapshot snapshot = new MapSnapshot(map, null, null, null, corridors);

        assertSame(corridors, snapshot.getCorridors());
        assertEquals(1, snapshot.getCorridors().size());
    }

    @Test
    void describeCell_emptyCell_namesTheKindOfCell() {
        MapSnapshot snapshot = MapSnapshot.of(map, null);

        assertEquals("Celda (2,2): zona comercial.", snapshot.describeCell(new Position(2, 2)));
        assertEquals("Celda (1,1): obstáculo.", snapshot.describeCell(new Position(1, 1)));
        assertEquals("Celda (0,0): vía.", snapshot.describeCell(new Position(0, 0)));
    }

    @Test
    void describeCell_cellWithVehicleIncidentAndOperator_listsThemAll() throws InvalidVehicleException, InvalidIncidentException {
        Vehicle ambulance = vehicles.registerVehicle("AMB-1", VehicleType.AMBULANCE, new Position(2, 0));
        Incident fire = incidents.registerIncident(IncidentType.FIRE, new Position(2, 0), Severity.HIGH, "Incendio");
        MapSnapshot snapshot = new MapSnapshot(map, new Position(2, 0), vehicles.getAllVehicles(),
                incidents.getActiveIncidents(), null);

        String text = snapshot.describeCell(new Position(2, 0));

        assertTrue(text.contains("Vehículos: " + ambulance), text);
        assertTrue(text.contains("Incidentes: " + fire), text);
        assertTrue(text.contains("Operador aquí."), text);
    }

    @Test
    void describeCell_otherCell_doesNotListTheVehicle() throws InvalidVehicleException {
        vehicles.registerVehicle("PAT-1", VehicleType.PATROL, new Position(0, 2));
        MapSnapshot snapshot = new MapSnapshot(map, null, vehicles.getAllVehicles(), null, null);

        assertFalse(snapshot.describeCell(new Position(0, 0)).contains("Vehículos"));
        assertTrue(snapshot.describeCell(new Position(0, 2)).contains("PAT-1"));
    }

    @Test
    void describeCell_outsideTheMapOrNull_saysSo() {
        MapSnapshot snapshot = MapSnapshot.of(map, null);

        assertEquals("Posición fuera del mapa.", snapshot.describeCell(new Position(3, 0)));
        assertEquals("Posición fuera del mapa.", snapshot.describeCell(null));
        assertEquals("Posición fuera del mapa.", MapSnapshot.of(null, null).describeCell(new Position(0, 0)));
    }

    @Test
    void describeCell_twoVehiclesOnTheSameCell_listsBoth() throws InvalidVehicleException {
        vehicles.registerVehicle("AMB-1", VehicleType.AMBULANCE, new Position(0, 0));
        vehicles.registerVehicle("PAT-1", VehicleType.PATROL, new Position(0, 0));
        MapSnapshot snapshot = new MapSnapshot(map, null, vehicles.getAllVehicles(), null, null);

        String text = snapshot.describeCell(new Position(0, 0));

        assertTrue(text.contains("AMB-1") && text.contains("PAT-1"), text);
    }
}
