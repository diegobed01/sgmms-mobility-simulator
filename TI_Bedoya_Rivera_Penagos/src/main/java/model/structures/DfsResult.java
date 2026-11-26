package model.structures;

import java.io.Serializable;

/**
 * Result of a depth-first search over the whole graph: connected components, the vertices that lie
 * on at least one cycle and the bridges (edges whose removal disconnects the graph). It is a
 * snapshot of the graph at the moment of the search.
 *
 * @param <T> vertex type
 */
public class DfsResult<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Graph<T> graph;
    private final LinkedList<T> order;
    private final LinkedList<LinkedList<T>> components;
    private final int[] componentOf;
    private final boolean[] onCycle;
    private final LinkedList<Edge<T>> bridges;

    DfsResult(Graph<T> graph, LinkedList<T> order, LinkedList<LinkedList<T>> components,
              int[] componentOf, boolean[] onCycle, LinkedList<Edge<T>> bridges) {
        this.graph = graph;
        this.order = order;
        this.components = components;
        this.componentOf = componentOf;
        this.onCycle = onCycle;
        this.bridges = bridges;
    }

    /** @return every vertex in DFS discovery order. Time O(1). */
    public LinkedList<T> getOrder() {
        return order;
    }

    /** @return the connected components, each one as a list of vertices. Time O(1). */
    public LinkedList<LinkedList<T>> getComponents() {
        return components;
    }

    /** @return number of connected components. Time O(1). */
    public int getComponentCount() {
        return components.size();
    }

    /** @return true if the graph has a single component (or no vertices). Time O(1). */
    public boolean isConnected() {
        return components.size() <= 1;
    }

    /**
     * @return number (0..k-1) of the component that contains the vertex.
     * <p>Time: best O(1), average O(1) (hash lookup in the index of the graph and one array access); worst O(V) if every vertex fell in the same bucket of the hash table. Space O(1).</p>
     * @throws exceptions.VertexNotFoundException if the vertex does not exist
     * @throws IllegalStateException if the vertex was added after the search
     */
    public int componentOf(T vertex) {
        int i = graph.requireIndex(vertex);
        if (i >= componentOf.length) {
            throw new IllegalStateException("The vertex was added after the search: " + vertex);
        }
        return componentOf[i];
    }

    /** @return true if both vertices are in the same component. Time O(1) average. */
    public boolean areConnected(T a, T b) {
        return componentOf(a) == componentOf(b);
    }

    /**
     * @return true if the graph has at least one cycle.
     * <p>Time: best O(1) (the first vertex lies on a cycle), average and worst O(V) (it scans the
     * cycle flags until it finds one; a forest scans them all). Space O(1).</p>
     */
    public boolean hasCycle() {
        for (boolean b : onCycle) {
            if (b) {
                return true;
            }
        }
        return false;
    }

    /** @return true if the vertex lies on at least one cycle. Time O(1) average. */
    public boolean isOnCycle(T vertex) {
        int i = graph.requireIndex(vertex);
        return i < onCycle.length && onCycle[i];
    }

    /** @return the vertices that lie on at least one cycle. Time O(V). */
    public LinkedList<T> getCycleVertices() {
        LinkedList<T> result = new LinkedList<>();
        for (int i = 0; i < onCycle.length; i++) {
            if (onCycle[i]) {
                result.addLast(graph.vertexAt(i));
            }
        }
        return result;
    }

    /** @return the bridges: edges that do not lie on any cycle. Time O(1). */
    public LinkedList<Edge<T>> getBridges() {
        return bridges;
    }
}
