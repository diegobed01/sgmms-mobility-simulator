Diego Bedoya - A00416492  
Martin Rivera - A00XXXXXX  
Juan David Penagos - A00XXXXXX

# Engineering Method — SGMMS: the city graph and its algorithms (CyED I, Delivery 2)

---

## Phase 1: Description of the problem context

**Client:** Municipality of Palmira.

**User:** municipal operator of the new urban monitoring center of Palmira.

**Context of the problem:**
In Delivery 1 the SGMMS learned to store, search and prioritize incidents and vehicles. However, every decision about *where* things are was still made with straight-line (Manhattan) distances on the 2D grid. A real city does not work that way: buildings and closed areas block the way, some streets are longer than others, and traffic slows down the roads around busy zones. An ambulance that is two blocks away in a straight line may need ten blocks to get around a wall.

For Delivery 2 the map of Palmira must therefore be modelled as a **weighted graph**, and the system must answer new questions that the operator asks during the whole simulation:

- Can every zone of the city be reached from the Monitoring Center? How many road segments away is each zone?
- If a road is blocked, does the city split into parts? Is there an incident left in a part with no available vehicle?
- Where do the routes of several moving vehicles cross, creating risk points?
- Which is the cheapest route for the vehicle that is being dispatched, taking congestion into account?
- How long does it take to respond from the Monitoring Center to any zone, and which compatible vehicle is really the closest?
- Which minimum set of roads keeps the whole city connected (the *emergency corridors* that the municipality would keep clear)?
- Did the operator send the best vehicle, or did he waste resources?

As in Delivery 1, every data structure must be our own and generic, and linear structures must be built on our own `LinkedList`.

**Causes and symptoms of the problem:**

*Causes:*

- The city has obstacles and restricted zones, so the shortest way between two cells is usually not a straight line.
- Roads have different base distances (loaded from `routes.json`), and their cost changes during the simulation with the number of vehicles in each zone (congestion).
- Roads can be blocked and unblocked at any moment, which changes the topology of the network.
- Several questions need distances between *every* pair of zones (response time per zone, best vehicle for each incident), while others need only one route at a time (the route of the vehicle being dispatched).
- The course forbids the Java collections (RT-01) and requires linear structures to be built on our own `LinkedList` (RT-02); the graph and the Union-Find must also be implemented by the team.

*Symptoms:*

- With Manhattan distance the system suggests vehicles that are "close" but must go around obstacles, so the attention arrives late.
- A map with a zone that cannot be reached is loaded without warning, and incidents generated there can never be attended.
- When a road is blocked nobody notices that part of the city lost its vehicles.
- Recomputing shortest paths from scratch for every zone each time the indicators refresh would make the interface slow.
- The score does not reflect the quality of the routing decisions of the operator.

**Concrete identification of the problem:**
Design and implement a generic weighted graph `Graph<T>` with two representations (adjacency lists and adjacency matrix) behind one interface `IGraph<T>`, together with BFS, DFS, Dijkstra, Floyd-Warshall, Prim and Kruskal (the latter with our own Union-Find), and apply them to the SGMMS so that it can validate the map, analyse its structure, route vehicles, precompute response times, compute emergency corridors and score routing decisions, meeting the target complexities of the statement and without using `java.util` collections.

**Functional requirements:**

Client requirements related to this delivery:

- RF9 – Manage routes and movements
- RF10 – Analyse the road network
- RF11 – Query mobility information (distances and estimated response times)
- RF12 – Visualize emergency corridors
- RF14 – Calculate the operator score

Functional requirements of CyED I, Delivery 2:

- RF29 – Represent the map as a graph (dual representation, weights = base distance × congestion factor)
- RF30 – Validate the connectivity of the map with BFS from the Monitoring Center and compute its coverage
- RF31 – Use DFS to find connected components when roads are blocked and to detect cycles (risk points)
- RF32 – Compute the dispatch route of a vehicle with Dijkstra
- RF33 – Precompute the response-time matrix with Floyd-Warshall and use it for the indicator and the vehicle suggestion
- RF34 – Compute the emergency corridors (minimum spanning tree) with Prim and Kruskal
- RF35 – Reflect routing decisions in the score of the operator

