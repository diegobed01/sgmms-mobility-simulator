package model.structures;

/**
 * Graph represented with an adjacency matrix: {@code weights[u][v]} is the weight of the edge
 * {u, v}, or POSITIVE_INFINITY if there is none. Because the graph is undirected the matrix is
 * symmetric.
 * <p>Space: O(V²), even if the graph has few edges. It reads or changes an edge in O(1), which is
 * the access pattern of Floyd-Warshall, but listing the neighbours of a vertex costs O(V).</p>
 *
 * <p>Complexity of the public operations in this representation (best / average / worst):</p>
 * <ul>
 *   <li>addEdge, removeEdge, getWeight, hasEdge: O(1) time and space in every case.</li>
 *   <li>getAdjacent: Θ(V) time (scans a row), O(deg) space.</li>
 *   <li>bfs, dfs: Θ(V²) time, O(V) space. dijkstra: O(V² + E log V) time, O(V + E) space.</li>
 *   <li>floydWarshall: Θ(V³) time, Θ(V²) space. primMST and kruskalMST: O(V² + E log V) time.</li>
 * </ul>
 *
 * @param <T> vertex type
 */
public class AdjacencyMatrixGraph<T> extends Graph<T> {
    private static final long serialVersionUID = 1L;

    private double[][] weights = newMatrix(16);

    /** Creates an empty graph. Time O(1) (initial 16 x 16 matrix). */
    public AdjacencyMatrixGraph() {
        // vertices are added with addVertex
    }

    private static double[][] newMatrix(int capacity) {
        double[][] matrix = new double[capacity][capacity];
        for (int i = 0; i < capacity; i++) {
            for (int j = 0; j < capacity; j++) {
                matrix[i][j] = Double.POSITIVE_INFINITY;
            }
        }
        return matrix;
    }

    /**
     * Makes room for the new vertex. When the capacity is exhausted the matrix doubles and is copied.
     * Time O(1) amortized per vertex over the copies, O(V²) for the call that grows the matrix.
     */
    @Override
    protected void onVertexAdded(int index) {
        if (index == weights.length) {
            double[][] bigger = newMatrix(weights.length * 2);
            for (int i = 0; i < weights.length; i++) {
                System.arraycopy(weights[i], 0, bigger[i], 0, weights.length);
            }
            weights = bigger;
        }
    }

    /** Time O(1). */
    @Override
    protected boolean putEdge(int u, int v, double w) {
        boolean isNew = weights[u][v] == Double.POSITIVE_INFINITY;
        weights[u][v] = w;
        weights[v][u] = w;
        return isNew;
    }

    /** Time O(1). */
    @Override
    protected boolean deleteEdge(int u, int v) {
        if (weights[u][v] == Double.POSITIVE_INFINITY) {
            return false;
        }
        weights[u][v] = Double.POSITIVE_INFINITY;
        weights[v][u] = Double.POSITIVE_INFINITY;
        return true;
    }

    /** Time O(1). */
    @Override
    protected double weightAt(int u, int v) {
        return weights[u][v];
    }

    /** Time O(V): it scans the whole row of u. Space O(deg(u)) for the returned list. */
    @Override
    protected LinkedList<Arc> arcsFrom(int u) {
        LinkedList<Arc> arcs = new LinkedList<>();
        int n = vertexCount();
        for (int v = 0; v < n; v++) {
            if (weights[u][v] != Double.POSITIVE_INFINITY) {
                arcs.addLast(new Arc(v, weights[u][v]));
            }
        }
        return arcs;
    }
}
