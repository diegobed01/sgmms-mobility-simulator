package model.structures;

import java.io.Serializable;

/**
 * Result of a breadth-first search: visit order and, for each vertex, the minimum number of edges
 * from the source. It is a snapshot: vertices added to the graph later count as unreachable.
 *
 * @param <T> vertex type
 */
public class BfsResult<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Graph<T> graph;
    private final T source;
    private final LinkedList<T> order;
    private final int[] distance;
    private final int[] parent;

    BfsResult(Graph<T> graph, T source, LinkedList<T> order, int[] distance, int[] parent) {
        this.graph = graph;
        this.source = source;
        this.order = order;
        this.distance = distance;
        this.parent = parent;
    }

    public T getSource() {
        return source;
    }

    /** @return the reachable vertices in the order BFS visited them. Time O(1). */
    public LinkedList<T> getOrder() {
        return order;
    }

    /**
     * @return number of edges of the shortest (unweighted) path from the source, or -1 if unreachable.
     * <p>Time: best O(1), average O(1) (hash lookup in the index of the graph and one array access); worst O(V) if every vertex fell in the same bucket of the hash table. Space O(1).</p>
     * @throws exceptions.VertexNotFoundException if the vertex does not exist
     */
    public int getDistance(T vertex) {
        int i = graph.requireIndex(vertex);
        return i < distance.length ? distance[i] : -1;
    }

    /** @return true if the vertex can be reached from the source. Time O(1) average. */
    public boolean isReachable(T vertex) {
        return getDistance(vertex) >= 0;
    }

    /** @return number of reachable vertices, the source included. Time O(1). */
    public int getReachableCount() {
        return order.size();
    }

    /** @return true if every vertex of the graph was reached. Time O(1). */
    public boolean reachedAll() {
        return order.size() == graph.vertexCount();
    }

    /** @return the vertices that cannot be reached from the source. Time O(V). */
    public LinkedList<T> getUnreachable() {
        LinkedList<T> result = new LinkedList<>();
        int n = graph.vertexCount();
        for (int i = 0; i < n; i++) {
            if (i >= distance.length || distance[i] < 0) {
                result.addLast(graph.vertexAt(i));
            }
        }
        return result;
    }

    /**
     * @return the path with fewest edges from the source to the vertex (both included), or an empty
     * list if it is unreachable.
     * <p>Time: best O(1) (unreachable vertex or the source itself), average O(L) with L the length of the
     * path (it follows the parents back to the source), worst O(V) when the path visits every vertex.
     * Space O(L) for the returned list.</p>
     */
    public LinkedList<T> getPathTo(T vertex) {
        LinkedList<T> path = new LinkedList<>();
        int i = graph.requireIndex(vertex);
        if (i >= distance.length || distance[i] < 0) {
            return path;
        }
        for (int v = i; v != -1; v = parent[v]) {
            path.addFirst(graph.vertexAt(v));
        }
        return path;
    }
}