**Non-functional requirements:**

- RNF1 – The application must be developed in Java
- RNF4 – The visible elements must stay up to date with the state of the simulation
- RNF5 – The information kept in the data structures must stay consistent
- RNF6 – Errors must be controlled with exceptions, preserving a consistent state
- RNF8 – The code must follow good object-oriented practices

**Technical constraints of the course:**

- RT-01 – Java collections cannot be used for the required structures
- RT-02 – Every linear structure (including adjacency lists and queues/stacks used by the algorithms) must be built on our own `LinkedList`
- RT-15 – `IGraph<T>` with addVertex, addEdge, removeEdge, getAdjacent, getWeight, bfs, dfs, dijkstra, floydWarshall, primMST and kruskalMST; both representations behind the same interface
- RT-16 – Target complexities: BFS and DFS O(V+E); Dijkstra O((V+E) log V) with our own min-heap; Floyd-Warshall O(V³) time and O(V²) space; Prim O(E log V); Kruskal O(E log E) with Union-Find
- RT-17 – Unit tests per algorithm (hand-computed graph, disconnected graph, tied weights, unreachable vertex, Floyd-Warshall vs. Dijkstra regression)

**Process requirements:**

- RP1 – Configuration management and version control (Gitflow, feature branches)
- RP4 – Progressive report of quality indicators over 15 commits
- RP5 – Time and space complexity documented in Javadoc
- RP6 – Data structures specified as ADTs before their implementation

---

## Phase 2: Information gathering

The following concepts were studied to solve the problem. The number in brackets refers to the sources listed at the end of the phase.

**Graph:**
A graph G = (V, E) is a set of vertices and a set of edges that join pairs of vertices [1, 2]. In an *undirected* graph the edge {u, v} can be travelled both ways; in a *weighted* graph every edge has a cost w(u, v). A graph is *sparse* when E is close to V and *dense* when E is close to V². A street grid is sparse: each cell has at most four neighbours, so E ≤ 2V [2].

**Representations:**

- *Adjacency lists:* every vertex keeps a list with the edges that leave it. Space O(V + E); listing the neighbours of u costs O(deg(u)); checking whether {u, v} exists costs O(deg(u)) [1, 2].
- *Adjacency matrix:* a V × V matrix with the weight of every pair (or a mark meaning "no edge"). Space Θ(V²); checking or changing an edge costs O(1); listing the neighbours of u costs Θ(V) [1].
- *Edge list:* only the set of edges. Space O(E); it is the natural input of Kruskal but answers neighbourhood questions in O(E) [2].

**Breadth-first search (BFS):**
Visits the vertices in waves from a source using a FIFO queue. It computes the minimum number of edges from the source to every vertex and tells which vertices are reachable. O(V + E) with lists [1].

**Depth-first search (DFS):**
Goes as deep as possible before backtracking, using a stack (explicit or the call stack). Restarted from every unvisited vertex, it finds the connected components in O(V + E) [1]. With discovery times and *low-links* (Tarjan) it also finds the **bridges** of the graph: an edge whose removal disconnects the graph. A vertex lies on a cycle if and only if it touches an edge that is not a bridge [3]. A recursive DFS can overflow the Java call stack on large graphs; an iterative version with an explicit stack avoids it [2].

**Dijkstra:**
Computes the least-cost paths from one source when weights are non-negative. It repeatedly settles the unsettled vertex with the smallest tentative distance [4]. With a binary min-heap it costs O((V + E) log V); with a plain array scan it costs O(V²), which is better only for dense graphs [1]. When the heap has no *decrease-key*, the *lazy deletion* variant inserts a new entry every time a distance improves and ignores stale entries when they are extracted; the heap then holds at most E entries and the bound stays O((V + E) log V) [2].

