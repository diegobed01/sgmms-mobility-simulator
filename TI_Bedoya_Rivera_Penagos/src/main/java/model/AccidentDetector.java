package model;

import exceptions.InvalidIncidentException;
import model.structures.HashTable;
import model.structures.LinkedList;

/**
 * Decides when an accident happens, using three criteria evaluated in this order (N3):
 * <ol>
 *   <li>SAME_POSITION: two or more vehicles are in the same cell.</li>
 *   <li>CRITICAL_CONGESTION: a zone holds MORE vehicles than the limit (exactly the limit is fine).
 *       Zones are square blocks of {@link #ZONE_SIZE} x {@link #ZONE_SIZE} cells.</li>
 *   <li>RISKY_ROUTE_CROSSING (predictive): two or more planned routes include the same MAIN_ROAD cell
 *       with the same estimated arrival time, even if no vehicle is there yet.</li>
 * </ol>
 * Only one report is produced per position: the criterion with the highest precedence.
 */
public class AccidentDetector {

    /** Side, in cells, of the square blocks that make up a congestion zone. */
    public static final int ZONE_SIZE = 3;

    private final CityMap map;
    private final int zoneLimit;
    private RoadNetworkAnalyzer network; // optional (RF31): adds the risk points as critical cells
    private HashTable<Position, Boolean> riskPoints = new HashTable<>();

    /**
     * @param zoneLimit maximum number of vehicles allowed in a zone (must be greater than 0)
     * @throws InvalidIncidentException if the map is null or the limit is not positive
     */
    public AccidentDetector(CityMap map, int zoneLimit) throws InvalidIncidentException {
        if (map == null) {
            throw new InvalidIncidentException("El mapa del detector de accidentes no puede ser nulo.");
        }
        if (zoneLimit <= 0) {
            throw new InvalidIncidentException("El límite de vehículos por zona debe ser mayor que 0.");
        }
        this.map = map;
        this.zoneLimit = zoneLimit;
    }

    /**
     * Detector that also uses the road network (RF31): besides MAIN_ROAD cells, the risk points found
     * with DFS (cells on a cycle where two or more moving routes converge) are critical crossings for
     * the RISKY_ROUTE_CROSSING criterion.
     *
     * <p>Time: best, average and worst O(1): it only stores the references. Space: O(1).</p>
     *
     * @param network road network of the same map; null behaves like the two-argument constructor
     * @throws InvalidIncidentException if the map is null or the limit is not positive
     */
    public AccidentDetector(CityMap map, int zoneLimit, RoadNetworkAnalyzer network) throws InvalidIncidentException {
        this(map, zoneLimit);
        this.network = network;
    }

    /**
     * Detects the accidents of the current cycle.
     * <p>Time: best O(n), average O(n^2 + Z*n + r^2), worst O(n^2 * L) with n vehicles, Z zones, r routes
     * and L the route length. Space: O(n) (array copy plus the reports).</p>
     *
     * @return one report per accident position (empty if none); never null
     * @throws InvalidIncidentException if the vehicle list is null
     */
    public LinkedList<AccidentReport> detect(LinkedList<Vehicle> vehicles) throws InvalidIncidentException {
        if (vehicles == null) {
            throw new InvalidIncidentException("La lista de vehículos no puede ser nula.");
        }
        Vehicle[] all = new Vehicle[vehicles.size()];
        int count = 0;
        for (Vehicle vehicle : vehicles) {
            all[count++] = vehicle;
        }

        LinkedList<AccidentReport> reports = new LinkedList<>();
        LinkedList<Position> reported = new LinkedList<>();

        riskPoints = new HashTable<>();
        if (network != null) {
            for (Position p : network.findRiskPoints(vehicles)) {
                riskPoints.put(p, Boolean.TRUE);
            }
        }
        detectSamePosition(all, reports, reported);
        detectCongestion(all, reports, reported);
        detectRiskyCrossings(all, reports, reported);
        return reports;
    }

