package model.structures;

import java.io.Serializable;

/**
 * Result of Dijkstra from one source: least-cost distance and path to every vertex.
 * An unreachable vertex has distance {@code Double.POSITIVE_INFINITY} and an empty path.
 *
 * @param <T> vertex type
 */
public class ShortestPaths<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Graph<T> graph;
    private final T source;
    private final double[] distance;
    private final int[] previous;

    ShortestPaths(Graph<T> graph, T source, double[] distance, int[] previous) {
        this.graph = graph;
        this.source = source;
        this.distance = distance;
        this.previous = previous;
    }

    public T getSource() {
        return source;
    }

    /**
     * @return least cost from the source to the vertex, or POSITIVE_INFINITY if unreachable.
     * Time O(1) average.
     * @throws exceptions.VertexNotFoundException if the vertex does not exist
     */
    public double getDistance(T vertex) {
        int i = graph.requireIndex(vertex);
        return i < distance.length ? distance[i] : Double.POSITIVE_INFINITY;
    }

    /** @return true if the vertex can be reached from the source. Time O(1) average. */
    public boolean isReachable(T vertex) {
        return getDistance(vertex) != Double.POSITIVE_INFINITY;
    }

    /**
     * @return least-cost path from the source to the vertex, both included; only the source if they
     * are the same vertex; an empty list if unreachable. Time O(length of the path).
     */
    public LinkedList<T> getPath(T vertex) {
        LinkedList<T> path = new LinkedList<>();
        int i = graph.requireIndex(vertex);
        if (i >= distance.length || distance[i] == Double.POSITIVE_INFINITY) {
            return path;
        }
        for (int v = i; v != -1; v = previous[v]) {
            path.addFirst(graph.vertexAt(v));
        }
        return path;
    }
}