**Bellman-Ford:**
Supports negative weights by relaxing every edge V − 1 times: O(V·E) [1]. Our weights are never negative.

**A\* search:**
A variant of Dijkstra guided by a heuristic that estimates the remaining distance (for example Manhattan distance on a grid). If the heuristic never overestimates, it finds an optimal route and usually explores fewer vertices [5]. With congestion factors greater than 1 the Manhattan heuristic is still admissible, but it gives one route at a time, like Dijkstra.

**Floyd-Warshall:**
Dynamic programming over the intermediate vertices k = 1..V: d(i, j) = min(d(i, j), d(i, k) + d(k, j)). It computes all pairs in Θ(V³) time and Θ(V²) space, and with a "next vertex" matrix it rebuilds every path [6, 7]. Running Dijkstra from every vertex costs O(V (V + E) log V), which is better on very sparse graphs but needs more code and the same Θ(V²) memory to keep the results [1].

**Minimum spanning tree (MST):**
A subset of V − 1 edges that connects all the vertices with minimum total weight. If the graph is disconnected the result is a minimum spanning *forest* [1].

- *Prim* grows one tree from a start vertex, always adding the cheapest edge that leaves the tree; with a binary heap O(E log V) [8]. With an array instead of a heap it costs O(V²), good for dense graphs.
- *Kruskal* takes the edges from lightest to heaviest and keeps an edge only if it joins two different trees; O(E log E) to order the edges [9]. It needs a structure to know quickly whether two vertices are already in the same tree.

Both algorithms give the same total weight; with tied weights they may choose different edges [1].

**Union-Find (disjoint sets):**
Keeps a partition of {0..n−1} with `find` (representative of a set) and `union` (join two sets). With a forest of parent pointers, *union by rank* keeps the trees of height O(log n) and *path compression* makes every node on a searched path point to the root. Together, m operations cost O(m α(n)), where α is the inverse Ackermann function (α(n) ≤ 4 in practice) [10]. A *quick-find* version (an array with the set of each element) answers `find` in O(1) but `union` costs O(n) [2].

**Congestion and dynamic weights:**
When weights change frequently, precomputed all-pairs results must be invalidated. A common technique is a *version counter* in the graph: every change increments it, and caches recompute only when they see a newer version (lazy recomputation) [2].

**Sources:**

1. Cormen, T. H., Leiserson, C. E., Rivest, R. L. and Stein, C. *Introduction to Algorithms*, 4th ed. MIT Press, 2022. Chapters 20 to 23.
2. Sedgewick, R. and Wayne, K. *Algorithms*, 4th ed. Addison-Wesley, 2011. Chapter 4.
3. Tarjan, R. E. "Depth-first search and linear graph algorithms". *SIAM Journal on Computing*, 1(2), 1972.
4. Dijkstra, E. W. "A note on two problems in connexion with graphs". *Numerische Mathematik*, 1, 1959.
5. Hart, P. E., Nilsson, N. J. and Raphael, B. "A formal basis for the heuristic determination of minimum cost paths". *IEEE Transactions on Systems Science and Cybernetics*, 4(2), 1968.
6. Floyd, R. W. "Algorithm 97: Shortest path". *Communications of the ACM*, 5(6), 1962.
7. Warshall, S. "A theorem on Boolean matrices". *Journal of the ACM*, 9(1), 1962.
8. Prim, R. C. "Shortest connection networks and some generalizations". *Bell System Technical Journal*, 36(6), 1957.
9. Kruskal, J. B. "On the shortest spanning subtree of a graph and the traveling salesman problem". *Proceedings of the AMS*, 7(1), 1956.
10. Tarjan, R. E. "Efficiency of a good but not linear set union algorithm". *Journal of the ACM*, 22(2), 1975.

