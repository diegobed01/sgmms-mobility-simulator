package model;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * "Escenarios" screen - concurrency: one thread generates incidents while another one refreshes the
 * indicators, as the generator thread and the Timeline of the screen do.
 */
class LiveIndicatorsConcurrencyTest {

    @Test
    void generatorAndIndicators_atTheSameTime_indicatorsMatchTheFinalIncidents() throws InterruptedException {
        // Arrange: every walkable residential or commercial cell generates a robbery in each cycle
        CityMap map = new CityMap(new int[][]{
                {0, 2, 3},
                {2, 1, 3}
        });
        IncidentManager incidents = new IncidentManager(map);
        VehicleManager vehicles = new VehicleManager(map);
        vehicles.registerVehicle("PAT-01", VehicleType.PATROL, new Position(0, 0));
        Map<CellType, Double> robberies = new EnumMap<>(CellType.class);
        robberies.put(CellType.RESIDENTIAL, 1.0);
        robberies.put(CellType.COMMERCIAL, 1.0);
        IncidentGenerator generator = new IncidentGenerator(map, robberies, new EnumMap<>(CellType.class), 3,
                new Random(7), incidents);
        IndicatorService indicators = new IndicatorService();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread generatorThread = new Thread(() -> {
            try {
                for (int cycle = 0; cycle < 50; cycle++) {
                    generator.generateRandomIncidents(cycle);
                }
            } catch (RuntimeException e) {
                failure.set(e);
            }
        });

        // Act
        generatorThread.start();
        while (generatorThread.isAlive()) {
            indicators.refresh(incidents.getActiveIncidents(), vehicles.getAllVehicles(), 0);
        }
        generatorThread.join();
        indicators.refresh(incidents.getActiveIncidents(), vehicles.getAllVehicles(), 0);

        // Assert: 4 cells x 50 cycles, all robberies, nothing lost
        assertNull(failure.get());
        assertEquals(200, indicators.getIndicators().getTotalIncidents());
        assertEquals(200, indicators.getIndicators().getRobberies());
        assertEquals(1, indicators.getIndicators().getAvailableVehicles());
    }
}