    private void detectSamePosition(Vehicle[] all, LinkedList<AccidentReport> reports, LinkedList<Position> reported) {
        for (Vehicle vehicle : all) {
            Position position = vehicle.getPosition();
            if (reported.contains(position)) {
                continue;
            }
            int sharing = 0;
            for (Vehicle other : all) {
                if (other.getPosition().equals(position)) {
                    sharing++;
                }
            }
            if (sharing >= 2) {
                add(reports, reported, position, AccidentCriterion.SAME_POSITION,
                        sharing + " vehículos ocupan la misma posición " + position);
            }
        }
    }

    private void detectCongestion(Vehicle[] all, LinkedList<AccidentReport> reports, LinkedList<Position> reported) {
        for (int zoneY = 0; zoneY < map.getHeight(); zoneY += ZONE_SIZE) {
            for (int zoneX = 0; zoneX < map.getWidth(); zoneX += ZONE_SIZE) {
                int inZone = 0;
                Position reportAt = null;
                for (Vehicle vehicle : all) {
                    Position p = vehicle.getPosition();
                    boolean inside = p.getX() >= zoneX && p.getX() < zoneX + ZONE_SIZE
                            && p.getY() >= zoneY && p.getY() < zoneY + ZONE_SIZE;
                    if (inside) {
                        inZone++;
                        if (reportAt == null && !reported.contains(p)) {
                            reportAt = p;
                        }
                    }
                }
                if (inZone > zoneLimit && reportAt != null) {
                    add(reports, reported, reportAt, AccidentCriterion.CRITICAL_CONGESTION,
                            inZone + " vehículos en la zona que inicia en (" + zoneX + "," + zoneY
                                    + ") superan el límite de " + zoneLimit);
                }
            }
        }
    }

    private void detectRiskyCrossings(Vehicle[] all, LinkedList<AccidentReport> reports, LinkedList<Position> reported) {
        for (int i = 0; i < all.length; i++) {
            LinkedList<Position> route = all[i].getPlannedRoute();
            if (route == null) {
                continue;
            }
            for (Position cell : route) {
                if (reported.contains(cell) || !isCritical(cell)) {
                    continue;
                }
                int arrival = arrivalTime(all[i], cell);
                if (arrival < 0) {
                    continue;
                }
                for (int j = i + 1; j < all.length; j++) {
                    if (arrivalTime(all[j], cell) == arrival) {
                        add(reports, reported, cell, AccidentCriterion.RISKY_ROUTE_CROSSING,
                                "Dos rutas llegan al punto crítico " + cell + " en el mismo instante (paso " + arrival + ")");
                        break;
                    }
                }
            }
        }
    }

    /** A cell is critical if it is a MAIN_ROAD or, when the road network is known, a risk point (RF31). */
    private boolean isCritical(Position cell) {
        return isMainRoad(cell) || riskPoints.containsKey(cell);
    }

    private boolean isMainRoad(Position cell) {
        try {
            return map.isInside(cell) && map.getCellType(cell) == CellType.MAIN_ROAD;
        } catch (exceptions.InvalidPositionException e) {
            return false; // never happens: isInside was checked first
        }
    }

    /** Steps from the vehicle's current position to the cell along its route, or -1 if it does not pass there. */
    private int arrivalTime(Vehicle vehicle, Position cell) {
        LinkedList<Position> route = vehicle.getPlannedRoute();
        if (route == null) {
            return -1;
        }
        int target = indexOf(route, cell);
        if (target < 0) {
            return -1;
        }
        int start = indexOf(route, vehicle.getPosition());
        if (start < 0) {
            start = 0;
        }
        return target >= start ? target - start : -1;
    }


    /** Index of a position inside a route, or -1. (The shared LinkedList has no indexOf.) O(L). */
    private static int indexOf(LinkedList<Position> route, Position position) {
        int index = 0;
        for (Position candidate : route) {
            if (candidate.equals(position)) {
                return index;
            }
            index++;
        }
        return -1;
    }

    private void add(LinkedList<AccidentReport> reports, LinkedList<Position> reported, Position position,
                     AccidentCriterion criterion, String detail) {
        reports.addLast(new AccidentReport(position, criterion, "[" + criterion + "] " + detail));
        reported.addLast(position);
    }
}
