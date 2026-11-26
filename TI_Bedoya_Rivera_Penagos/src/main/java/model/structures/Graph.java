package model.structures;

import exceptions.VertexNotFoundException;

import java.io.Serializable;
import java.util.Iterator;
import java.util.Objects;

/**
 * Base of the two graph representations. It keeps the vertex index (vertex &harr; number 0..V-1)
 * and implements the six algorithms once, on top of four primitive operations that each
 * representation provides: set, unset and read an edge, and list the arcs that leave a vertex.
 * <p>Because the algorithms only use {@link #arcsFrom(int)} to visit neighbours, their cost depends
 * on the representation: listing the arcs of a vertex is O(deg(v)) with adjacency lists and O(V)
 * with the matrix. So BFS and DFS cost O(V + E) on lists and O(V²) on the matrix.</p>
 *
 * @param <T> vertex type
 */
public abstract class Graph<T> implements IGraph<T>, Serializable {
    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_CAPACITY = 16;

    /** Arc u -&gt; target with its weight. An undirected edge is stored as two arcs. */
    protected static final class Arc implements Serializable {
        private static final long serialVersionUID = 1L;
        final int target;
        double weight;

        Arc(int target, double weight) {
            this.target = target;
            this.weight = weight;
        }
    }

    private final HashTable<T, Integer> indexOf = new HashTable<>();
    private Object[] vertices = new Object[DEFAULT_CAPACITY];
    private int vertexCount;
    private int edgeCount;

    // ------------------------------------------------------------ primitives of each representation

    /** Makes room for a vertex with the given index (capacity grows by doubling). */
    protected abstract void onVertexAdded(int index);

    /** Sets the arcs u-&gt;v and v-&gt;u with weight w. @return true if the edge is new. */
    protected abstract boolean putEdge(int u, int v, double w);

    /** Deletes the arcs u-&gt;v and v-&gt;u. @return true if the edge existed. */
    protected abstract boolean deleteEdge(int u, int v);

    /** @return weight of the edge {u, v}, or POSITIVE_INFINITY if there is none (u != v). */
    protected abstract double weightAt(int u, int v);

    /** @return the arcs that leave u. */
    protected abstract LinkedList<Arc> arcsFrom(int u);

    // ------------------------------------------------------------ vertices

    /**
     * Adds a vertex.
     * <p>Time: O(1) average (hash index) in the list representation; in the matrix representation
     * O(1) amortized, O(V²) when the matrix doubles its capacity. Space O(1) amortized.</p>
     *
     * @return false if the vertex already existed (the graph does not change)
     * @throws NullPointerException if vertex is null
     */
    @Override
    public boolean addVertex(T vertex) {
        Objects.requireNonNull(vertex, "The vertex cannot be null");
        if (indexOf.containsKey(vertex)) {
            return false;
        }
        if (vertexCount == vertices.length) {
            Object[] bigger = new Object[vertices.length * 2];
            System.arraycopy(vertices, 0, bigger, 0, vertexCount);
            vertices = bigger;
        }
        vertices[vertexCount] = vertex;
        indexOf.put(vertex, vertexCount);
        onVertexAdded(vertexCount);
        vertexCount++;
        return true;
    }

    /** Time O(1) average. */
    @Override
    public boolean containsVertex(T vertex) {
        return vertex != null && indexOf.containsKey(vertex);
    }

    @Override
    public int vertexCount() {
        return vertexCount;
    }

    @Override
    public int edgeCount() {
        return edgeCount;
    }

    /** Time O(V). */
    @Override
    public LinkedList<T> getVertices() {
        LinkedList<T> result = new LinkedList<>();
        for (int i = 0; i < vertexCount; i++) {
            result.addLast(vertexAt(i));
        }
        return result;
    }

    // ------------------------------------------------------------ edges

