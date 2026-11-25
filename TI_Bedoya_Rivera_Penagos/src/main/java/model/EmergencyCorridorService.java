package model;

import exceptions.InvalidMapException;
import model.structures.AdjacencyListGraph;
import model.structures.Edge;
import model.structures.LinkedList;
import model.structures.MinimumSpanningTree;

/**
 * Emergency corridors (APO RF-12, CyED RF34): the minimum spanning tree of the road network computed on
 * <b>base distances</b> (congestion ignored), i.e. the subset of roads of minimum total cost that keeps
 * the whole city connected, which the administration would prioritise for maintenance or clearing.
 * <p>It is computed with both algorithms of the graph: Prim (custom min-heap, O(E log V)) and Kruskal
 * (custom Union-Find, O(E log E)). Both give the same total cost; when there are ties in the weights
 * they may choose different roads. Blocked roads are not part of the network. The trees are cached and
 * recomputed only when the network changes (its revision).</p>
 * <p>The corridors are shown as an optional layer of the Traffic Map ({@link #setLayerVisible}).</p>
 */
public class EmergencyCorridorService {

    private final RoadNetworkAnalyzer network;
    private boolean layerVisible;
    private int computedRevision = -1;
    private MinimumSpanningTree<Position> prim;
    private MinimumSpanningTree<Position> kruskal;

    /**
     * Builds the road network of the map (one vertex per walkable cell, roads of base distance 1).
     *
     * @throws InvalidMapException if the map is null or has no walkable cell
     */
    public EmergencyCorridorService(CityMap map) throws InvalidMapException {
        this(networkOf(map));
    }

    /**
     * Uses an existing road network (with the distances of the routes file and its blocked roads).
     *
     * @throws InvalidMapException if the network is null
     */
    public EmergencyCorridorService(RoadNetworkAnalyzer network) throws InvalidMapException {
        if (network == null) {
            throw new InvalidMapException("La red vial de los corredores no puede ser nula.");
        }
        this.network = network;
    }

    private static RoadNetworkAnalyzer networkOf(CityMap map) {
        if (map == null) {
            throw new InvalidMapException("El mapa de los corredores no puede ser nulo.");
        }
        for (int y = 0; y < map.getHeight(); y++) {
            for (int x = 0; x < map.getWidth(); x++) {
                if (map.isWalkable(x, y)) {
                    // the Monitoring Center does not matter for the corridors: any walkable cell works
                    return new RoadNetworkAnalyzer(map, new Position(x, y));
                }
            }
        }
        throw new InvalidMapException("El mapa no tiene celdas transitables.");
    }

    /**
     * @return the corridors (Kruskal's tree)
     * @throws InvalidMapException if the network is disconnected: no tree can keep the city connected
     */
    public LinkedList<Road> getEmergencyCorridors() throws InvalidMapException {
        return getKruskalCorridors();
    }

    /** @return the total base distance of the corridors. @throws InvalidMapException if disconnected */
    public double getCorridorCost() throws InvalidMapException {
        return getKruskalCost();
    }

    /** @return the corridors computed with Prim. @throws InvalidMapException if disconnected */
    public LinkedList<Road> getPrimCorridors() throws InvalidMapException {
        compute();
        return toRoads(prim);
    }

    /** @return the corridors computed with Kruskal. @throws InvalidMapException if disconnected */
    public LinkedList<Road> getKruskalCorridors() throws InvalidMapException {
        compute();
        return toRoads(kruskal);
    }

    /**
     * @return total cost of Prim's tree
     * <p>Time: best and average O(1) (cached tree, the network did not change); worst O(V + E + E log V
     * + E log E) when the network changed and both trees are rebuilt. Space: O(V + E).</p>
     * @throws InvalidMapException if disconnected
     */
    public double getPrimCost() throws InvalidMapException {
        compute();
        return prim.getTotalWeight();
    }

    /**
     * @return total cost of Kruskal's tree
     * <p>Time: best and average O(1) (cached tree); worst O(V + E + E log V + E log E) after a change of
     * the network. Space: O(V + E).</p>
     * @throws InvalidMapException if disconnected
     */
    public double getKruskalCost() throws InvalidMapException {
        compute();
        return kruskal.getTotalWeight();
    }

    /**
     * Shows or hides the corridors layer. To show it the corridors must exist.
     *
     * @throws InvalidMapException if it is shown on a disconnected network; the layer stays hidden
     */
    public void setLayerVisible(boolean visible) throws InvalidMapException {
        if (visible) {
            compute();
        }
        layerVisible = visible;
    }

    public boolean isLayerVisible() {
        return layerVisible;
    }

    // ------------------------------------------------------------ helpers

    /**
     * Builds the graph of base distances (blocked roads excluded) and runs Prim and Kruskal on it.
     * <p>Time: O(V + E) to build + O(E log V) Prim + O(E log E) Kruskal, only when the network changed.
     * Space: O(V + E).</p>
     */
    private void compute() throws InvalidMapException {
        if (computedRevision == network.getRevision() && prim != null) {
            return;
        }
        AdjacencyListGraph<Position> base = new AdjacencyListGraph<>();
        for (Position zone : network.getGraph().getVertices()) {
            base.addVertex(zone);
        }
        for (Road road : network.getRoads()) {
            if (!network.isBlocked(road.getFrom(), road.getTo())) {
                base.addEdge(road.getFrom(), road.getTo(), road.getBaseDistance());
            }
        }
        MinimumSpanningTree<Position> byKruskal = base.kruskalMST();
        if (!byKruskal.isSpanningTree()) {
            throw new InvalidMapException("La red vial está desconectada (" + byKruskal.getTreeCount()
                    + " componentes): no existen corredores que mantengan toda la ciudad conectada.");
        }
        prim = base.primMST(base.getVertices().getFirst());
        kruskal = byKruskal;
        computedRevision = network.getRevision();
    }

    private LinkedList<Road> toRoads(MinimumSpanningTree<Position> tree) {
        LinkedList<Road> roads = new LinkedList<>();
        for (Edge<Position> edge : tree.getEdges()) {
            roads.addLast(network.findRoad(edge.getSource(), edge.getTarget()));
        }
        return roads;
    }
}
