package model.structures;

/**
 * Graph represented with adjacency lists. Each vertex has a custom {@link LinkedList} with the arcs
 * that leave it (RT-02), so an undirected edge {u, v} is stored as the arc u-&gt;v in the list of u
 * and the arc v-&gt;u in the list of v.
 * <p>Space: O(V + E). It is the main representation of the city map, because a street grid is a
 * sparse graph (each cell has at most 4 neighbours, so E = O(V)).</p>
 *
 * <p>Complexity of the public operations in this representation (best / average / worst):</p>
 * <ul>
 *   <li>addEdge, removeEdge, getWeight: O(1) / O(deg) / O(V) time, O(1) space.</li>
 *   <li>getAdjacent: O(1) / O(deg) / O(V) time and space.</li>
 *   <li>bfs, dfs: O(V + E) time, O(V) space. dijkstra: O((V + E) log V) time, O(V + E) space.</li>
 *   <li>floydWarshall: Θ(V³) time, Θ(V²) space. primMST and kruskalMST: O(E log V) time, O(V + E) space.</li>
 * </ul>
 *
 * @param <T> vertex type
 */
public class AdjacencyListGraph<T> extends Graph<T> {
    private static final long serialVersionUID = 1L;

    private LinkedList<Arc>[] adjacency = newArray(16);

    /** Creates an empty graph. Time O(1). */
    public AdjacencyListGraph() {
        // vertices are added with addVertex
    }

    @SuppressWarnings("unchecked")
    private static LinkedList<Arc>[] newArray(int capacity) {
        return (LinkedList<Arc>[]) new LinkedList[capacity];
    }

    /** Time O(1) amortized (the array of lists doubles when full). */
    @Override
    protected void onVertexAdded(int index) {
        if (index == adjacency.length) {
            LinkedList<Arc>[] bigger = newArray(adjacency.length * 2);
            System.arraycopy(adjacency, 0, bigger, 0, adjacency.length);
            adjacency = bigger;
        }
        adjacency[index] = new LinkedList<>();
    }

    /** Time O(deg(u) + deg(v)): it searches for an existing arc before adding a new one. */
    @Override
    protected boolean putEdge(int u, int v, double w) {
        Arc forward = find(u, v);
        if (forward != null) {
            forward.weight = w;
            find(v, u).weight = w;
            return false;
        }
        adjacency[u].addLast(new Arc(v, w));
        adjacency[v].addLast(new Arc(u, w));
        return true;
    }

    /** Time O(deg(u) + deg(v)). */
    @Override
    protected boolean deleteEdge(int u, int v) {
        Arc forward = find(u, v);
        if (forward == null) {
            return false;
        }
        adjacency[u].remove(forward); // Arc does not override equals: it removes this exact object
        adjacency[v].remove(find(v, u));
        return true;
    }

    /** Time O(deg(u)). */
    @Override
    protected double weightAt(int u, int v) {
        Arc a = find(u, v);
        return a == null ? Double.POSITIVE_INFINITY : a.weight;
    }

    /** Time O(1): it returns the stored list itself. */
    @Override
    protected LinkedList<Arc> arcsFrom(int u) {
        return adjacency[u];
    }

    private Arc find(int u, int v) {
        for (Arc a : adjacency[u]) {
            if (a.target == v) {
                return a;
            }
        }
        return null;
    }
}