    /**
     * Adds the undirected edge {source, target}, or replaces its weight if it already exists.
     * <p>Time: O(1) on the matrix; O(deg(source) + deg(target)) on the lists, because it first looks
     * for an existing arc to avoid parallel edges. Space O(1).</p>
     *
     * @return true if the edge is new
     * @throws VertexNotFoundException  if a vertex does not exist
     * @throws IllegalArgumentException if source equals target, or the weight is negative, NaN or infinite
     */
    @Override
    public boolean addEdge(T source, T target, double weight) {
        int u = requireIndex(source);
        int v = requireIndex(target);
        if (u == v) {
            throw new IllegalArgumentException("Self-loops are not allowed: " + source);
        }
        if (Double.isNaN(weight) || Double.isInfinite(weight) || weight < 0) {
            throw new IllegalArgumentException("The weight must be finite and non-negative: " + weight);
        }
        boolean added = putEdge(u, v, weight);
        if (added) {
            edgeCount++;
        }
        return added;
    }

    /**
     * Removes the undirected edge {source, target} (for example, a blocked road).
     * <p>Time: O(1) on the matrix; O(deg(source) + deg(target)) on the lists. Space O(1).</p>
     *
     * @return true if the edge existed
     * @throws VertexNotFoundException if a vertex does not exist
     */
    @Override
    public boolean removeEdge(T source, T target) {
        int u = requireIndex(source);
        int v = requireIndex(target);
        if (u == v) {
            return false;
        }
        boolean removed = deleteEdge(u, v);
        if (removed) {
            edgeCount--;
        }
        return removed;
    }

    @Override
    public boolean hasEdge(T source, T target) {
        int u = requireIndex(source);
        int v = requireIndex(target);
        return u != v && weightAt(u, v) != Double.POSITIVE_INFINITY;
    }

    /** Time: O(1) on the matrix, O(deg(source)) on the lists. */
    @Override
    public double getWeight(T source, T target) {
        int u = requireIndex(source);
        int v = requireIndex(target);
        return u == v ? 0.0 : weightAt(u, v);
    }

    /** Time: O(deg(v)) on the lists, O(V) on the matrix. */
    @Override
    public LinkedList<T> getAdjacent(T vertex) {
        int u = requireIndex(vertex);
        LinkedList<T> result = new LinkedList<>();
        for (Arc a : arcsFrom(u)) {
            result.addLast(vertexAt(a.target));
        }
        return result;
    }

    /** Every edge once (the arc u-&gt;v with u &lt; v). Time: O(V + E) on the lists, O(V²) on the matrix. */
    @Override
    public LinkedList<Edge<T>> getEdges() {
        LinkedList<Edge<T>> result = new LinkedList<>();
        for (int u = 0; u < vertexCount; u++) {
            for (Arc a : arcsFrom(u)) {
                if (u < a.target) {
                    result.addLast(new Edge<>(vertexAt(u), vertexAt(a.target), a.weight));
                }
            }
        }
        return result;
    }

    // ------------------------------------------------------------ BFS

