Diego Bedoya - A00416492  
Martin Rivera - A00XXXXXX  
Juan David Penagos - A00XXXXXX

# Complexity Analysis — Graph algorithms (CyED I, Delivery 2)

Notation: V = number of vertices, E = number of edges, deg(v) = number of neighbours of v. In the adjacency lists an undirected edge is stored as two arcs, so the lists hold 2E arcs in total.

Reference instance: the city bundled with the application (`src/main/resources/json`) has **V = 72** walkable zones and **E = 122** roads, so E ≈ 1.7·V. A street grid is a *sparse* graph: every cell has at most four neighbours, so E ≤ 2V plus the few long segments of `routes.json`.

---

## 1. Line-by-line analysis

### Procedure

We use the instruction-counting model of Cormen et al. (*Introduction to Algorithms*, chapter 2), the same one used in Delivery 1:

- **Cost.** Each line gets a constant cost cᵢ: the time it takes to run once. An assignment, a comparison, an array access or a `return` have constant cost.
- **Calls to other methods.** If a line calls another method, its cost is the cost of that method, analysed separately.
- **Times executed.** We count how many times each line runs in the **best case** and in the **worst case**.
- **Loop condition.** The condition of a loop is evaluated once more than the number of iterations; the last evaluation ends the loop.
- **Total time.** T is the sum of *cost × times*. At the end only the fastest-growing term is kept, in O notation.

For the **space complexity** we count, line by line, the **additional** memory that the method reserves: local variables, new objects and arrays. The memory that the graph already occupied before the call is not counted.

Line numbers refer to the files in `src/main/java/model/structures/`.

---

### Method 1. `Graph.dijkstra(source)` — O((V + E) log V)

Dijkstra uses our `PriorityQueue` (Delivery 1) as a min-heap: the comparator is inverted, so `extractMax` returns the entry with the **smallest** tentative distance. Our heap has no *decrease-key*, so the method uses **lazy deletion**: when the distance of a vertex improves, a new entry is inserted, and old entries of vertices that are already settled are skipped when they come out.

```java
// Graph.java
364  public ShortestPaths<T> dijkstra(T source) {
365      int s = requireIndex(source);
366      int n = vertexCount;
367      double[] distance = new double[n];
368      int[] previous = new int[n];
369      boolean[] done = new boolean[n];
370      for (int i = 0; i < n; i++) {
371          distance[i] = Double.POSITIVE_INFINITY;
372          previous[i] = -1;
373      }
374      distance[s] = 0.0;
375      PriorityQueue<HeapEntry> heap = new PriorityQueue<>((a, b) -> Double.compare(b.key, a.key));
376      heap.insert(new HeapEntry(s, -1, 0.0));
377      while (!heap.isEmpty()) {
378          HeapEntry e = heap.extractMax();
379          int u = e.vertex;
380          if (done[u]) {
381              continue; // stale entry
382          }
383          done[u] = true;
384          for (Arc a : arcsFrom(u)) {
385              double candidate = distance[u] + a.weight;
386              if (candidate < distance[a.target]) {
387                  distance[a.target] = candidate;
388                  previous[a.target] = u;
389                  heap.insert(new HeapEntry(a.target, u, candidate));
390              }
391          }
392      }
393      return new ShortestPaths<>(this, source, distance, previous);
394  }
```

**Quantities.** Let R be the number of vertices reachable from the source (1 ≤ R ≤ V), A the number of arcs that leave them (A ≤ 2E), and H the total number of entries inserted in the heap. Line 389 runs at most once per arc, because an arc u→v is only examined when u is settled, and u is settled only once (line 383). So H ≤ 1 + A ≤ 1 + 2E, and the heap never holds more than H entries. Each `insert` and `extractMax` of our binary heap costs O(log H) (`siftUp` / `siftDown` climb at most the height of the heap, Delivery 1).

**Time analysis** (with the precondition: the source exists).