---

## Phase 3: Generation of ideas and alternative solutions

**Idea generation technique: brainstorming.**
In a short session the team proposed as many ideas as possible for each subproblem, without judging them. Ideas could be combined and improved, and the evaluation was left for phases 4 and 5. The approaches of Phase 2 were the starting point; then we looked for ideas of our own that take advantage of the SGMMS: the map is a grid, it is sparse, the weights change with congestion, and the structures of Delivery 1 (`LinkedList`, `Queue`, `Stack`, `PriorityQueue`, `HashTable`) are already available.

The problem was divided into five subproblems, one per design decision.

### Subproblem 1 — Representation of the city graph (RF29)

**Alternative 1.1 — Adjacency lists only:** an array of our `LinkedList<Arc>`, one per vertex.

**Alternative 1.2 — Adjacency matrix only:** a V × V matrix of weights, with infinity meaning "no road".

**Alternative 1.3 — Edge list only:** one `LinkedList<Edge>` with every road.

**Alternative 1.4 (own idea) — Implicit grid graph:** no graph structure at all; the neighbours of a cell are computed on the fly from the 2D matrix of the map, and the weights are read from a table of roads.

**Alternative 1.5 — Dual representation:** an abstract class `Graph<T>` that implements the algorithms once, with two subclasses (adjacency lists and adjacency matrix) behind `IGraph<T>`; the city keeps both and updates them together.

### Subproblem 2 — Connectivity, coverage and structural analysis (RF30, RF31)

**Alternative 2.1 — BFS from the Monitoring Center for connectivity and hops, plus an iterative DFS with Tarjan low-links for components, bridges and cycles.**

**Alternative 2.2 — Recursive DFS for everything:** connectivity, components and cycles with one recursive DFS; hops computed separately.

**Alternative 2.3 (own idea) — Flood fill on the 2D grid:** paint the reachable cells from the center over the matrix of the map, and repeat the fill after each blocked road.

**Alternative 2.4 — Union-Find over the edges:** join the ends of every unblocked road; components are the resulting sets, and the graph has a cycle when a union finds two vertices already together.

**Alternative 2.5 — Brute force for bridges:** remove each road in turn and run a BFS to see if the city splits.

### Subproblem 3 — Route of the dispatched vehicle (RF32)

**Alternative 3.1 — Dijkstra with our `PriorityQueue` as a min-heap (lazy deletion).**

**Alternative 3.2 — Dijkstra with an array scan** to find the closest unsettled vertex.

**Alternative 3.3 — BFS on the grid:** fewest road segments, ignoring the weights.

**Alternative 3.4 — Bellman-Ford.**

**Alternative 3.5 (own idea) — A\* with the Manhattan distance as heuristic.**

### Subproblem 4 — Response times between every pair of zones (RF33)

**Alternative 4.1 — Floyd-Warshall precomputed on the adjacency matrix, recomputed lazily when the network changes.**

**Alternative 4.2 — Dijkstra on demand** for every query (no precomputation).

**Alternative 4.3 — Dijkstra from every vertex** (V runs) every time the network changes.

**Alternative 4.4 (own idea) — Cache of Dijkstra trees per source:** compute Dijkstra from a source the first time it is asked and keep the result until the network changes.

### Subproblem 5 — Emergency corridors and the Union-Find (RF34)

The statement requires both Prim and Kruskal, so this subproblem decides *how* to implement them.

**Alternative 5.1 — Lazy Prim with our min-heap + Kruskal ordering the edges with our min-heap and a Union-Find with union by rank and path compression.**

**Alternative 5.2 — Prim with an array scan (O(V²)) + Kruskal with a quick-find Union-Find** (array with the set of each vertex).

**Alternative 5.3 — Prim with the heap + Kruskal that checks cycles with a DFS** on the tree built so far, without Union-Find.

**Alternative 5.4 — Prim with the heap + Kruskal with a Union-Find by size without path compression.**

