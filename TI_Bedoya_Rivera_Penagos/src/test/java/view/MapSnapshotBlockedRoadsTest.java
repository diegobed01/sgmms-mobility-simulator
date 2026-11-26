package view;

import model.CityMap;
import model.Position;
import model.Road;
import model.structures.LinkedList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The snapshot carries the blocked roads (CyED RF31) so the renderer draws them in red. */
class MapSnapshotBlockedRoadsTest {

    private final CityMap map = new CityMap(new int[][]{{0, 0}, {0, 0}});

    @Test
    void snapshot_withBlockedRoads_returnsThem() {
        LinkedList<Road> blocked = new LinkedList<>();
        blocked.addLast(new Road(new Position(0, 0), new Position(1, 0)));

        MapSnapshot snapshot = new MapSnapshot(map, null, null, null, null, blocked);

        assertEquals(1, snapshot.getBlockedRoads().size());
    }

    @Test
    void snapshot_withoutBlockedRoads_hasAnEmptyList() {
        assertTrue(new MapSnapshot(map, null, null, null, null).getBlockedRoads().isEmpty());
        assertTrue(new MapSnapshot(map, null, null, null, null, null).getBlockedRoads().isEmpty());
    }

    @Test
    void describeCell_endOfABlockedRoad_saysItIsClosed() {
        LinkedList<Road> blocked = new LinkedList<>();
        blocked.addLast(new Road(new Position(0, 0), new Position(1, 0)));

        String text = new MapSnapshot(map, null, null, null, null, blocked).describeCell(new Position(1, 0));

        assertTrue(text.contains("Vía bloqueada"), text);
    }
}