| Line | Instruction | Cost | Times (best) | Times (worst) |
|---|---|---|---|---|
| 365 | `requireIndex`: lookup in our `HashTable` | c₁ (O(1) average) | 1 | 1 |
| 366 | `n = vertexCount` | c₂ | 1 | 1 |
| 367–369 | create three arrays of size n (Java fills them with default values) | c₃·n | 1 | 1 |
| 370 | loop condition | c₄ | V + 1 | V + 1 |
| 371–372 | initialise `distance[i]`, `previous[i]` | c₅ | V | V |
| 374 | `distance[s] = 0` | c₆ | 1 | 1 |
| 375 | create the empty heap | c₇ | 1 | 1 |
| 376 | insert into an empty heap | c₈ | 1 | 1 |
| 377 | `!heap.isEmpty()` | c₉ | 2 | H + 1 |
| 378 | `extractMax` | c₁₀·log H | 1 | H |
| 379–380 | read `vertex`, test `done[u]` | c₁₁ | 1 | H |
| 381 | `continue` (stale entry) | c₁₂ | 0 | H − R |
| 383 | `done[u] = true` | c₁₃ | 1 | R |
| 384 | `arcsFrom(u)` and iterator (lists: O(1) to obtain the list) | c₁₄ | 1 | A + R |
| 385–386 | compute `candidate` and compare | c₁₅ | 0 | A |
| 387–388 | update `distance` and `previous` | c₁₆ | 0 | ≤ A |
| 389 | `insert` of a new entry | c₁₇·log H | 0 | ≤ A |
| 393 | build the result (stores the arrays) | c₁₈ | 1 | 1 |

- **Best case** (the source is isolated, deg(s) = 0, so R = 1, A = 0, H = 1): only the initialisation depends on V.  
  T(V) = (c₃ + c₄ + c₅)·V + constant = **Θ(V)**.
- **Worst case** (every vertex is reachable and every arc improves a distance, so A = 2E and H = 2E + 1):  
  T(V, E) = Θ(V) + (c₉ + c₁₁ + c₁₂)·H + c₁₀·H·log H + (c₁₄ + c₁₅ + c₁₆)·(2E + V) + c₁₇·2E·log H  
  = Θ(V) + Θ(E log E) = **O((V + E) log V)**, because E ≤ V² implies log E ≤ 2 log V.
- **Average case on the SGMMS map:** a grid vertex has at most four neighbours, so E = O(V) and T = **O(V log V)**. On the bundled city, (V + E)·log₂ V ≈ 194 × 6.2 ≈ 1,200 basic steps.

On the **matrix** representation, `arcsFrom(u)` at line 384 must scan the whole row of u, which costs Θ(V) for every settled vertex, so the time becomes O(V² + E log V). That is why the city runs Dijkstra on the adjacency lists.

**Space analysis.**

| Line | Additional memory |
|---|---|
| 365–366 | two integers |
| 367–369 | three arrays of V elements: Θ(V) |
| 375–376, 389 | the heap and its entries: at most H ≤ 2E + 1 entries, O(E) |
| 384 | an iterator over the list of u: O(1) |
| 393 | the result keeps the same arrays (no copy) |

Additional space: **O(V + E)**.

---

### Method 2. `Graph.kruskalMST()` with `UnionFind.union` and `UnionFind.find` — O(E log E)

Kruskal puts every edge once in our min-heap, takes them from the lightest to the heaviest and keeps an edge only when `union` joins two different trees.

```java
// Graph.java
496  public MinimumSpanningTree<T> kruskalMST() {
497      int n = vertexCount;
498      PriorityQueue<HeapEntry> heap = new PriorityQueue<>((a, b) -> Double.compare(b.key, a.key));
499      for (int u = 0; u < n; u++) {
500          for (Arc a : arcsFrom(u)) {
501              if (u < a.target) {
502                  heap.insert(new HeapEntry(a.target, u, a.weight));
503              }
504          }
505      }
506      UnionFind sets = new UnionFind(n);
507      LinkedList<Edge<T>> edges = new LinkedList<>();
508      double total = 0.0;
509      while (!heap.isEmpty() && edges.size() < n - 1) {
510          HeapEntry e = heap.extractMax();
511          if (sets.union(e.from, e.vertex)) {
512              edges.addLast(new Edge<>(vertexAt(e.from), vertexAt(e.vertex), e.key));
513              total += e.key;
514          }
515      }
516      return new MinimumSpanningTree<>(edges, total, sets.count(), n);
517  }
```

```java
// UnionFind.java
42  public int find(int x) {
43      checkIndex(x);
44      int root = x;
45      while (parent[root] != root) {
46          root = parent[root];
47      }
48      // second pass: every node on the path now points directly to the root
49      while (parent[x] != root) {
50          int next = parent[x];
51          parent[x] = root;
52          x = next;
53      }
54      return root;
55  }

65  public boolean union(int a, int b) {
66      int ra = find(a);
67      int rb = find(b);
68      if (ra == rb) {
69          return false;
70      }
71      if (rank[ra] < rank[rb]) {
72          parent[ra] = rb;
73      } else if (rank[ra] > rank[rb]) {
74          parent[rb] = ra;
75      } else {
76          parent[rb] = ra;
77          rank[ra]++;
78      }
79      count--;
80      return true;
81  }
```

