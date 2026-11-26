package model.structures;

import java.io.Serializable;

/**
 * Result of Floyd-Warshall: least-cost distance between every pair of vertices, answered in O(1)
 * per query, plus the "next vertex" matrix to rebuild paths. It is a snapshot: after the topology
 * changes (a blocked or unblocked road) it must be computed again.
 *
 * @param <T> vertex type
 */
public class DistanceMatrix<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Graph<T> graph;
    private final double[][] distance;
    private final int[][] next;

    DistanceMatrix(Graph<T> graph, double[][] distance, int[][] next) {
        this.graph = graph;
        this.distance = distance;
        this.next = next;
    }

    /** @return number of vertices covered by the matrix. Time O(1). */
    public int size() {
        return distance.length;
    }

    /**
     * @return least cost between the two vertices: 0 for the same vertex and POSITIVE_INFINITY if
     * there is no path.
     * <p>Time: best O(1), average O(1) (two hash lookups and one matrix access); worst O(V) if the
     * vertices collide in one bucket of the hash table. Space O(1).</p>
     * @throws exceptions.VertexNotFoundException if a vertex does not exist
     */
    public double getDistance(T from, T to) {
        int i = graph.requireIndex(from);
        int j = graph.requireIndex(to);
        if (i >= distance.length || j >= distance.length) {
            return i == j ? 0.0 : Double.POSITIVE_INFINITY;
        }
        return distance[i][j];
    }

    /** @return true if there is a path between the two vertices. Time O(1) average. */
    public boolean isReachable(T from, T to) {
        return getDistance(from, to) != Double.POSITIVE_INFINITY;
    }

    /**
     * @return least-cost path between the two vertices, both included, or an empty list if there is
     * none.
     * <p>Time: best O(1) (no path, or the same vertex), average O(L) with L the length of the path
     * (it follows the "next" matrix), worst O(V). Space O(L) for the returned list.</p>
     */
    public LinkedList<T> getPath(T from, T to) {
        LinkedList<T> path = new LinkedList<>();
        int i = graph.requireIndex(from);
        int j = graph.requireIndex(to);
        if (i >= next.length || j >= next.length || next[i][j] == -1) {
            return path;
        }
        path.addLast(graph.vertexAt(i));
        while (i != j) {
            i = next[i][j];
            path.addLast(graph.vertexAt(i));
        }
        return path;
    }
}