---

## Phase 4: Evaluation and rejection of ideas

### Rejection of unfeasible ideas

**Rejected: Alternative 1.3 (edge list only).**
Listing the neighbours of a vertex costs O(E), so BFS, DFS and Dijkstra would cost O(V·E). It does not meet RT-16.

**Rejected: Alternative 1.4 (implicit grid graph).**
It cannot represent the long road segments of `routes.json` that join cells that are not adjacent, it is not generic (`Graph<T>` would only work for grid positions) and it does not provide the two representations required by RT-15.

**Rejected: Alternative 2.3 (flood fill on the grid).**
Same problem as 1.4: it walks the matrix of the map, not the graph, so it ignores the long segments of the routes file and the blocked roads. It also duplicates what BFS already does.

**Rejected: Alternative 2.5 (brute force for bridges).**
Removing each edge and running a BFS costs O(E·(V + E)), quadratic for our map, while a single DFS with low-links finds every bridge in O(V + E).

**Rejected: Alternative 3.3 (BFS on the grid).**
It ignores the weights, so it cannot use the base distances or the congestion that RF32 requires.

**Rejected: Alternative 3.4 (Bellman-Ford).**
Its only advantage is negative weights, which do not exist in the SGMMS (distances and congestion factors are positive). It costs O(V·E), worse than Dijkstra, and the statement explicitly asks for Dijkstra.

**Rejected: Alternative 4.2 (Dijkstra on demand).**
The response-time indicator asks for every zone at each refresh, and the vehicle suggestion asks for every vehicle. That is V queries of O((V + E) log V) each time, even when nothing changed. It also contradicts RF33, which asks for a precomputed matrix with O(1) queries.

**Rejected: Alternative 5.3 (Kruskal with DFS to check cycles).**
Each check costs O(V), so Kruskal becomes O(E·V). The statement requires our own Union-Find.

At least two ideas remain in each subproblem. A preliminary design of each one follows.

### Preliminary designs

#### Subproblem 1 — Representation

**Alternative 1.1 — Adjacency lists only**

- Representation: `LinkedList<Arc>[] adjacency`; `Arc` keeps `target` and `weight`. A `HashTable<T, Integer>` maps each vertex to its index.
- addEdge(u, v, w): look for an existing arc (no parallel edges) and add `u→v` and `v→u`. O(deg).
- getAdjacent(u): return the list of u. O(deg(u)).
- Floyd-Warshall must first copy the lists into a V × V matrix.
- Space O(V + E).

**Alternative 1.2 — Adjacency matrix only**

- Representation: `double[][] weight`, `POSITIVE_INFINITY` = no road.
- addEdge / removeEdge / getWeight: one cell. O(1).
- getAdjacent(u): scan row u. Θ(V).
- BFS, DFS and Dijkstra become Θ(V²) because every vertex scans its whole row.
- Space Θ(V²).

**Alternative 1.5 — Dual representation behind `IGraph<T>`**

```
           IGraph<T>
               ^
               |
           Graph<T>   (abstract: index of vertices + the 6 algorithms)
          /         \
AdjacencyListGraph   AdjacencyMatrixGraph
 LinkedList<Arc>[]     double[][]
```

- `Graph<T>` implements the algorithms once over five primitive hooks: `onVertexAdded`, `putEdge`, `deleteEdge`, `weightAt`, `arcsFrom`.
- The city (`RoadNetworkAnalyzer`) keeps both graphs and applies every change (congestion, blocked road) to both.
- BFS, DFS, Dijkstra, Prim and Kruskal run on the lists; Floyd-Warshall runs on the matrix.
- Space O(V + E) + Θ(V²).

#### Subproblem 2 — Connectivity and structure

**Alternative 2.1 — BFS + iterative DFS with low-links**