#### 2a. `UnionFind.find(x)`

Let h be the number of edges on the path from x to its root (the depth of x).

| Line | Instruction | Cost | Times (best) | Times (worst) |
|---|---|---|---|---|
| 43 | `checkIndex` | c₁ | 1 | 1 |
| 44 | `root = x` | c₂ | 1 | 1 |
| 45 | condition of the first loop | c₃ | 1 | h + 1 |
| 46 | climb one level | c₄ | 0 | h |
| 49 | condition of the second loop | c₅ | 1 | h + 1 |
| 50–52 | redirect one node to the root | c₆ | 0 | h |
| 54 | `return root` | c₇ | 1 | 1 |

- **Best case** (x is a root, h = 0): T = c₁ + c₂ + c₃ + c₅ + c₇ = **O(1)**. If x points directly to its root (h = 1) the time is also constant.
- **Worst case for one call:** T = Θ(h). With union by rank (lines 71–77) a tree of rank r has at least 2ʳ elements, so h ≤ log₂ n and **T = O(log n)**.
- **Amortized:** after a `find`, every node of the path points to the root (lines 50–52), so the next search from any of them costs O(1). Tarjan proved that with union by rank and path compression a sequence of m operations costs O(m α(n)), i.e. **O(α(n)) amortized per call**, where α(n) ≤ 4 for any practical n.
- **Space:** three local integers (`root`, `x`, `next`): **O(1)**. The method is iterative, so it never uses the call stack.

#### 2b. `UnionFind.union(a, b)`

| Line | Instruction | Cost | Times (best) | Times (worst) |
|---|---|---|---|---|
| 66–67 | two calls to `find` | 2·T_find | 1 | 1 |
| 68 | `ra == rb` | c₁ | 1 | 1 |
| 69 | `return false` | c₂ | 1 (already together) | 0 |
| 71, 73 | compare ranks | c₃ | 0 | 2 |
| 72 / 74 / 76 | hang one root under the other | c₄ | 0 | 1 |
| 77 | `rank[ra]++` (only on equal ranks) | c₅ | 0 | 1 |
| 79–80 | `count--`, `return true` | c₆ | 0 | 1 |

Apart from the two `find` calls every line runs at most once, so T_union = 2·T_find + O(1): **O(1) best, O(α(n)) amortized, O(log n) worst for one call**. Space **O(1)**.

#### 2c. `Graph.kruskalMST()`

Let K be the number of edges extracted from the heap (V − 1 ≤ K ≤ E when the graph is connected) and c the number of components.

| Line | Instruction | Cost | Times (best) | Times (worst) |
|---|---|---|---|---|
| 497–498 | read `n`, create the heap | c₁ | 1 | 1 |
| 499 | outer loop condition | c₂ | V + 1 | V + 1 |
| 500 | `arcsFrom(u)` and its iterator | c₃ | 2E + V | 2E + V |
| 501 | `u < a.target` (each edge once) | c₄ | 2E | 2E |
| 502 | `insert` in a heap of up to E entries | c₅·log E | E | E |
| 506 | `new UnionFind(n)` | c₆·V | 1 | 1 |
| 507–508 | empty list, `total = 0` | c₇ | 1 | 1 |
| 509 | loop condition | c₈ | K + 1 | K + 1 |
| 510 | `extractMax` | c₉·log E | K = V − 1 | K = E |
| 511 | `union` | T_union | V − 1 | E |
| 512–513 | keep the edge | c₁₀ | V − 1 | V − c |
| 516 | build the result | c₁₁ | 1 | 1 |

- **Best case without edges** (E = 0): only lines 497–499, 506 and 516 do work: T = **Θ(V)**.
- **Best case with edges** (the V − 1 lightest edges already form a tree, so the loop stops at K = V − 1): T = Θ(V + E log E + V log E) = **O(E log E)**. Filling the heap (line 502) dominates.
- **Worst case** (the heaviest edge is needed, or the graph is disconnected and the loop empties the heap, K = E):  
  T = Θ(V) + Θ(E log E) [line 502] + Θ(E log E) [line 510] + E·O(α(V)) [line 511] = **O(E log E) = O(E log V)**.

The Union-Find part, O(E α(V)), is almost linear; ordering the edges with the heap is the dominant cost. On the bundled city, E·log₂ E ≈ 122 × 6.9 ≈ 850 basic steps.

On the **matrix** representation line 500 scans a whole row for each vertex, adding Θ(V²) to the time; the rest does not change.

**Space analysis.**

