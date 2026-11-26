package model;

import exceptions.InvalidIncidentException;
import exceptions.InvalidPositionException;
import model.structures.HashTable;
import model.structures.LinkedList;

import java.util.Random;

/**
 * Generates incidents during the simulation: robberies, fires and traffic accidents at random (by cell
 * type probability) and accidents from the AccidentDetector (collisions and congestion of the vehicles). Only walkable cells are candidates (N8): the probability
 * configured for OBSTACLE is ignored.
 */
public class IncidentGenerator {

    private final CityMap map;
    private final HashTable<CellType, Double> robberyProbabilities;
    private final HashTable<CellType, Double> fireProbabilities;
    /** Traffic accidents per cell type (roads); empty with the older constructors. */
    private final HashTable<CellType, Double> accidentProbabilities;
    private final int zoneLimit;
    private final Random random;
    private final IncidentManager manager;
    private final AccidentDetector accidentDetector;

    /**
     * Constructor of the test design document. Fires have probability 0.0 in every cell type
     * and the generator creates its own IncidentManager (see {@link #getIncidentManager()}).
     */
    public IncidentGenerator(CityMap map, HashTable<CellType, Double> robberyProbabilities, int zoneLimit, Random random)
            throws InvalidIncidentException {
        this(map, robberyProbabilities, new HashTable<CellType, Double>(), zoneLimit, random);
    }

    /** Same as above but with an explicit fire probability per cell type. */
    public IncidentGenerator(CityMap map, HashTable<CellType, Double> robberyProbabilities,
                             HashTable<CellType, Double> fireProbabilities, int zoneLimit, Random random)
            throws InvalidIncidentException {
        this(map, robberyProbabilities, fireProbabilities, zoneLimit, random, new IncidentManager(map));
    }

    /** Shares an existing IncidentManager with the rest of the system; no random traffic accidents. */
    public IncidentGenerator(CityMap map, HashTable<CellType, Double> robberyProbabilities,
                             HashTable<CellType, Double> fireProbabilities, int zoneLimit, Random random,
                             IncidentManager manager) throws InvalidIncidentException {
        this(map, robberyProbabilities, fireProbabilities, new HashTable<CellType, Double>(), zoneLimit, random, manager);
    }

    /**
     * Full constructor: also generates traffic accidents with the given probability per cell type
     * (normally ROAD and MAIN_ROAD), so ambulances have work even when no vehicles collide.
     *
     * @throws InvalidIncidentException if a table is null or a probability is outside [0, 1]
     */
    public IncidentGenerator(CityMap map, HashTable<CellType, Double> robberyProbabilities,
                             HashTable<CellType, Double> fireProbabilities,
                             HashTable<CellType, Double> accidentProbabilities, int zoneLimit, Random random,
                             IncidentManager manager) throws InvalidIncidentException {
        if (map == null || random == null || manager == null) {
            throw new InvalidIncidentException("El mapa, el generador aleatorio y el gestor de incidentes son obligatorios.");
        }
        if (zoneLimit <= 0) {
            throw new InvalidIncidentException("El límite de vehículos por zona debe ser mayor que 0.");
        }
        validateProbabilities(robberyProbabilities, "robo");
        validateProbabilities(fireProbabilities, "incendio");
        validateProbabilities(accidentProbabilities, "accidente");
        this.accidentProbabilities = accidentProbabilities;
        this.map = map;
        this.robberyProbabilities = robberyProbabilities;
        this.fireProbabilities = fireProbabilities;
        this.zoneLimit = zoneLimit;
        this.random = random;
        this.manager = manager;
        this.accidentDetector = new AccidentDetector(map, zoneLimit);
    }

    private void validateProbabilities(HashTable<CellType, Double> probabilities, String kind) throws InvalidIncidentException {
        if (probabilities == null) {
            throw new InvalidIncidentException("Las probabilidades de " + kind + " no pueden ser nulas.");
        }
        for (CellType cellType : probabilities.keys()) {
            Double value = probabilities.get(cellType);
            if (value == null || value.isNaN() || value < 0.0 || value > 1.0) {
                throw new InvalidIncidentException("La probabilidad de " + kind + " para " + cellType
                        + " debe estar entre 0.0 y 1.0 (recibido: " + value + ").");
            }
        }
    }

    public IncidentManager getIncidentManager() {
        return manager;
    }

    public int getZoneLimit() {
        return zoneLimit;
    }

