Diego Bedoya - A00416492  
Martin Rivera - A00XXXXXX  
Juan David Penagos - A00XXXXXX

# Abstract Data Types — Graph and Union-Find (CyED I, Delivery 2)

Both structures are generic where it makes sense, our own (no `java.util` collections) and live in the package `model.structures`. They follow the same format as the ADTs of Delivery 1 (`TADs.md`).

**How to read each ADT:**

- **Abstract object:** what the structure represents.
- **Data type:** what kind of collection it is, the type of its elements and how it is represented internally.
- **Invariant:** a condition that always holds, before and after every operation.
- **Operation type:**
  - **Constructor:** creates the structure.
  - **Modifier:** adds an element or changes a value.
  - **Destructor:** removes one or more elements.
  - **Analyzer:** queries the structure without changing it. The six graph algorithms are analyzers: they return a result object and leave the graph as it was.
- **Precondition:** what must hold *before* calling the operation. If it does not hold, the indicated exception is thrown and the structure does not change. "None" means the operation is valid in any state.
- **Postcondition:** what is guaranteed *after* it runs.

---

# ADT: Graph

**Abstract object:**  
An undirected weighted graph G = (V, E). Every vertex is a value of a generic type `T` (in the SGMMS, a `Position` of the map); every edge {u, v} joins two different vertices and has a non-negative cost w(u, v) (in the SGMMS, base distance × congestion factor of a road).

```
        4
   A ------- B
   |  \2   1/ |
   |    C     | 5
   |    | 8   |
   |    D ----+
```

**Data type:**  
A pair G = (V, E) where:

- V = {v₀, v₁, ..., vₙ₋₁}, n ≥ 0, is a set of distinct vertices of type `T`, kept in insertion order (vᵢ has index i);
- E ⊆ { {u, v} | u, v ∈ V, u ≠ v } is a set of unordered pairs, each with a weight w(u, v) ∈ ℝ, 0 ≤ w < ∞.

It is mutable and has two representations behind the interface `IGraph<T>`:

- `AdjacencyListGraph<T>`: an array of our `LinkedList<Arc>`, one list per vertex; the edge {u, v} is stored as the arc u→v in the list of u and v→u in the list of v. Space O(V + E).
- `AdjacencyMatrixGraph<T>`: a matrix `double[][]` where cell (u, v) holds w(u, v), or +∞ when there is no edge. Space Θ(V²).

In both, a `HashTable<T, Integer>` maps each vertex to its index and an array keeps the vertex of each index.

**Invariant:**

1. No vertex is repeated and no vertex is `null`.
2. There are no self-loops ({v, v} ∉ E) and no parallel edges (at most one edge per pair).
3. Every weight is finite and non-negative.
4. Symmetry: w(u, v) = w(v, u). In the lists, the arc u→v exists if and only if v→u exists, with the same weight; in the matrix, cell (u, v) = cell (v, u), and cell (v, v) is never an edge.
5. `vertexCount()` = |V| and `edgeCount()` = |E|.
6. The index table and the array of vertices agree: `indexOf(vᵢ) = i` for every vertex.

## Operations