| Line | Additional memory |
|---|---|
| 498, 502 | the heap with one entry per edge: Θ(E) |
| 506 | `UnionFind`: two arrays of V integers, Θ(V) |
| 507, 512 | the list of chosen edges: V − c ≤ V − 1 edges, O(V) |
| 516 | the result keeps that list |

Additional space: **O(V + E)**.

---

## 2. Summary of every operation

| Operation | Lists: best | Lists: average | Lists: worst | Matrix: worst | Extra space |
|---|---|---|---|---|---|
| addVertex | O(1) | O(1) | O(V) (array doubles) | O(V²) (matrix doubles) | O(1) amortized |
| addEdge, removeEdge | O(1) | O(deg) | O(V) | O(1) | O(1) |
| hasEdge, getWeight | O(1) | O(deg) | O(V) | O(1) | O(1) |
| getAdjacent | O(1) | O(deg) | O(V) | Θ(V) | O(deg) |
| getEdges | Θ(V) | O(V + E) | O(V + E) | Θ(V²) | O(E) |
| bfs | Θ(V) | O(V + E) | O(V + E) | Θ(V²) | O(V) |
| dfs | Θ(V + E) | Θ(V + E) | Θ(V + E) | Θ(V²) | O(V) |
| dijkstra | Θ(V) | O((V + E) log V) | O((V + E) log V) | O(V² + E log V) | O(V + E) |
| floydWarshall | Θ(V³) | Θ(V³) | Θ(V³) | Θ(V³) | Θ(V²) |
| primMST | Θ(V) | O(E log V) | O(E log V) | O(V² + E log V) | O(V + E) |
| kruskalMST | Θ(V) | O(E log E) | O(E log E) | O(V² + E log E) | O(V + E) |
| UnionFind.find / union | O(1) | O(α(V)) amortized | O(log V) | — | O(1) |

All the target complexities of RT-16 are met: BFS and DFS O(V + E), Dijkstra O((V + E) log V) with our own min-heap, Floyd-Warshall O(V³) time and O(V²) space, Prim O(E log V) and Kruskal O(E log E) with Union-Find (union by rank and path compression).

---

## 3. Dijkstra vs. Floyd-Warshall

| | Dijkstra (one source) | Floyd-Warshall (all pairs) |
|---|---|---|
| Answers | Distances and paths from one vertex | Distances and paths between every pair |
| Time | O((V + E) log V) per source | Θ(V³) once |
| Time per query afterwards | Must run again for a new source | O(1) (one cell of the matrix) |
| Extra space | O(V + E) | Θ(V²) (`distance` and `next` matrices) |
| Best on | Sparse graphs, few different sources | Dense graphs, many queries between changes |
| Negative weights | Not supported | Supported (no negative cycles) |
| Code | Needs a priority queue | Three nested loops |

**Numbers for the bundled city (V = 72, E = 122):**

- One Dijkstra: (V + E)·log₂ V ≈ 1,200 steps.
- Floyd-Warshall: V³ ≈ 373,000 steps, plus 2 · 72² ≈ 10,400 cells of memory.
- Dijkstra from every vertex: V · 1,200 ≈ 86,000 steps. On a sparse graph this is cheaper than Floyd-Warshall, but it needs the same Θ(V²) table to keep the results.

**How the SGMMS uses each one (trade-off of RF33):**

- **Dijkstra on demand** for the **route of the vehicle being dispatched** (RF32). It is one source and one destination at a time, the weights include the congestion of that moment, and the path itself is drawn on the map. Precomputing every pair for that would be wasteful.
- **Floyd-Warshall precomputed** for the **response time per zone** and the **choice of the best vehicle** (RF33). In one refresh of the Monitoring Center the system asks the distance from the center to every zone (up to V queries) and the distance from every available vehicle to the incident (v queries), and the vehicle positions change every cycle. With the matrix each of those questions is a single array read, O(1). The Θ(V³) cost is paid only when the network changes: `ResponseTimeMatrix` compares the revision of `RoadNetworkAnalyzer` and recomputes lazily, the first time it is asked after a road was blocked, unblocked or its congestion changed.
- **Regression between both:** the tests check that Floyd-Warshall and Dijkstra give the same distance for every pair, on the hand-computed graph, on a random graph and on the walled city (`GraphContractTest`, `ResponseTimeMatrixTest`). The routing score (RF35) also relies on that: the route cost comes from Dijkstra and the optimum from Floyd-Warshall.

