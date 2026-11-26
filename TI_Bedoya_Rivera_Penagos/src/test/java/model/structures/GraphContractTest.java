package model.structures;

import exceptions.VertexNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests shared by both representations. {@link AdjacencyListGraphTest} and
 * {@link AdjacencyMatrixGraphTest} run every test of this class on their own graph, which shows
 * that both implementations of {@link IGraph} behave the same.
 *
 * <p>Scenario {@code setUpCity} (hand-computed reference graph, 6 vertices and 9 edges):</p>
 * <pre>
 *   A-B 4   A-C 2   B-C 1   B-D 5   C-D 8
 *   C-E 10  D-E 2   D-F 6   E-F 3
 * </pre>
 * Hand-computed results from A: Dijkstra A=0, C=2, B=3, D=8, E=10, F=13 (path A-C-B-D-E-F);
 * BFS hops A=0, B=1, C=1, D=2, E=2, F=3; MST weight 13 (B-C, A-C, D-E, E-F, B-D).
 */
abstract class GraphContractTest {

    private static final double EPS = 1e-9;

    protected IGraph<String> graph;

    /** @return an empty graph of the representation under test. */
    protected abstract IGraph<String> newGraph();

    @BeforeEach
    void setUp() {
        graph = newGraph();
    }

    private void setUpCity() {
        for (String v : new String[]{"A", "B", "C", "D", "E", "F"}) {
            graph.addVertex(v);
        }
        graph.addEdge("A", "B", 4);
        graph.addEdge("A", "C", 2);
        graph.addEdge("B", "C", 1);
        graph.addEdge("B", "D", 5);
        graph.addEdge("C", "D", 8);
        graph.addEdge("C", "E", 10);
        graph.addEdge("D", "E", 2);
        graph.addEdge("D", "F", 6);
        graph.addEdge("E", "F", 3);
    }

    /** City graph plus a second component {G, H} and an isolated vertex I. */
    private void setUpDisconnected() {
        setUpCity();
        graph.addVertex("G");
        graph.addVertex("H");
        graph.addVertex("I");
        graph.addEdge("G", "H", 1);
    }

