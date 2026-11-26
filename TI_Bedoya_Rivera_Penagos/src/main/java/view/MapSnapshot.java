package view;

import model.CellType;
import model.CityMap;
import model.Incident;
import model.Position;
import model.Road;
import model.Vehicle;
import model.structures.LinkedList;

/**
 * Everything the {@link MapRenderer} needs to draw one frame of the Traffic Map: the map, the operator, the
 * vehicles, the active incidents and the emergency corridors (RF-2, RF-12). It is built by the controller after
 * every change and it is only READ by the view, so the view never touches the model (MVC). It does not use JavaFX,
 * so it is tested with plain JUnit.
 * <p>
 * The lists are the project's own {@link LinkedList}. A null list is read as an empty one. The snapshot does not
 * copy them: it holds the references it is given for the time of one drawing.
 * </p>
 */
public final class MapSnapshot {

    private final CityMap map;
    private final Position operator;
    private final LinkedList<Vehicle> vehicles;
    private final LinkedList<Incident> incidents;
    private final LinkedList<Road> corridors;
    private final LinkedList<Road> blockedRoads;

    /**
     * @param map       map to draw (null means nothing to draw)
     * @param operator  position of the operator, or null if it is not shown
     * @param vehicles  vehicles to draw, or null for none
     * @param incidents active incidents to draw, or null for none
     * @param corridors emergency corridors to draw, or null for none
     */
    public MapSnapshot(CityMap map, Position operator, LinkedList<Vehicle> vehicles,
                       LinkedList<Incident> incidents, LinkedList<Road> corridors) {
        this(map, operator, vehicles, incidents, corridors, null);
    }

    /**
     * Same as above plus the roads blocked by the operator (CyED RF31), drawn in red.
     *
     * @param blockedRoads blocked roads to draw, or null for none
     */
    public MapSnapshot(CityMap map, Position operator, LinkedList<Vehicle> vehicles,
                       LinkedList<Incident> incidents, LinkedList<Road> corridors, LinkedList<Road> blockedRoads) {
        this.blockedRoads = blockedRoads == null ? new LinkedList<>() : blockedRoads;
        this.map = map;
        this.operator = operator;
        this.vehicles = vehicles == null ? new LinkedList<>() : vehicles;
        this.incidents = incidents == null ? new LinkedList<>() : incidents;
        this.corridors = corridors == null ? new LinkedList<>() : corridors;
    }

    /** @return a snapshot with only the map and the operator (no vehicles, incidents or corridors). */
    public static MapSnapshot of(CityMap map, Position operator) {
        return new MapSnapshot(map, operator, null, null, null);
    }

    public CityMap getMap() {
        return map;
    }

    public Position getOperator() {
        return operator;
    }

    public LinkedList<Vehicle> getVehicles() {
        return vehicles;
    }

    public LinkedList<Incident> getIncidents() {
        return incidents;
    }

    public LinkedList<Road> getCorridors() {
        return corridors;
    }

    public LinkedList<Road> getBlockedRoads() {
        return blockedRoads;
    }

    /**
     * Text for the message bar when the user clicks a cell: kind of cell, vehicles and incidents on it.
     * <p>Time: O(v + i) for v vehicles and i incidents. Space: O(v + i) for the text.</p>
     *
     * @param position the cell clicked
     * @return the description; "fuera del mapa" if the position is null or outside the map
     */
    public String describeCell(Position position) {
        if (map == null || position == null || !map.isInside(position)) {
            return "Posición fuera del mapa.";
        }
        StringBuilder text = new StringBuilder("Celda " + position + ": " + cellName(map.getCellType(position)) + ".");
        boolean any = false;
        for (Vehicle vehicle : vehicles) {
            if (position.equals(vehicle.getPosition())) {
                text.append(any ? ", " : " Vehículos: ").append(vehicle);
                any = true;
            }
        }
        any = false;
        for (Incident incident : incidents) {
            if (position.equals(incident.getLocation())) {
                text.append(any ? ", " : " Incidentes: ").append(incident);
                any = true;
            }
        }
        if (operator != null && operator.equals(position)) {
            text.append(" Operador aquí.");
        }
        for (Road road : blockedRoads) {
            if (position.equals(road.getFrom()) || position.equals(road.getTo())) {
                text.append(" Vía bloqueada: ").append(road.getFrom()).append(" - ").append(road.getTo()).append('.');
            }
        }
        return text.toString();
    }

    /** Spanish name of a cell type for the screen. Time: O(1). Space: O(1). */
    static String cellName(CellType type) {
        switch (type) {
            case ROAD:
                return "vía";
            case OBSTACLE:
                return "obstáculo";
            case RESIDENTIAL:
                return "zona residencial";
            case COMMERCIAL:
                return "zona comercial";
            case MAIN_ROAD:
                return "vía principal";
            default:
                return type.name();
        }
    }
}
