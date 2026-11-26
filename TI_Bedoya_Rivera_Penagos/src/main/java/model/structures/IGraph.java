package model.structures;

/**
 * ADT Graph: an undirected weighted graph G = (V, E) whose vertices are of a generic type T.
 * Every edge {u, v} has a non-negative weight w(u, v). There are no self-loops and no parallel
 * edges: adding an existing edge replaces its weight.
 * <p>Two representations implement this interface: {@link AdjacencyListGraph} (space O(V + E),
 * adjacency lists built on the custom {@link LinkedList}) and {@link AdjacencyMatrixGraph}
 * (space O(V²)). Both share the same algorithms, implemented in {@link Graph}.</p>
 *
 * @param <T> vertex type; it must implement {@code equals} and {@code hashCode} consistently
 */
public interface IGraph<T> {

    /** pre: vertex != null. post: the vertex is in V. @return false if it already existed. */
    boolean addVertex(T vertex);

    /** @return true if the vertex is in V. */
    boolean containsVertex(T vertex);

    /**
     * pre: both vertices exist, source != target, weight is finite and >= 0.
     * post: {source, target} is in E with that weight (replaced if it already existed).
     * @return true if the edge is new
     */
    boolean addEdge(T source, T target, double weight);

    /** pre: both vertices exist. post: {source, target} is not in E. @return true if it existed. */
    boolean removeEdge(T source, T target);

    /** pre: both vertices exist. @return true if {source, target} is in E. */
    boolean hasEdge(T source, T target);

    /** pre: the vertex exists. @return the vertices adjacent to it. */
    LinkedList<T> getAdjacent(T vertex);

    /**
     * pre: both vertices exist.
     * @return w(source, target); 0 if source equals target; {@code Double.POSITIVE_INFINITY} if there is no edge
     */
    double getWeight(T source, T target);

    /** @return every vertex, in insertion order. */
    LinkedList<T> getVertices();

    /** @return every edge once. */
    LinkedList<Edge<T>> getEdges();

    /** @return |V|. */
    int vertexCount();

    /** @return |E|. */
    int edgeCount();

    /** pre: the source exists. @return BFS from the source: visit order and distance in edges. */
    BfsResult<T> bfs(T source);

    /** @return DFS over the whole graph: connected components, cycles and bridges. */
    DfsResult<T> dfs();

    /** pre: the source exists. @return least-cost distances and paths from the source (Dijkstra). */
    ShortestPaths<T> dijkstra(T source);

    /** @return least-cost distances and paths between every pair of vertices (Floyd-Warshall). */
    DistanceMatrix<T> floydWarshall();

    /** pre: the start vertex exists. @return minimum spanning tree (forest if disconnected) built with Prim. */
    MinimumSpanningTree<T> primMST(T start);

    /** @return minimum spanning tree (forest if disconnected) built with Kruskal and Union-Find. */
    MinimumSpanningTree<T> kruskalMST();
}