- BFS from the center with our `Queue<Integer>`: reachable vertices, hops per zone and coverage. O(V + E).
- Iterative DFS with our `Stack<Frame>`, discovery times and low-links: components, bridges and the vertices on a cycle. O(V + E).
- A blocked road removes its edge from both representations; the cached BFS is invalidated.

**Alternative 2.2 — Recursive DFS**

- One recursive DFS gives components and back edges (cycles). O(V + E).
- Hops from the center need an extra BFS anyway.
- A long chain of cells (for example a 40 × 40 map with a snake-shaped road) can overflow the call stack.

**Alternative 2.4 — Union-Find over the edges**

- Components: union of the ends of every open road, O(E α(V)).
- Cycle: some union returns false.
- It does not give hops from the center, bridges nor *which* vertices lie on a cycle (needed for the risk points of RF31).

#### Subproblem 3 — Dispatch route

**Alternative 3.1 — Dijkstra with our min-heap**

- Our `PriorityQueue<HeapEntry>` with an inverted comparator, so `extractMax` returns the smallest distance.
- Lazy deletion: when a distance improves, a new entry is inserted; stale entries are skipped.
- O((V + E) log V) time, O(V + E) space. It reuses the priority queue of Delivery 1, as the statement asks.

**Alternative 3.2 — Dijkstra with an array scan**

- No heap; every iteration scans the `distance` array for the closest unsettled vertex.
- Θ(V²) time, O(V) space. Better only for dense graphs.

**Alternative 3.5 — A\***

- Like 3.1, but the key of the heap is distance + Manhattan(vertex, destination).
- Explores fewer vertices for one destination; it needs coordinates, so `Graph<T>` would stop being generic (or would need a heuristic function as parameter).
- Same worst case as Dijkstra.

#### Subproblem 4 — All pairs

**Alternative 4.1 — Floyd-Warshall, lazily recomputed**

- `ResponseTimeMatrix` keeps the `DistanceMatrix` and the revision of the network used to compute it.
- A query compares the revision: if it is the same, it reads one cell, O(1); otherwise it runs Floyd-Warshall again, Θ(V³).
- Θ(V²) space for the distance and "next" matrices.

**Alternative 4.3 — Dijkstra from every vertex**

- V runs of Dijkstra after every change: O(V (V + E) log V), better than V³ on a sparse graph.
- The results must still be stored in a V × V table, Θ(V²).

**Alternative 4.4 — Per-source Dijkstra cache**

- A `HashTable<T, ShortestPaths>`; the first query from a source runs Dijkstra and stores it.
- If every source is eventually asked, it costs the same as 4.3, and the memory grows to Θ(V²).
- The response-time indicator only asks from the Monitoring Center, but the vehicle suggestion asks from every vehicle position, which changes every cycle.

#### Subproblem 5 — Prim, Kruskal and Union-Find

**Alternative 5.1 — Heap-based Prim + heap-based Kruskal + rank/compression Union-Find**

- Prim (lazy): the candidate edges enter our min-heap; O(E log V).
- Kruskal: every edge enters our min-heap once and is extracted in increasing order; `union` decides whether to keep it; O(E log E).
- Union-Find with `parent[]` and `rank[]`, union by rank and iterative path compression: amortized O(α(V)) per operation.
- If the graph is disconnected, both return a forest; the corridors service rejects it with `InvalidMapException`.

**Alternative 5.2 — Array Prim + quick-find Kruskal**

- Prim O(V²) without a heap.
- Quick-find: `set[]` with the label of each vertex; `find` O(1), `union` relabels a whole set, O(V); Kruskal becomes O(E log E + V²).

**Alternative 5.4 — Heap Prim + Kruskal with union by size, without compression**

- `find` climbs a tree of height O(log V); Kruskal O(E log E + E log V) = O(E log V).
- Simpler `find` (one loop), slightly slower in practice.

---

## Phase 5: Evaluation criteria and selection

### Criteria