**When would the choice change?** If the city were much larger (for example V = 2,000 zones), V³ = 8·10⁹ steps per change would be too slow and the Θ(V²) matrix would take 32 MB per matrix; then caching Dijkstra trees per source would be preferable. For the size of the SGMMS map, the matrix is the better trade-off.

---

## 4. Prim vs. Kruskal

| | Prim (lazy, our min-heap) | Kruskal (our min-heap + Union-Find) |
|---|---|---|
| Idea | Grows one tree from a start vertex with the cheapest edge that leaves it | Takes edges from lightest to heaviest and keeps those that join two different trees |
| Time | O(E log V) | O(E log E) = O(E log V) |
| Dominant cost | Heap operations, one insert per arc that leaves the tree | Ordering every edge with the heap |
| Auxiliary structure | Min-heap of candidate edges + `inTree[]` | Min-heap of edges + `UnionFind` |
| Extra space | O(V + E) | O(V + E) |
| Needs adjacency? | Yes (neighbours of each new vertex) | No (only the list of edges) |
| Disconnected graph | Restarted from each unvisited vertex: forest | Naturally gives a forest (`count()` trees) |
| Can stop early | When every vertex is in the tree | When V − 1 edges are chosen |

**Dense vs. sparse graphs.** Both are O(E log V) with a binary heap, but they behave differently at the extremes:

- On a **dense** graph (E ≈ V²), Prim implemented with an array instead of a heap costs O(V²), which beats the O(V² log V) of Kruskal, because Kruskal has to order all V² edges. Prim is the usual choice for dense graphs.
- On a **sparse** graph (E ≈ V), both cost O(V log V). Kruskal is simpler when the edges are already available as a list, and with Union-Find its loop is almost linear once the edges are ordered. It is the usual choice for sparse graphs.

The road network of the SGMMS is sparse (E ≈ 1.7·V), so both perform the same in practice: on the bundled city both choose 71 corridors with a total base distance of 71.0.

**Same cost, possibly different trees.** When several roads have the same weight, the minimum spanning tree is not unique, so Prim and Kruskal may choose different roads with the same total cost. The tests check exactly that: the cost is equal on a graph with tied weights, and on a graph without ties both choose the same roads (`GraphContractTest`, `EmergencyCorridorGraphTest`). `EmergencyCorridorService` exposes both trees and uses Kruskal's for the layer of the map.

**Use cases in the SGMMS:** the corridors are computed on **base distances**, without congestion, because the municipality wants the stable set of roads to maintain and keep clear, not the cheapest roads of the current minute. A disconnected city has no set of roads that keeps it connected, so the service rejects it with `InvalidMapException` and the layer stays hidden.

---

## 5. Justification of the dual representation

| | Adjacency lists | Adjacency matrix |
|---|---|---|
| Space | O(V + E): 72 lists and 244 arcs on the bundled city | Θ(V²): our matrix grows by doubling, so for 72 vertices it is 128 × 128 = 16,384 `double` cells ≈ 128 KB |
| Neighbours of u | O(deg(u)) ≤ 4 on the grid | Θ(V) = 72 cells per vertex |
| Is {u, v} an edge? Change its weight | O(deg(u)) | O(1) |
| BFS, DFS, Dijkstra, Prim, Kruskal | O(V + E) / O((V + E) log V) | Θ(V²) / O(V² + E log V) |
| Floyd-Warshall | Must build a V × V matrix anyway | Works on its own structure |

**Why the SGMMS keeps both:**

1. The city is **sparse**. Every algorithm that walks neighbours (BFS, DFS, Dijkstra, Prim, Kruskal) would pay Θ(V) per vertex on the matrix instead of at most four arcs on the lists. The lists are therefore the main representation.
2. **Floyd-Warshall** reads and writes every pair (i, j) for every k. Its natural input is a V × V matrix, and its Θ(V³) time does not improve with lists. The matrix representation provides that input and also answers "what is the weight of this road?" in O(1), which is used when congestion changes the weight of a road.
3. **One interface, one implementation of the algorithms.** Both classes extend `Graph<T>` and only implement five primitives (`onVertexAdded`, `putEdge`, `deleteEdge`, `weightAt`, `arcsFrom`). The six algorithms are written once, and the contract test `GraphContractTest` runs the same 44 tests on both representations, which shows that they behave the same.
4. **Cost of keeping them in sync.** Every change of a road goes through `RoadNetworkAnalyzer` (`sync`, `blockRoad`, `unblockRoad`), which applies it to both graphs: O(deg) on the lists plus O(1) on the matrix. The extra Θ(V²) memory, about 128 KB for the bundled city, is a small price for O(1) answers in the response-time indicator.