    /**
     * Breadth-first search from the source. It gives the visit order and, for each vertex, the
     * minimum number of edges from the source (unweighted distance).
     * <p>Time: every reachable vertex is enqueued and dequeued once, and its arcs are listed once.
     * Best Θ(V) (isolated source: only the initialisation of the arrays); average and worst O(V + E)
     * on the lists and O(V²) on the matrix. Space O(V) (queue, distances and parents).</p>
     *
     * @throws VertexNotFoundException if the source does not exist
     */
    @Override
    public BfsResult<T> bfs(T source) {
        int s = requireIndex(source);
        int n = vertexCount;
        int[] distance = new int[n];
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            distance[i] = -1;
            parent[i] = -1;
        }
        LinkedList<T> order = new LinkedList<>();
        Queue<Integer> pending = new Queue<>();
        distance[s] = 0;
        pending.enqueue(s);
        while (!pending.isEmpty()) {
            int u = pending.dequeue();
            order.addLast(vertexAt(u));
            for (Arc a : arcsFrom(u)) {
                if (distance[a.target] == -1) {
                    distance[a.target] = distance[u] + 1;
                    parent[a.target] = u;
                    pending.enqueue(a.target);
                }
            }
        }
        return new BfsResult<>(this, source, order, distance, parent);
    }

    // ------------------------------------------------------------ DFS

    /** Frame of the iterative DFS: the vertex, its parent and the iterator over its arcs. */
    private static final class Frame {
        final int vertex;
        final int parent;
        final Iterator<Arc> arcs;
        boolean parentSkipped;

        Frame(int vertex, int parent, Iterator<Arc> arcs) {
            this.vertex = vertex;
            this.parent = parent;
            this.arcs = arcs;
        }
    }

    /**
     * Depth-first search over the whole graph (restarting from every unvisited vertex). It finds the
     * connected components, the bridges and the vertices that lie on a cycle, using discovery times
     * and low-links (Tarjan). It is iterative, with the custom {@link Stack}, so large maps do not
     * overflow the call stack.
     * <p>Time: every vertex is pushed and popped once and every arc is read once: O(V + E) on the
     * lists and O(V²) on the matrix in every case. Space O(V) (stack, discovery and low arrays).</p>
     */
    @Override
    public DfsResult<T> dfs() {
        int n = vertexCount;
        int[] discovery = new int[n]; // 0 = not visited
        int[] low = new int[n];
        int[] parent = new int[n];
        int[] component = new int[n];
        boolean[] bridgeToParent = new boolean[n];
        int time = 0;
        int components = 0;
        LinkedList<T> order = new LinkedList<>();
        LinkedList<LinkedList<T>> componentList = new LinkedList<>();

        for (int s = 0; s < n; s++) {
            if (discovery[s] != 0) {
                continue;
            }
            LinkedList<T> members = new LinkedList<>();
            Stack<Frame> stack = new Stack<>();
            discovery[s] = low[s] = ++time;
            parent[s] = -1;
            component[s] = components;
            members.addLast(vertexAt(s));
            order.addLast(vertexAt(s));
            stack.push(new Frame(s, -1, arcsFrom(s).iterator()));
            while (!stack.isEmpty()) {
                Frame f = stack.peek();
                if (f.arcs.hasNext()) {
                    int w = f.arcs.next().target;
                    if (w == f.parent && !f.parentSkipped) {
                        f.parentSkipped = true; // the tree edge back to the parent is not a cycle
                    } else if (discovery[w] == 0) {
                        discovery[w] = low[w] = ++time;
                        parent[w] = f.vertex;
                        component[w] = components;
                        members.addLast(vertexAt(w));
                        order.addLast(vertexAt(w));
                        stack.push(new Frame(w, f.vertex, arcsFrom(w).iterator()));
                    } else {
                        low[f.vertex] = Math.min(low[f.vertex], discovery[w]); // back edge
                    }
                } else {
                    stack.pop();
                    if (f.parent >= 0) {
                        low[f.parent] = Math.min(low[f.parent], low[f.vertex]);
                        if (low[f.vertex] > discovery[f.parent]) {
                            bridgeToParent[f.vertex] = true;
                        }
                    }
                }
            }
            componentList.addLast(members);
            components++;
        }

        // a vertex lies on a cycle if and only if it touches an edge that is not a bridge
        boolean[] onCycle = new boolean[n];
        LinkedList<Edge<T>> bridges = new LinkedList<>();
        for (int u = 0; u < n; u++) {
            for (Arc a : arcsFrom(u)) {
                int v = a.target;
                if (u < v) {
                    boolean bridge = (parent[v] == u && bridgeToParent[v]) || (parent[u] == v && bridgeToParent[u]);
                    if (bridge) {
                        bridges.addLast(new Edge<>(vertexAt(u), vertexAt(v), a.weight));
                    } else {
                        onCycle[u] = true;
                        onCycle[v] = true;
                    }
                }
            }
        }
        return new DfsResult<>(this, order, componentList, component, onCycle, bridges);
    }

    // ------------------------------------------------------------ Dijkstra

    /** Entry of the min-heap used by Dijkstra and Prim. */
    private static final class HeapEntry {
        final int vertex;
        final int from;
        final double key;

        HeapEntry(int vertex, int from, double key) {
            this.vertex = vertex;
            this.from = from;
            this.key = key;
        }
    }

    /**
     * Dijkstra from the source, reusing the custom {@link PriorityQueue} as a min-heap of vertices
     * by tentative distance (the comparator is inverted, so the smallest distance is the "maximum").
     * It uses lazy deletion: an improved distance inserts a new entry and stale entries are skipped.
     * <p>Time: each arc can insert one entry, so the heap holds at most E entries and every insert or
     * extract costs O(log E) = O(log V). Best Θ(V) (isolated source: only the initialisation of the
     * arrays); average and worst O((V + E) log V) on the lists and O(V² + E log V) on the matrix. Space O(V + E) (heap and arrays).</p>
     *
     * @throws VertexNotFoundException if the source does not exist
     */
    @Override
    public ShortestPaths<T> dijkstra(T source) {
        int s = requireIndex(source);
        int n = vertexCount;
        double[] distance = new double[n];
        int[] previous = new int[n];
        boolean[] done = new boolean[n];
        for (int i = 0; i < n; i++) {
            distance[i] = Double.POSITIVE_INFINITY;
            previous[i] = -1;
        }
        distance[s] = 0.0;
        PriorityQueue<HeapEntry> heap = new PriorityQueue<>((a, b) -> Double.compare(b.key, a.key));
        heap.insert(new HeapEntry(s, -1, 0.0));
        while (!heap.isEmpty()) {
            HeapEntry e = heap.extractMax();
            int u = e.vertex;
            if (done[u]) {
                continue; // stale entry
            }
            done[u] = true;
            for (Arc a : arcsFrom(u)) {
                double candidate = distance[u] + a.weight;
                if (candidate < distance[a.target]) {
                    distance[a.target] = candidate;
                    previous[a.target] = u;
                    heap.insert(new HeapEntry(a.target, u, candidate));
                }
            }
        }
        return new ShortestPaths<>(this, source, distance, previous);
    }

    // ------------------------------------------------------------ Floyd-Warshall

    /**
     * Floyd-Warshall: least-cost distance between every pair of vertices, with a "next vertex"
     * matrix to rebuild paths. For each intermediate k it tries to improve every pair (i, j).
     * <p>Time: Θ(V³) in every case (three nested loops of V), plus O(V + E) or O(V²) to load the
     * edges. Space Θ(V²) (distance and next matrices).</p>
     */
    @Override
    public DistanceMatrix<T> floydWarshall() {
        int n = vertexCount;
        double[][] distance = new double[n][n];
        int[][] next = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                distance[i][j] = i == j ? 0.0 : Double.POSITIVE_INFINITY;
                next[i][j] = i == j ? i : -1;
            }
            for (Arc a : arcsFrom(i)) {
                distance[i][a.target] = a.weight;
                next[i][a.target] = a.target;
            }
        }
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < n; i++) {
                if (distance[i][k] == Double.POSITIVE_INFINITY) {
                    continue;
                }
                for (int j = 0; j < n; j++) {
                    double through = distance[i][k] + distance[k][j];
                    if (through < distance[i][j]) {
                        distance[i][j] = through;
                        next[i][j] = next[i][k];
                    }
                }
            }
        }
        return new DistanceMatrix<>(this, distance, next);
    }

    // ------------------------------------------------------------ Prim

    /**
     * Prim from the start vertex, reusing the custom {@link PriorityQueue} as a min-heap of
     * candidate edges by weight (lazy version). If the graph is disconnected it continues from the
     * next unvisited vertex, so the result is a minimum spanning forest (one tree per component).
     * <p>Time: every arc enters the heap at most once: O(E log E) = O(E log V) on the lists, plus
     * O(V²) to list the arcs on the matrix. Best O(V) (no edges). Space O(V + E).</p>
     *
     * @throws VertexNotFoundException if the start vertex does not exist
     */
    @Override
    public MinimumSpanningTree<T> primMST(T start) {
        int first = requireIndex(start);
        int n = vertexCount;
        boolean[] inTree = new boolean[n];
        LinkedList<Edge<T>> edges = new LinkedList<>();
        double total = 0.0;
        int trees = 0;
        PriorityQueue<HeapEntry> heap = new PriorityQueue<>((a, b) -> Double.compare(b.key, a.key));
        // the first tree grows from the start vertex; then one more tree per unvisited component
        for (int step = -1; step < n; step++) {
            int root = step == -1 ? first : step;
            if (inTree[root]) {
                continue;
            }
            trees++;
            inTree[root] = true;
            for (Arc a : arcsFrom(root)) {
                heap.insert(new HeapEntry(a.target, root, a.weight));
            }
            while (!heap.isEmpty()) {
                HeapEntry e = heap.extractMax();
                if (inTree[e.vertex]) {
                    continue;
                }
                inTree[e.vertex] = true;
                edges.addLast(new Edge<>(vertexAt(e.from), vertexAt(e.vertex), e.key));
                total += e.key;
                for (Arc a : arcsFrom(e.vertex)) {
                    if (!inTree[a.target]) {
                        heap.insert(new HeapEntry(a.target, e.vertex, a.weight));
                    }
                }
            }
        }
        return new MinimumSpanningTree<>(edges, total, trees, n);
    }

    // ------------------------------------------------------------ Kruskal

    /**
     * Kruskal: takes the edges from lightest to heaviest (min-heap built on the custom
     * {@link PriorityQueue}) and keeps those that join two different sets of the {@link UnionFind}.
     * On a disconnected graph the result is a minimum spanning forest.
     * <p>Time: O(E log E) to order the edges with the heap, plus O(E α(V)) for the Union-Find
     * operations, so O(E log E) = O(E log V); O(V²) to list the edges on the matrix. Best O(V) (no
     * edges). Space O(V + E).</p>
     */
    @Override
    public MinimumSpanningTree<T> kruskalMST() {
        int n = vertexCount;
        PriorityQueue<HeapEntry> heap = new PriorityQueue<>((a, b) -> Double.compare(b.key, a.key));
        for (int u = 0; u < n; u++) {
            for (Arc a : arcsFrom(u)) {
                if (u < a.target) {
                    heap.insert(new HeapEntry(a.target, u, a.weight));
                }
            }
        }
        UnionFind sets = new UnionFind(n);
        LinkedList<Edge<T>> edges = new LinkedList<>();
        double total = 0.0;
        while (!heap.isEmpty() && edges.size() < n - 1) {
            HeapEntry e = heap.extractMax();
            if (sets.union(e.from, e.vertex)) {
                edges.addLast(new Edge<>(vertexAt(e.from), vertexAt(e.vertex), e.key));
                total += e.key;
            }
        }
        return new MinimumSpanningTree<>(edges, total, sets.count(), n);
    }

    // ------------------------------------------------------------ index helpers

    /** @return index of the vertex, or -1 if it does not exist. Time O(1) average. */
    int indexOfVertex(T vertex) {
        if (vertex == null) {
            return -1;
        }
        Integer index = indexOf.get(vertex);
        return index == null ? -1 : index;
    }

    /** @return index of the vertex. @throws VertexNotFoundException if it does not exist */
    int requireIndex(T vertex) {
        int index = indexOfVertex(vertex);
        if (index < 0) {
            throw new VertexNotFoundException("The vertex does not exist: " + vertex);
        }
        return index;
    }

    @SuppressWarnings("unchecked")
    T vertexAt(int index) {
        return (T) vertices[index];
    }
}