Five criteria were defined. Next to each possible value there is a numeric weight: the higher the number, the more desirable. Criterion A has a doubled scale because efficiency is the main requirement of the statement (RT-16).

**Criterion A. Efficiency on the SGMMS city.** Cost of the operation that the subproblem performs most often, as the SGMMS performs it. Our city is a sparse grid: the bundled map has V = 72 zones and E = 122 roads.

- [6] Meets the target bound of RT-16 (or O(1) per query for RF33)
- [4] Above the target by a factor of at most V/log V
- [2] Polynomially above the target (an extra factor of V or worse)

**Criterion B. Fit to the SGMMS data.** Whether it handles the long road segments of the routes file, the congestion that changes the weights and the blocked roads.

- [2] Handles all three
- [1] Ignores or must work around at least one

**Criterion C. Simplicity and risk.** How much work and risk of error the implementation implies.

- [2] One loop structure over our own structures; few special cases
- [1] Extra bookkeeping, recursion depth risk or several cooperating structures

**Criterion D. Requirements of the course.** Whether it uses the structures of the course as asked (our `LinkedList`, `Queue`, `Stack`, `PriorityQueue`, our Union-Find, both representations behind `IGraph<T>`, generic `T`).

- [2] Fulfils them
- [1] Leaves out one of them

**Criterion E. Memory.** Additional memory with respect to the O(V + E) of the graph itself.

- [2] O(V + E) or less
- [1] Θ(V²)

### Evaluation

**Subproblem 1 — Representation**

| Alternative | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 1.1 Lists only | Floyd needs a copy<br>4 | Handles all<br>2 | One structure<br>2 | No matrix (RT-15)<br>1 | O(V + E)<br>2 | 11 |
| 1.2 Matrix only | BFS/Dijkstra Θ(V²)<br>4 | Handles all<br>2 | One structure<br>2 | No lists (RT-15)<br>1 | Θ(V²)<br>1 | 10 |
| 1.5 Dual | Each algorithm on its best one<br>6 | Handles all<br>2 | Two kept in sync<br>1 | Fulfils<br>2 | Θ(V²)<br>1 | **12** |

**Subproblem 2 — Connectivity and structure**

| Alternative | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 2.1 BFS + iterative DFS (low-links) | O(V + E)<br>6 | Handles all<br>2 | Low-link bookkeeping<br>1 | Queue and Stack<br>2 | O(V)<br>2 | **13** |
| 2.2 Recursive DFS (+ BFS for hops) | O(V + E)<br>6 | Handles all<br>2 | Stack overflow risk<br>1 | No own Stack<br>1 | O(V)<br>2 | 12 |
| 2.4 Union-Find over edges | O(E α(V))<br>6 | No hops, no cycle vertices<br>1 | Simple<br>2 | No BFS/DFS<br>1 | O(V)<br>2 | 12 |

**Subproblem 3 — Dispatch route**

| Alternative | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 3.1 Dijkstra + our heap | O((V + E) log V)<br>6 | Handles all<br>2 | One loop<br>2 | Reuses PriorityQueue<br>2 | O(V + E)<br>2 | **14** |
| 3.2 Dijkstra + array scan | Θ(V²)<br>4 | Handles all<br>2 | One loop<br>2 | Does not reuse the heap<br>1 | O(V)<br>2 | 11 |
| 3.5 A\* | O((V + E) log V)<br>6 | Handles all<br>2 | Heuristic per type<br>1 | Not generic<br>1 | O(V + E)<br>2 | 12 |

**Subproblem 4 — All pairs**

The operation measured in A is one refresh of the indicators plus one suggestion: about V + v distance queries between two changes of the network.