    private static String list(LinkedList<String> l) {
        StringBuilder sb = new StringBuilder();
        for (String s : l) {
            sb.append(s);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------ basic operations

    @Test
    void addVertexAndEdgesUpdateCounts() {
        setUpCity();
        assertEquals(6, graph.vertexCount());
        assertEquals(9, graph.edgeCount());
        assertTrue(graph.hasEdge("A", "B"));
        assertTrue(graph.hasEdge("B", "A"), "the graph is undirected");
        assertEquals(4.0, graph.getWeight("B", "A"), EPS);
    }

    @Test
    void duplicateVertexIsIgnored() {
        assertTrue(graph.addVertex("A"));
        assertFalse(graph.addVertex("A"));
        assertEquals(1, graph.vertexCount());
    }

    @Test
    void addingAnExistingEdgeReplacesItsWeight() {
        setUpCity();
        assertFalse(graph.addEdge("B", "A", 7));
        assertEquals(7.0, graph.getWeight("A", "B"), EPS);
        assertEquals(9, graph.edgeCount());
    }

    @Test
    void removeEdgeBlocksTheRoad() {
        setUpCity();
        assertTrue(graph.removeEdge("D", "E"));
        assertFalse(graph.hasEdge("E", "D"));
        assertEquals(Double.POSITIVE_INFINITY, graph.getWeight("D", "E"));
        assertEquals(8, graph.edgeCount());
        assertFalse(graph.removeEdge("D", "E"), "removing it again does nothing");
    }

    @Test
    void weightOfAVertexToItselfIsZero() {
        setUpCity();
        assertEquals(0.0, graph.getWeight("C", "C"), EPS);
    }

    @Test
    void getAdjacentListsTheNeighbours() {
        setUpCity();
        LinkedList<String> adjacent = graph.getAdjacent("D");
        assertEquals(4, adjacent.size());
        for (String v : new String[]{"B", "C", "E", "F"}) {
            assertTrue(adjacent.contains(v), v);
        }
    }

    @Test
    void getEdgesReturnsEveryEdgeOnce() {
        setUpCity();
        assertEquals(9, graph.getEdges().size());
    }

    @Test
    void invalidEdgesAreRejected() {
        setUpCity();
        assertThrows(VertexNotFoundException.class, () -> graph.addEdge("A", "Z", 1));
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge("A", "A", 1));
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge("A", "F", -1));
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge("A", "F", Double.NaN));
        assertThrows(NullPointerException.class, () -> graph.addVertex(null));
        assertEquals(9, graph.edgeCount());
    }

    @Test
    void graphGrowsBeyondItsInitialCapacity() {
        for (int i = 0; i < 40; i++) {
            graph.addVertex("V" + i);
            if (i > 0) {
                graph.addEdge("V" + (i - 1), "V" + i, 1);
            }
        }
        assertEquals(40, graph.vertexCount());
        assertEquals(39, graph.bfs("V0").getDistance("V39"));
        assertEquals(39.0, graph.dijkstra("V0").getDistance("V39"), EPS);
    }

    // ------------------------------------------------------------ more cases per operation
    // (test design: every operation has a standard, a limit and an interesting case)

    @Test
    void emptyGraphHasNoVerticesEdgesOrComponents() {
        assertEquals(0, graph.vertexCount());
        assertEquals(0, graph.edgeCount());
        assertEquals(0, graph.getVertices().size());
        assertEquals(0, graph.getEdges().size());
        assertEquals(0, graph.dfs().getComponentCount());
        assertEquals(0, graph.floydWarshall().size());
        assertEquals(0.0, graph.kruskalMST().getTotalWeight(), EPS);
    }

    @Test
    void getVerticesKeepsTheInsertionOrder() {
        setUpCity();
        assertEquals("ABCDEF", list(graph.getVertices()));
    }

    @Test
    void containsVertexForExistingMissingAndNull() {
        setUpCity();
        assertTrue(graph.containsVertex("A"));
        assertFalse(graph.containsVertex("Z"));
        assertFalse(graph.containsVertex(null));
    }

    @Test
    void edgeWithWeightZeroIsAValidEdge() {
        graph.addVertex("A");
        graph.addVertex("B");
        assertTrue(graph.addEdge("A", "B", 0));
        assertTrue(graph.hasEdge("A", "B"));
        assertEquals(0.0, graph.dijkstra("A").getDistance("B"), EPS);
    }

    @Test
    void removedEdgeCanBeAddedAgain() {
        setUpCity();
        graph.removeEdge("D", "E");
        assertTrue(graph.addEdge("E", "D", 2), "it is new again");
        assertEquals(9, graph.edgeCount());
        assertEquals(10.0, graph.dijkstra("A").getDistance("E"), EPS);
    }

    @Test
    void removeEdgeWithMissingVertexThrowsAndSelfPairIsFalse() {
        setUpCity();
        assertThrows(VertexNotFoundException.class, () -> graph.removeEdge("A", "Z"));
        assertFalse(graph.removeEdge("A", "A"));
        assertEquals(9, graph.edgeCount());
    }

    @Test
    void hasEdgeIsFalseForNonAdjacentAndSameVertex() {
        setUpCity();
        assertFalse(graph.hasEdge("A", "F"));
        assertFalse(graph.hasEdge("A", "A"));
        assertThrows(VertexNotFoundException.class, () -> graph.hasEdge("A", "Z"));
    }

    @Test
    void getWeightOfNonAdjacentIsInfiniteAndMissingVertexThrows() {
        setUpCity();
        assertEquals(Double.POSITIVE_INFINITY, graph.getWeight("A", "F"));
        assertThrows(VertexNotFoundException.class, () -> graph.getWeight("Z", "A"));
    }

    @Test
    void getAdjacentOfIsolatedVertexIsEmpty() {
        setUpDisconnected();
        assertEquals(0, graph.getAdjacent("I").size());
        assertThrows(VertexNotFoundException.class, () -> graph.getAdjacent("Z"));
    }

    @Test
    void getAdjacentForgetsARemovedEdge() {
        setUpCity();
        graph.removeEdge("D", "F");
        LinkedList<String> adjacent = graph.getAdjacent("D");
        assertEquals(3, adjacent.size());
        assertFalse(adjacent.contains("F"));
        assertFalse(graph.getAdjacent("F").contains("D"), "both directions are removed");
    }

    @Test
    void getEdgesKeepsTheWeightsAndFollowsRemovals() {
        setUpCity();
        graph.removeEdge("C", "E");
        LinkedList<Edge<String>> edges = graph.getEdges();
        assertEquals(8, edges.size());
        double total = 0;
        for (Edge<String> e : edges) {
            total += e.getWeight();
        }
        assertEquals(41.0 - 10.0, total, EPS); // the nine weights add 41; C-E (10) was removed
    }

    // ------------------------------------------------------------ BFS

    @Test
    void bfsComputesHopsOnTheHandComputedGraph() {
        setUpCity();
        BfsResult<String> r = graph.bfs("A");
        assertEquals(0, r.getDistance("A"));
        assertEquals(1, r.getDistance("B"));
        assertEquals(1, r.getDistance("C"));
        assertEquals(2, r.getDistance("D"));
        assertEquals(2, r.getDistance("E"));
        assertEquals(3, r.getDistance("F"));
        assertTrue(r.reachedAll());
        assertEquals("A", r.getOrder().getFirst());
        assertEquals(4, r.getPathTo("F").size(), "3 edges, 4 vertices");
    }

    @Test
    void bfsOnDisconnectedGraphReportsUnreachableVertices() {
        setUpDisconnected();
        BfsResult<String> r = graph.bfs("A");
        assertFalse(r.reachedAll());
        assertEquals(6, r.getReachableCount());
        assertEquals(-1, r.getDistance("G"));
        assertFalse(r.isReachable("I"));
        assertEquals("GHI", list(r.getUnreachable()));
        assertEquals(0, r.getPathTo("H").size());
    }

    @Test
    void bfsFromMissingVertexThrows() {
        setUpCity();
        assertThrows(VertexNotFoundException.class, () -> graph.bfs("Z"));
    }

    // ------------------------------------------------------------ DFS

    @Test
    void dfsFindsTheConnectedComponents() {
        setUpDisconnected();
        DfsResult<String> r = graph.dfs();
        assertEquals(3, r.getComponentCount());
        assertFalse(r.isConnected());
        assertTrue(r.areConnected("A", "F"));
        assertFalse(r.areConnected("A", "G"));
        assertEquals(9, r.getOrder().size(), "DFS visits every vertex");
    }

    @Test
    void dfsSplitsAComponentWhenABridgeIsBlocked() {
        graph.addVertex("A");
        graph.addVertex("B");
        graph.addVertex("C");
        graph.addEdge("A", "B", 1);
        graph.addEdge("B", "C", 1);
        assertTrue(graph.dfs().isConnected());
        graph.removeEdge("B", "C");
        DfsResult<String> r = graph.dfs();
        assertEquals(2, r.getComponentCount());
        assertFalse(r.areConnected("A", "C"));
    }

    @Test
    void dfsDetectsCyclesAndBridges() {
        // triangle A-B-C with a tail C-D: A, B, C are on a cycle; C-D is a bridge
        for (String v : new String[]{"A", "B", "C", "D"}) {
            graph.addVertex(v);
        }
        graph.addEdge("A", "B", 1);
        graph.addEdge("B", "C", 1);
        graph.addEdge("C", "A", 1);
        graph.addEdge("C", "D", 1);
        DfsResult<String> r = graph.dfs();
        assertTrue(r.hasCycle());
        assertTrue(r.isOnCycle("A"));
        assertTrue(r.isOnCycle("C"));
        assertFalse(r.isOnCycle("D"));
        assertEquals(1, r.getBridges().size());
        assertTrue(r.getBridges().getFirst().connects("C", "D"));
    }

    @Test
    void aTreeHasNoCycles() {
        for (String v : new String[]{"A", "B", "C", "D"}) {
            graph.addVertex(v);
        }
        graph.addEdge("A", "B", 1);
        graph.addEdge("B", "C", 1);
        graph.addEdge("B", "D", 1);
        DfsResult<String> r = graph.dfs();
        assertFalse(r.hasCycle());
        assertEquals(3, r.getBridges().size(), "every edge of a tree is a bridge");
    }

    // ------------------------------------------------------------ Dijkstra

    @Test
    void dijkstraMatchesTheHandComputedDistances() {
        setUpCity();
        ShortestPaths<String> r = graph.dijkstra("A");
        assertEquals(0.0, r.getDistance("A"), EPS);
        assertEquals(3.0, r.getDistance("B"), EPS);
        assertEquals(2.0, r.getDistance("C"), EPS);
        assertEquals(8.0, r.getDistance("D"), EPS);
        assertEquals(10.0, r.getDistance("E"), EPS);
        assertEquals(13.0, r.getDistance("F"), EPS);
        assertEquals("ACBDEF", list(r.getPath("F")));
    }

    @Test
    void dijkstraReportsInfiniteDistanceToUnreachableVertex() {
        setUpDisconnected();
        ShortestPaths<String> r = graph.dijkstra("A");
        assertEquals(Double.POSITIVE_INFINITY, r.getDistance("G"));
        assertFalse(r.isReachable("I"));
        assertEquals(0, r.getPath("G").size());
    }

    @Test
    void dijkstraFromAVertexToItselfCostsZero() {
        setUpCity();
        ShortestPaths<String> r = graph.dijkstra("D");
        assertEquals(0.0, r.getDistance("D"), EPS);
        assertEquals("D", list(r.getPath("D")));
    }

    @Test
    void dijkstraUsesTheUpdatedWeightAfterCongestion() {
        setUpCity();
        graph.addEdge("D", "E", 20); // congestion on D-E: the best route to F now goes D-F
        assertEquals(14.0, graph.dijkstra("A").getDistance("F"), EPS);
    }

    // ------------------------------------------------------------ Floyd-Warshall

    @Test
    void floydWarshallMatchesTheHandComputedDistances() {
        setUpCity();
        DistanceMatrix<String> m = graph.floydWarshall();
        assertEquals(6, m.size());
        assertEquals(13.0, m.getDistance("A", "F"), EPS);
        assertEquals(13.0, m.getDistance("F", "A"), EPS);
        assertEquals(7.0, m.getDistance("B", "E"), EPS);
        assertEquals(0.0, m.getDistance("C", "C"), EPS);
        assertEquals("ACBDEF", list(m.getPath("A", "F")));
    }

    @Test
    void floydWarshallMarksDisconnectedPairsAsInfinite() {
        setUpDisconnected();
        DistanceMatrix<String> m = graph.floydWarshall();
        assertEquals(Double.POSITIVE_INFINITY, m.getDistance("A", "H"));
        assertFalse(m.isReachable("I", "A"));
        assertEquals(1.0, m.getDistance("G", "H"), EPS);
        assertEquals(0, m.getPath("A", "G").size());
    }

    @Test
    void floydWarshallAgreesWithDijkstraOnEveryPair() {
        setUpDisconnected();
        assertFloydEqualsDijkstra();
    }

    @Test
    void floydWarshallAgreesWithDijkstraOnARandomGraph() {
        Random random = new Random(2026); // fixed seed: the test is reproducible
        int n = 30;
        for (int i = 0; i < n; i++) {
            graph.addVertex("V" + i);
        }
        for (int k = 0; k < 80; k++) {
            int a = random.nextInt(n);
            int b = random.nextInt(n);
            if (a != b) {
                graph.addEdge("V" + a, "V" + b, 1 + random.nextInt(20));
            }
        }
        assertFloydEqualsDijkstra();
    }

    private void assertFloydEqualsDijkstra() {
        DistanceMatrix<String> m = graph.floydWarshall();
        for (String u : graph.getVertices()) {
            ShortestPaths<String> d = graph.dijkstra(u);
            for (String v : graph.getVertices()) {
                assertEquals(d.getDistance(v), m.getDistance(u, v), EPS, u + " -> " + v);
            }
        }
    }

    // ------------------------------------------------------------ Prim and Kruskal

    @Test
    void primAndKruskalMatchTheHandComputedTree() {
        setUpCity();
        MinimumSpanningTree<String> prim = graph.primMST("A");
        MinimumSpanningTree<String> kruskal = graph.kruskalMST();
        assertEquals(13.0, prim.getTotalWeight(), EPS);
        assertEquals(13.0, kruskal.getTotalWeight(), EPS);
        assertTrue(prim.isSpanningTree());
        assertTrue(kruskal.isSpanningTree());
        assertEquals(5, kruskal.getEdges().size());
        assertTrue(kruskal.containsEdge("B", "C"));
        assertTrue(kruskal.containsEdge("D", "B"));
        assertFalse(kruskal.containsEdge("A", "B"), "A-B closes the cycle A-B-C");
    }

    @Test
    void primAndKruskalHaveTheSameCostWithTiedWeights() {
        // square W-X-Y-Z with both diagonals, every edge weighs 1: many minimum trees, all of cost 3
        String[] v = {"W", "X", "Y", "Z"};
        for (String s : v) {
            graph.addVertex(s);
        }
        for (int i = 0; i < v.length; i++) {
            for (int j = i + 1; j < v.length; j++) {
                graph.addEdge(v[i], v[j], 1);
            }
        }
        assertEquals(3.0, graph.primMST("Z").getTotalWeight(), EPS);
        assertEquals(3.0, graph.kruskalMST().getTotalWeight(), EPS);
        assertEquals(3, graph.kruskalMST().getEdges().size());
    }

    @Test
    void mstOfADisconnectedGraphIsAForest() {
        setUpDisconnected();
        MinimumSpanningTree<String> prim = graph.primMST("A");
        MinimumSpanningTree<String> kruskal = graph.kruskalMST();
        assertEquals(14.0, prim.getTotalWeight(), EPS);
        assertEquals(14.0, kruskal.getTotalWeight(), EPS);
        assertEquals(3, prim.getTreeCount());
        assertEquals(3, kruskal.getTreeCount());
        assertFalse(kruskal.isSpanningTree());
        assertEquals(6, prim.getEdges().size());
    }

    @Test
    void primFromMissingVertexThrows() {
        setUpCity();
        assertThrows(VertexNotFoundException.class, () -> graph.primMST("Z"));
    }

    // ------------------------------------------------------------ more limit cases per algorithm

    @Test
    void bfsFromAnIsolatedVertexOnlyReachesItself() {
        setUpDisconnected();
        BfsResult<String> result = graph.bfs("I");
        assertEquals("I", list(result.getOrder()));
        assertEquals(1, result.getReachableCount());
        assertEquals(-1, result.getDistance("A"));
    }

    @Test
    void dfsCountsAnIsolatedVertexAsItsOwnComponent() {
        setUpDisconnected();
        DfsResult<String> result = graph.dfs();
        assertEquals(3, result.getComponentCount());
        assertFalse(result.areConnected("I", "A"));
        assertFalse(result.isOnCycle("I"));
    }

    @Test
    void dijkstraFromMissingVertexThrows() {
        setUpCity();
        assertThrows(VertexNotFoundException.class, () -> graph.dijkstra("Z"));
    }

    @Test
    void floydWarshallPathRebuildsTheDijkstraRoute() {
        setUpCity();
        assertEquals("ACBDEF", list(graph.floydWarshall().getPath("A", "F")));
        assertEquals("A", list(graph.floydWarshall().getPath("A", "A")));
    }

    @Test
    void mstOfASingleVertexHasNoEdges() {
        graph.addVertex("A");
        MinimumSpanningTree<String> prim = graph.primMST("A");
        MinimumSpanningTree<String> kruskal = graph.kruskalMST();
        assertEquals(0, prim.getEdges().size());
        assertEquals(0, kruskal.getEdges().size());
        assertTrue(prim.isSpanningTree());
        assertEquals(1, kruskal.getTreeCount());
    }
}