| Operation | Type | Input | Output | Precondition | Postcondition | Description |
|---|---|---|---|---|---|---|
| Graph() | Constructor | none | IGraph\<T\> | None | V = ∅, E = ∅ | Creates an empty graph (`new AdjacencyListGraph<>()` or `new AdjacencyMatrixGraph<>()`) |
| addVertex(v) | Modifier | T v | boolean | v ≠ null; otherwise `NullPointerException` | If v ∉ V: V' = V ∪ {v}, v gets index n, returns true. If v ∈ V: G does not change, returns false | Adds a vertex |
| addEdge(u, v, w) | Modifier | T u, T v, double w | boolean | u, v ∈ V (otherwise `VertexNotFoundException`); u ≠ v, w finite and ≥ 0 (otherwise `IllegalArgumentException`) | {u, v} ∈ E' with weight w. Returns true if the edge is new (|E'| = |E| + 1); false if it existed and its weight was replaced | Adds an edge or updates its weight (congestion) |
| removeEdge(u, v) | Destructor | T u, T v | boolean | u, v ∈ V; otherwise `VertexNotFoundException` | E' = E − {{u, v}}. Returns true if it existed; false otherwise (u = v included) and G does not change | Removes an edge (a blocked road) |
| containsVertex(v) | Analyzer | T v | boolean | None | Returns true if v ∈ V (false for `null`) | Tells whether a vertex exists |
| hasEdge(u, v) | Analyzer | T u, T v | boolean | u, v ∈ V; otherwise `VertexNotFoundException` | Returns true if {u, v} ∈ E | Tells whether two vertices are adjacent |
| getWeight(u, v) | Analyzer | T u, T v | double | u, v ∈ V; otherwise `VertexNotFoundException` | Returns 0 if u = v; w(u, v) if {u, v} ∈ E; +∞ otherwise | Returns the cost of an edge |
| getAdjacent(v) | Analyzer | T v | LinkedList\<T\> | v ∈ V; otherwise `VertexNotFoundException` | Returns the list of every u with {v, u} ∈ E | Lists the neighbours of a vertex |
| getVertices() | Analyzer | none | LinkedList\<T\> | None | Returns <v₀, ..., vₙ₋₁> in insertion order | Lists the vertices |
| getEdges() | Analyzer | none | LinkedList\<Edge\<T\>\> | None | Returns every edge of E exactly once, with its weight | Lists the edges |
| vertexCount() | Analyzer | none | int | None | Returns \|V\| | Number of vertices |
| edgeCount() | Analyzer | none | int | None | Returns \|E\| | Number of edges |
| bfs(s) | Analyzer | T s | BfsResult\<T\> | s ∈ V; otherwise `VertexNotFoundException` | For every v: hops(v) = minimum number of edges from s to v, or −1 if unreachable; visit order by levels; a parent for every reached vertex | Breadth-first search |
| dfs() | Analyzer | none | DfsResult\<T\> | None | Returns the connected components of G (they partition V), the bridges of G and, for every vertex, whether it lies on a cycle | Depth-first search over the whole graph |
| dijkstra(s) | Analyzer | T s | ShortestPaths\<T\> | s ∈ V; otherwise `VertexNotFoundException` | For every v: d(v) = minimum cost of a path s→v (+∞ if unreachable) and a path that achieves it | Least-cost paths from one source |
| floydWarshall() | Analyzer | none | DistanceMatrix\<T\> | None | For every pair (u, v): d(u, v) = minimum cost of a path u→v (0 if u = v, +∞ if unreachable) and a path that achieves it | Least-cost paths between every pair |
| primMST(s) | Analyzer | T s | MinimumSpanningTree\<T\> | s ∈ V; otherwise `VertexNotFoundException` | Returns a minimum spanning forest of G: one tree per component, V − c edges (c = components), minimum total weight | MST with Prim, starting at s |
| kruskalMST() | Analyzer | none | MinimumSpanningTree\<T\> | None | Same postcondition as primMST; same total weight as primMST | MST with Kruskal and Union-Find |

**Result objects (immutable):**

- `BfsResult<T>`: `getOrder()`, `getDistance(v)` (hops, −1 if unreachable), `isReachable(v)`, `getReachableCount()`, `reachedAll()`, `getUnreachable()`, `getPathTo(v)`.
- `DfsResult<T>`: `getOrder()`, `getComponents()`, `getComponentCount()`, `isConnected()`, `componentOf(v)`, `areConnected(u, v)`, `hasCycle()`, `isOnCycle(v)`, `getCycleVertices()`, `getBridges()`.
- `ShortestPaths<T>`: `getDistance(v)`, `isReachable(v)`, `getPath(v)`.
- `DistanceMatrix<T>`: `getDistance(u, v)`, `isReachable(u, v)`, `getPath(u, v)`, `size()`.
- `MinimumSpanningTree<T>`: `getEdges()`, `getTotalWeight()`, `getTreeCount()`, `isSpanningTree()`, `containsEdge(u, v)`.

## Complexity

V = number of vertices, E = number of edges, deg(v) = number of neighbours of v.

| Operation | Lists: time | Matrix: time | Space (extra) |
|---|---|---|---|
| addVertex | O(1) average | O(1) amortized; O(V²) when the matrix doubles | O(1) amortized |
| addEdge, removeEdge | O(deg(u) + deg(v)) | O(1) | O(1) |
| hasEdge, getWeight | O(deg(u)) | O(1) | O(1) |
| getAdjacent | O(deg(v)) | Θ(V) | O(deg(v)) |
| getVertices | O(V) | O(V) | O(V) |
| getEdges | O(V + E) | Θ(V²) | O(E) |
| bfs, dfs | O(V + E) | Θ(V²) | O(V) |
| dijkstra | O((V + E) log V) | O(V² + E log V) | O(V + E) |
| floydWarshall | Θ(V³) | Θ(V³) | Θ(V²) |
| primMST, kruskalMST | O(E log V) | O(V² + E log V) | O(V + E) |