| Alternative | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 4.1 Floyd-Warshall, lazy | O(1) per query; Θ(V³) per change<br>6 | Handles all<br>2 | Three loops + version<br>2 | Uses the matrix<br>2 | Θ(V²)<br>1 | **13** |
| 4.3 Dijkstra from every vertex | O(1) per query; O(V(V + E) log V) per change<br>6 | Handles all<br>2 | V runs + table<br>1 | Floyd-Warshall not used<br>1 | Θ(V²)<br>1 | 11 |
| 4.4 Per-source cache | O((V + E) log V) for every new source<br>4 | Vehicle positions change every cycle<br>1 | Cache + version<br>1 | Floyd-Warshall not used<br>1 | Up to Θ(V²)<br>1 | 8 |

**Subproblem 5 — Prim, Kruskal and Union-Find**

| Alternative | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 5.1 Heap Prim + heap Kruskal + rank/compression | O(E log V)<br>6 | Handles all<br>2 | Two short loops<br>2 | Reuses heap, own Union-Find<br>2 | O(V + E)<br>2 | **14** |
| 5.2 Array Prim + quick-find | O(V²)<br>4 | Handles all<br>2 | Relabelling<br>1 | Does not reuse the heap<br>1 | O(V)<br>2 | 10 |
| 5.4 Heap Prim + union by size | O(E log V)<br>6 | Handles all<br>2 | Simple<br>2 | Own Union-Find<br>2 | O(V + E)<br>2 | 14 |

5.1 and 5.4 tie. Path compression is selected because the statement explicitly asks to document that improvement, and it makes `find` almost constant in practice at the cost of a second short loop.

### Selection

- **Subproblem 1:** Alternative 1.5, dual representation behind `IGraph<T>` (12 points). Each algorithm runs on the representation where it is cheapest: the grid is sparse, so lists are best for BFS, DFS, Dijkstra, Prim and Kruskal, while Floyd-Warshall reads and writes every pair and is natural on the matrix. Its weak point is keeping both in sync; it is solved by applying every road change through a single method (`RoadNetworkAnalyzer.sync`) and covered by tests that run the same contract on both representations.
- **Subproblem 2:** Alternative 2.1, BFS + iterative DFS with low-links (13 points).
- **Subproblem 3:** Alternative 3.1, Dijkstra with our min-heap and lazy deletion (14 points).
- **Subproblem 4:** Alternative 4.1, Floyd-Warshall recomputed lazily when the revision of the network changes (13 points). On our map the precomputation costs about 72³ ≈ 373,000 steps once per change, and then every one of the many queries of a refresh is a single array read.
- **Subproblem 5:** Alternative 5.1, lazy Prim and Kruskal with our min-heap and a Union-Find with union by rank and path compression (14 points).

**Selected design:**

| Element | Class | Use in the SGMMS | RF |
|---|---|---|---|
| Graph interface | `IGraph<T>` | Common contract of both representations | RT-15 |
| Algorithms | `Graph<T>` (abstract) | BFS, DFS, Dijkstra, Floyd-Warshall, Prim, Kruskal written once | RT-15, RT-16 |
| Adjacency lists | `AdjacencyListGraph<Position>` | Main representation of the city | RF29 |
| Adjacency matrix | `AdjacencyMatrixGraph<Position>` | Floyd-Warshall | RF29, RF33 |
| Union-Find | `UnionFind` | Kruskal | RF34 |
| City network | `RoadNetworkAnalyzer` | Keeps both graphs in sync; coverage (BFS), components, bridges and risk points (DFS), least-cost route (Dijkstra) | RF29–RF32 |
| Response matrix | `ResponseTimeMatrix` | Floyd-Warshall cache; response time per zone in O(1); best vehicle | RF33 |
| Dispatch | `DispatchManager` + `DispatchRecord` | Dijkstra route on assignment; optimum for the score | RF32, RF35 |
| Corridors | `EmergencyCorridorService` | Prim and Kruskal on base distances | RF34 |
| Score | `ScoreCalculator` | Routing bonus and resource penalty | RF35 |
| Whole system | `SimulationSystem` | Connects every component (load, dispatch, movement, indicators) | RF29–RF35 |
