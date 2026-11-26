package controller;

import exceptions.InvalidMobilityQueryException;
import model.LeastCostRoute;
import model.MobilityResponse;
import model.MobilityService;
import model.Position;
import model.SimulationSystem;
import model.structures.LinkedList;

import java.util.Locale;

/**
 * Mobility query of the "Mapa de tráfico" (RF-11): distance and estimated response time between two
 * cells, and the least-cost route on the road graph of the shared simulation (congestion included).
 * <p>It does not use JavaFX: the map screen passes the texts of its fields and shows the answer.</p>
 */
public final class MobilityQuery {

    /** Speed used for the estimated time: one road segment per second of simulation. */
    public static final double SPEED = 1.0;

    private MobilityQuery() {
        // only static methods
    }

    /**
     * Reads a cell written as "x,y" (spaces and parentheses are allowed).
     *
     * @throws InvalidMobilityQueryException if the text is empty or is not two whole numbers
     */
    public static Position parse(String text, String name) {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidMobilityQueryException("Escribe la celda de " + name + " como x,y (o haz clic en el mapa).");
        }
        String clean = text.replace("(", "").replace(")", "").trim();
        String[] parts = clean.split("\\s*[,;\\s]\\s*");
        if (parts.length != 2) {
            throw new InvalidMobilityQueryException("La celda de " + name + " debe tener la forma x,y, pero es \"" + text.trim() + "\".");
        }
        try {
            return new Position(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        } catch (NumberFormatException e) {
            throw new InvalidMobilityQueryException("La celda de " + name + " debe tener dos números enteros, pero es \"" + text.trim() + "\".");
        }
    }

    /**
     * Answers the query in words.
     *
     * @throws exceptions.SGMMSException if a cell is outside the map, is an obstacle or there is no route
     */
    public static String describe(SimulationSystem system, Position origin, Position destination) {
        if (system == null) {
            throw new InvalidMobilityQueryException("La consulta de movilidad necesita la simulación cargada desde los JSON.");
        }
        MobilityResponse response = new MobilityService(system.getMap()).estimateResponse(origin, destination, SPEED);
        LeastCostRoute route = system.getNetwork().findLeastCostRoute(origin, destination);
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT,
                "De %s a %s: distancia %.1f, tiempo estimado de respuesta %.1f s.", origin, destination,
                response.getDistance(), response.getEstimatedTime()));
        if (route.isReachable()) {
            text.append(String.format(Locale.ROOT, " Ruta de menor costo en la red vial (costo %.1f): ", route.getCost()))
                .append(path(route.getRoute()));
        }
        return text.toString();
    }

    /** Cells of a route joined with arrows; long routes are shortened in the middle. */
    static String path(LinkedList<Position> route) {
        StringBuilder text = new StringBuilder();
        int size = route.size();
        int index = 0;
        for (Position cell : route) {
            if (size > 12 && index >= 5 && index < size - 5) {
                if (index == 5) {
                    text.append(" -> ...");
                }
                index++;
                continue;
            }
            if (text.length() > 0) {
                text.append(" -> ");
            }
            text.append(cell);
            index++;
        }
        return text.toString();
    }
}
