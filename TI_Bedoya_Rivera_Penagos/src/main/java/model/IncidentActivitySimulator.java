package model;

import exceptions.EmptyStructureException;

import java.util.Random;

/**
 * Produces incident activity so the "Estadísticas" screen can be seen moving while the full simulation
 * (map, vehicles and dispatch) is being integrated. On each {@link #step()} the clock advances, a random
 * incident is generated and, sometimes, the incident with the highest priority is attended and resolved.
 * <p>
 * It is meant to run in a background thread: every change goes through the {@code synchronized} methods
 * of {@link IncidentManager}, which is the shared resource, so the screen can read at the same time.
 * </p>
 */
public class IncidentActivitySimulator {

    /** Vehicle used to attend the incidents of the simulated activity. */
    public static final String DEMO_VEHICLE_ID = "V-DEMO";

    private static final String[] DESCRIPTIONS = {
            "Choque en la Cra. 28", "Robo a transeúnte", "Incendio en local comercial",
            "Accidente de moto", "Hurto de vehículo", "Conato de incendio"
    };

    private final IncidentManager incidents;
    private final Random random;
    private final int mapWidth;
    private final int mapHeight;

    /**
     * @param incidents manager that is shared with the screen
     * @param random    source of randomness (a fixed seed makes the tests repeatable)
     * @param mapWidth  number of columns where incidents can appear
     * @param mapHeight number of rows where incidents can appear
     * @throws IllegalArgumentException if a reference is null or the map has no cells
     */
    public IncidentActivitySimulator(IncidentManager incidents, Random random, int mapWidth, int mapHeight) {
        if (incidents == null || random == null) {
            throw new IllegalArgumentException("El gestor de incidentes y el generador aleatorio son obligatorios.");
        }
        if (mapWidth <= 0 || mapHeight <= 0) {
            throw new IllegalArgumentException("El mapa debe tener al menos una celda: " + mapWidth + " x " + mapHeight);
        }
        this.incidents = incidents;
        this.random = random;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
    }

    /**
     * One cycle of activity: the clock advances between 5 and 30 seconds, one incident is generated and,
     * with probability 1/2 when there are at least 3 active incidents, the most urgent one is resolved.
     * <p>Time: O(n) in the worst case (removal from the heap). Space: O(1).</p>
     *
     * @return the incident that was resolved in this step, or null if none was
     * @throws RuntimeException the model exceptions (InvalidIncidentException, InvalidStatusTransitionException...)
     *                          if it rejects an operation; with valid data it never happens
     */
    public Incident step() {
        incidents.getClock().advance(5 + random.nextInt(26));
        IncidentType type = IncidentType.values()[random.nextInt(IncidentType.values().length)];
        Severity severity = Severity.values()[random.nextInt(Severity.values().length)];
        Position location = new Position(random.nextInt(mapWidth), random.nextInt(mapHeight));
        incidents.registerIncident(type, location, severity, DESCRIPTIONS[random.nextInt(DESCRIPTIONS.length)]);

        if (incidents.getActiveIncidentCount() >= 3 && random.nextBoolean()) {
            return resolveMostUrgent();
        }
        return null;
    }

    /** Attends and resolves the incident with the highest priority. */
    private Incident resolveMostUrgent() {
        Incident top;
        try {
            top = incidents.getHighestPriorityIncident();
        } catch (EmptyStructureException e) {
            return null;
        }
        if (top.getStatus() == IncidentStatus.PENDING) {
            incidents.updateIncident(top.getId(), IncidentStatus.IN_PROGRESS, DEMO_VEHICLE_ID, null);
        }
        int now = incidents.getClock().getSeconds();
        return incidents.updateIncident(top.getId(), IncidentStatus.RESOLVED, null, now);
    }
}