    /**
     * Generates the random robberies and fires of one simulation cycle. Every walkable cell is tested
     * once per kind: with probability 1.0 it always generates, with 0.0 it never does.
     * The generation time comes from the manager's clock; the cycle is only validated and shown in the description.
     * <p>Time: best/average/worst O(W*H*log n) with W*H cells (tree insertion per generated incident; O(n) worst).
     * Space: O(k) for the k incidents returned.</p>
     *
     * @param cycle current simulation cycle (not negative)
     * @return the incidents generated in this cycle (possibly empty)
     * @throws InvalidIncidentException if the cycle is negative
     */
    public LinkedList<Incident> generateRandomIncidents(int cycle) throws InvalidIncidentException {
        if (cycle < 0) {
            throw new InvalidIncidentException("El ciclo de simulación no puede ser negativo: " + cycle);
        }
        LinkedList<Incident> generated = new LinkedList<>();
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (!map.isWalkable(x, y)) {
                    continue; // N8
                }
                CellType cellType = cellTypeAt(x, y);
                Position position = new Position(x, y);
                if (random.nextDouble() < probabilityOf(robberyProbabilities, cellType)) {
                    generated.addLast(createIncident(IncidentType.ROBBERY, position, randomSeverity(),
                            "Robo generado automáticamente en " + position + " (ciclo " + cycle + ")"));
                }
                if (random.nextDouble() < probabilityOf(fireProbabilities, cellType)) {
                    generated.addLast(createIncident(IncidentType.FIRE, position, randomSeverity(),
                            "Incendio generado automáticamente en " + position + " (ciclo " + cycle + ")"));
                }
                double accident = probabilityOf(accidentProbabilities, cellType);
                if (accident > 0 && random.nextDouble() < accident) { // no draw without accidents: same sequence as before
                    generated.addLast(createIncident(IncidentType.ACCIDENT, position, randomSeverity(),
                            "Accidente de tránsito en " + position + " (ciclo " + cycle + ")"));
                }
            }
        }
        return generated;
    }

    /**
     * Registers an incident, discarding it (with an exception) if the location is outside the map or on an obstacle.
     * <p>Time: best O(1), average O(log n), worst O(n). Space: O(1).</p>
     *
     * @throws InvalidIncidentException if the incident data or location is invalid
     */
    public Incident createIncident(IncidentType type, Position location, Severity severity, String description)
            throws InvalidIncidentException {
        return manager.registerIncident(type, location, severity, description);
    }

    /**
     * Turns the accidents detected among the vehicles into ACCIDENT incidents. An accident is not registered
     * again while another active ACCIDENT already exists at the same position.
     * Severity by criterion: SAME_POSITION = HIGH, CRITICAL_CONGESTION = MEDIUM, RISKY_ROUTE_CROSSING = LOW.
     * <p>Time: O(n^2 + a*m) with n vehicles, a reports and m active incidents. Space: O(n + a).</p>
     */
    public LinkedList<Incident> generateAccidentIncidents(LinkedList<Vehicle> vehicles) throws InvalidIncidentException {
        LinkedList<Incident> generated = new LinkedList<>();
        for (AccidentReport report : accidentDetector.detect(vehicles)) {
            if (hasActiveAccidentAt(report.getPosition())) {
                continue;
            }
            generated.addLast(createIncident(IncidentType.ACCIDENT, report.getPosition(),
                    severityFor(report.getCriterion()), report.getDescription()));
        }
        return generated;
    }

    private boolean hasActiveAccidentAt(Position position) {
        for (Incident incident : manager.getActiveIncidents()) {
            if (incident.getType() == IncidentType.ACCIDENT && incident.getLocation().equals(position)) {
                return true;
            }
        }
        return false;
    }

    private Severity severityFor(AccidentCriterion criterion) {
        switch (criterion) {
            case SAME_POSITION:
                return Severity.HIGH;
            case CRITICAL_CONGESTION:
                return Severity.MEDIUM;
            default:
                return Severity.LOW;
        }
    }

    private Severity randomSeverity() {
        Severity[] values = Severity.values();
        return values[random.nextInt(values.length)];
    }

    private double probabilityOf(HashTable<CellType, Double> probabilities, CellType cellType) {
        Double value = probabilities.get(cellType);
        return value == null ? 0.0 : value;
    }

    private CellType cellTypeAt(int x, int y) throws InvalidIncidentException {
        try {
            return map.getCellType(x, y);
        } catch (InvalidPositionException e) {
            throw new InvalidIncidentException("Posición inválida durante la generación: " + e.getMessage());
        }
    }
}