The detailed analysis (line by line, best/average/worst case and the comparison of the representations) is in `graph-complexity.md`.

**Use in the project:**  
The city map is kept as an `AdjacencyListGraph<Position>` and an `AdjacencyMatrixGraph<Position>` inside `RoadNetworkAnalyzer` (RF29). BFS validates connectivity and computes the coverage of the Monitoring Center (RF30); DFS finds components, bridges and the cycles used for risk points (RF31); Dijkstra plans the route of each dispatched vehicle (RF32); Floyd-Warshall feeds the `ResponseTimeMatrix` (RF33); Prim and Kruskal compute the emergency corridors (RF34).

---

# ADT: UnionFind (Disjoint Sets)

**Abstract object:**  
A partition of the elements {0, 1, ..., n−1} into disjoint sets. Each set is identified by one of its elements, its *representative*. It answers "are a and b in the same set?" and joins two sets.

**Data type:**  
A family P = {S₁, ..., Sₖ} of non-empty, pairwise disjoint sets whose union is {0, ..., n−1}, with n ≥ 0 and 1 ≤ k ≤ n (k = 0 if n = 0). It is mutable and is represented as a forest with two integer arrays of size n: `parent[i]` (the parent of i; a root is its own parent and is the representative of its set) and `rank[i]` (an upper bound of the height of the tree of i). A counter `count` keeps k.

**Invariant:**

1. Every element belongs to exactly one set.
2. Following `parent` from any element always ends at a root r with `parent[r] = r`; r is the representative of the set.
3. `count` is the number of roots, which equals the number of sets k.
4. Union by rank: the tree of a root of rank r has height at most r and at least 2ʳ elements, so every height is at most log₂ n.

## Operations

| Operation | Type | Input | Output | Precondition | Postcondition | Description |
|---|---|---|---|---|---|---|
| UnionFind(n) | Constructor | int n | UnionFind | n ≥ 0; otherwise `IllegalArgumentException` | P = {{0}, {1}, ..., {n−1}}; count = n | Creates n singleton sets |
| find(x) | Analyzer | int x | int | 0 ≤ x < n; otherwise `IndexOutOfBoundsException` | Returns the representative of the set of x. P does not change (path compression only shortens the internal trees) | Representative of a set |
| union(a, b) | Modifier | int a, int b | boolean | 0 ≤ a, b < n; otherwise `IndexOutOfBoundsException` | If a and b were in different sets Sa and Sb: P' = P − {Sa, Sb} ∪ {Sa ∪ Sb}, count' = count − 1, returns true. Otherwise P does not change and returns false | Joins two sets |
| connected(a, b) | Analyzer | int a, int b | boolean | 0 ≤ a, b < n; otherwise `IndexOutOfBoundsException` | Returns true if a and b are in the same set | Tells whether two elements are together |
| count() | Analyzer | none | int | None | Returns k | Number of sets |
| size() | Analyzer | none | int | None | Returns n | Number of elements |

## Complexity

| Operation | Best | Average (amortized) | Worst (one call) | Space |
|---|---|---|---|---|
| UnionFind(n) | Θ(n) | Θ(n) | Θ(n) | Θ(n) |
| find | O(1) (x is a root or points to one) | O(α(n)) | O(log n) | O(1) (iterative) |
| union, connected | O(1) | O(α(n)) | O(log n) | O(1) |
| count, size | O(1) | O(1) | O(1) | O(1) |

α(n) is the inverse Ackermann function: α(n) ≤ 4 for any n that fits in memory. Without path compression `find` would cost O(log n) every time; without union by rank, a sequence of unions could build a chain and `find` would cost O(n).

**Use in the project:**  
`Graph.kruskalMST()` creates a `UnionFind` with one set per vertex. For each edge, in increasing order of weight, `union(u, v)` returns true only if u and v were in different trees, so the edge is kept and no cycle can appear. At the end, `count()` is the number of trees of the forest (1 if the city is connected).
