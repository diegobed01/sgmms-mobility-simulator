package view;

import model.Indicators;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Monitoring Center - indicators computed on the city graph (CyED RF30 "coverage of the Monitoring Center"
 * and RF33a "estimated response time"), shown next to the indicators of RF-13.
 * Methods under test: MonitoringFormatter.graphValues / emptyGraphValues
 */
class MonitoringGraphIndicatorsTest {

    @Test
    void graphValues_connectedCity_coverageResponseTimeAndUnreachable() {
        Indicators indicators = new Indicators(2, 1, 1, 0, 3, 50, 100.0, 6.0, 0);

        String[] values = MonitoringFormatter.graphValues(indicators);

        assertEquals(MonitoringFormatter.GRAPH_NAMES.length, values.length);
        assertArrayEquals(new String[]{"100.0 %", "6.0 s", "0"}, values);
    }

    @Test
    void graphValues_decimalsAreRoundedToOnePlaceWithDot() {
        // 16 of 18 zones reachable = 88.888...%
        Indicators indicators = new Indicators(1, 1, 0, 0, 1, 0, 100.0 * 16 / 18, 12.25, 1);

        assertArrayEquals(new String[]{"88.9 %", "12.3 s", "1"}, MonitoringFormatter.graphValues(indicators));
    }

    @Test
    void graphValues_withoutGraphData_showsZeros() {
        // limit: indicators of RF-13 only (no city graph yet)
        Indicators basic = new Indicators(0, 0, 0, 0, 0, 0);

        assertArrayEquals(new String[]{"0.0 %", "0.0 s", "0"}, MonitoringFormatter.graphValues(basic));
    }

    @Test
    void emptyGraphValues_noSimulationLoaded_showsDashes() {
        String[] values = MonitoringFormatter.emptyGraphValues();

        assertEquals(MonitoringFormatter.GRAPH_NAMES.length, values.length);
        for (String value : values) {
            assertEquals("—", value);
        }
    }

    @Test
    void graphValues_nullIndicators_throws() {
        assertThrows(IllegalArgumentException.class, () -> MonitoringFormatter.graphValues(null));
    }
}
