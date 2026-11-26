Diego Bedoya  
Martin Rivera  
Juan David Penagos

# Unit Test Design — Graph, Union-Find and their use in the SGMMS (CyED I, Delivery 2)

Location: `src/test/java/model/structures/` (structures) and `src/test/java/model/` (domain and system).  
Run: `mvn test`. HTML report: `mvn test surefire-report:report-only` → `target/reports/surefire.html`.

**Both representations, one contract.** The graph tests are written once in the abstract class `GraphContractTest`. `AdjacencyListGraphTest` and `AdjacencyMatrixGraphTest` only say which graph to build, so every case below runs twice (44 tests per representation). This is how the project checks that both implementations of `IGraph<T>` behave the same.

**Kinds of case.** Every operation and every algorithm has at least three cases:

- **Standard:** the normal use, with a result calculated by hand.
- **Limit:** the edges of the domain: empty graph, one vertex, isolated vertex, weight 0, unreachable vertex, missing vertex.
- **Interesting:** a situation that can break a naive implementation: ties, cycles and bridges, a removed and re-added edge, a changed weight, growth beyond the initial capacity, regression between two algorithms.

---

## Scenarios

| Scenario | Test class | Description |
|---|---|---|
| empty | GraphContractTest | `newGraph()`: no vertices and no edges. |
| setUpCity | GraphContractTest | Hand-computed graph with 6 vertices and 9 edges: A-B 4, A-C 2, B-C 1, B-D 5, C-D 8, C-E 10, D-E 2, D-F 6, E-F 3. From A: Dijkstra A=0, C=2, B=3, D=8, E=10, F=13 (path A-C-B-D-E-F); BFS hops A=0, B=1, C=1, D=2, E=2, F=3; MST weight 13 (B-C, A-C, D-E, E-F, B-D). |
| setUpDisconnected | GraphContractTest | setUpCity plus a second component G-H (weight 1) and an isolated vertex I: 3 components; MST forest weight 14. |
| triangle + tail | GraphContractTest | A-B, B-C, C-A and C-D, all of weight 1: A, B, C on a cycle; C-D is a bridge. |
| tree | GraphContractTest | A-B, B-C, B-D: no cycles, 3 bridges. |
| complete K4 | GraphContractTest | W, X, Y, Z with the 6 edges of weight 1: many minimum trees, all of cost 3. |
| random | GraphContractTest | 30 vertices, 80 random edges with weights 1–20, fixed seed 2026. |
| six singletons | UnionFindTest | `new UnionFind(6)`. |
| walled city | DispatchRoutingTest, ResponseTimeMatrixTest, IndicatorNetworkTest, SimulationSystemTest | 5 × 5 map, a U-shaped wall of obstacles; (2,2) and (2,3) are only reachable through (2,4). Center (0,0). AMB-FAR (2,0) is 2 cells away from (2,2) in a straight line but 10 by road; AMB-NEAR (0,4) is 4 by road. |
| weighted 3 × 2 | EmergencyCorridorGraphTest | 6 cells with base distances 1, 4, 2, 3, 5, 1, 2 set from routes: MST 9 (1 + 1 + 2 + 2 + 3), roads of cost 4 and 5 left out. |
| open3x3 / ring3x3 / line1x4 / island | RoadNetworkAnalyzerTest | Open grid (9 vertices, 12 roads); ring around an obstacle (one cycle of 8); a path of 4 (no cycles); a row with an unreachable cell. |
| bundled city | DefaultDataTest, SimulationSystemTest | The JSON files of `src/main/resources/json`: 72 zones, 122 roads, 6 vehicles. |

---

## 1. `IGraph<T>` operations (`GraphContractTest`, both representations)

### addVertex(T)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | addVertexAndEdgesUpdateCounts | setUpCity | 6 vertices, 9 edges | vertexCount = 6, edgeCount = 9 |
| Limit | duplicateVertexIsIgnored | empty | addVertex("A") twice | true, then false; vertexCount = 1 |
| Limit | invalidEdgesAreRejected | setUpCity | addVertex(null) | NullPointerException |
| Interesting | graphGrowsBeyondItsInitialCapacity | empty | 40 vertices in a chain V0–V39 (initial capacity 16) | vertexCount = 40; BFS hops V0→V39 = 39; Dijkstra = 39.0 |

### addEdge(T, T, double)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | addVertexAndEdgesUpdateCounts | setUpCity | addEdge("A", "B", 4) | hasEdge(A, B) and hasEdge(B, A) true (undirected); getWeight(B, A) = 4.0 |
| Limit | edgeWithWeightZeroIsAValidEdge | A, B | addEdge("A", "B", 0) | true; hasEdge true; Dijkstra A→B = 0.0 |
| Limit | invalidEdgesAreRejected | setUpCity | ("A", "Z", 1); ("A", "A", 1); ("A", "F", −1); ("A", "F", NaN) | VertexNotFoundException; IllegalArgumentException ×3; edgeCount still 9 |
| Interesting | addingAnExistingEdgeReplacesItsWeight | setUpCity | addEdge("B", "A", 7) | false (not new); getWeight(A, B) = 7.0; edgeCount = 9 (no parallel edge) |

### removeEdge(T, T)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | removeEdgeBlocksTheRoad | setUpCity | removeEdge("D", "E") | true; hasEdge(E, D) false; getWeight(D, E) = +∞; edgeCount = 8; removing it again returns false |
| Limit | removeEdgeWithMissingVertexThrowsAndSelfPairIsFalse | setUpCity | ("A", "Z"); ("A", "A") | VertexNotFoundException; false; edgeCount = 9 |
| Interesting | removedEdgeCanBeAddedAgain | setUpCity | remove D-E, then addEdge("E", "D", 2) | true (new again); edgeCount = 9; Dijkstra A→E = 10.0 |
| Interesting | dfsSplitsAComponentWhenABridgeIsBlocked | path A-B-C | removeEdge("B", "C") | before: connected; after: 2 components, A and C not connected |

### containsVertex(T), hasEdge(T, T), getWeight(T, T)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | containsVertexForExistingMissingAndNull | setUpCity | "A"; "Z"; null | true; false; false |
| Standard | addVertexAndEdgesUpdateCounts | setUpCity | getWeight("B", "A") | 4.0 |
| Limit | weightOfAVertexToItselfIsZero | setUpCity | getWeight("C", "C") | 0.0 |
| Limit | hasEdgeIsFalseForNonAdjacentAndSameVertex | setUpCity | hasEdge(A, F); hasEdge(A, A); hasEdge(A, Z) | false; false; VertexNotFoundException |
| Limit | getWeightOfNonAdjacentIsInfiniteAndMissingVertexThrows | setUpCity | getWeight(A, F); getWeight(Z, A) | +∞; VertexNotFoundException |
| Interesting | removeEdgeBlocksTheRoad | setUpCity | getWeight(D, E) after removing D-E | +∞ |

### getAdjacent(T)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | getAdjacentListsTheNeighbours | setUpCity | getAdjacent("D") | 4 neighbours: B, C, E, F |
| Limit | getAdjacentOfIsolatedVertexIsEmpty | setUpDisconnected | getAdjacent("I"); getAdjacent("Z") | empty list; VertexNotFoundException |
| Interesting | getAdjacentForgetsARemovedEdge | setUpCity | remove D-F, then getAdjacent("D") and getAdjacent("F") | D has 3 neighbours without F; F no longer lists D (both directions removed) |

### getVertices(), getEdges(), vertexCount(), edgeCount()

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | getVerticesKeepsTheInsertionOrder | setUpCity | getVertices() | "ABCDEF" |
| Standard | getEdgesReturnsEveryEdgeOnce | setUpCity | getEdges() | 9 edges (each undirected edge once, not twice) |
| Limit | emptyGraphHasNoVerticesEdgesOrComponents | empty | counts and lists | vertexCount = 0, edgeCount = 0, empty lists, 0 components, Floyd-Warshall size 0, Kruskal weight 0 |
| Interesting | getEdgesKeepsTheWeightsAndFollowsRemovals | setUpCity | remove C-E (10), then getEdges() | 8 edges; sum of weights = 41 − 10 = 31 |

---

## 2. Algorithms (`GraphContractTest`, both representations)

### bfs(T)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | bfsComputesHopsOnTheHandComputedGraph | setUpCity | bfs("A") | hops A=0, B=1, C=1, D=2, E=2, F=3; reachedAll; order starts at A; path to F has 4 vertices |
| Limit | bfsFromAnIsolatedVertexOnlyReachesItself | setUpDisconnected | bfs("I") | order "I"; 1 reachable vertex; hops to A = −1 |
| Limit | bfsFromMissingVertexThrows | setUpCity | bfs("Z") | VertexNotFoundException |
| Interesting | bfsOnDisconnectedGraphReportsUnreachableVertices | setUpDisconnected | bfs("A") | not reachedAll; 6 reachable; G at −1; unreachable "GHI"; empty path to H |

### dfs()

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | dfsFindsTheConnectedComponents | setUpDisconnected | dfs() | 3 components; A–F connected; A–G not connected; 9 vertices visited |
| Limit | emptyGraphHasNoVerticesEdgesOrComponents | empty | dfs() | 0 components |
| Limit | dfsCountsAnIsolatedVertexAsItsOwnComponent | setUpDisconnected | dfs() | I is its own component, not connected to A, not on a cycle |
| Interesting | dfsDetectsCyclesAndBridges | triangle + tail | dfs() | hasCycle; A and C on a cycle, D not; exactly 1 bridge: C-D |
| Interesting | aTreeHasNoCycles | tree | dfs() | no cycle; 3 bridges (every edge of a tree) |
| Interesting | dfsSplitsAComponentWhenABridgeIsBlocked | path A-B-C | remove B-C, dfs() | 2 components |

### dijkstra(T)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | dijkstraMatchesTheHandComputedDistances | setUpCity | dijkstra("A") | A=0, B=3, C=2, D=8, E=10, F=13; path "ACBDEF" |
| Limit | dijkstraReportsInfiniteDistanceToUnreachableVertex | setUpDisconnected | dijkstra("A") | distance to G = +∞; I not reachable; empty path |
| Limit | dijkstraFromAVertexToItselfCostsZero | setUpCity | dijkstra("D") | distance to D = 0; path "D" |
| Limit | dijkstraFromMissingVertexThrows | setUpCity | dijkstra("Z") | VertexNotFoundException |
| Interesting | dijkstraUsesTheUpdatedWeightAfterCongestion | setUpCity | addEdge("D", "E", 20), dijkstra("A") | A→F = 14 (the route changes to D-F) |

### floydWarshall()

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | floydWarshallMatchesTheHandComputedDistances | setUpCity | floydWarshall() | size 6; A→F = F→A = 13; B→E = 7; C→C = 0; path A→F "ACBDEF" |
| Standard | floydWarshallPathRebuildsTheDijkstraRoute | setUpCity | getPath(A, F); getPath(A, A) | "ACBDEF"; "A" |
| Limit | floydWarshallMarksDisconnectedPairsAsInfinite | setUpDisconnected | floydWarshall() | A→H = +∞; I→A not reachable; G→H = 1; empty path A→G |
| Limit | emptyGraphHasNoVerticesEdgesOrComponents | empty | floydWarshall() | size 0 |
| Interesting | floydWarshallAgreesWithDijkstraOnEveryPair | setUpDisconnected | Floyd vs. Dijkstra from every vertex | equal distance for every pair (including +∞) |
| Interesting | floydWarshallAgreesWithDijkstraOnARandomGraph | random | Floyd vs. Dijkstra from every vertex | equal distance for all 900 pairs |

### primMST(T) and kruskalMST()

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | primAndKruskalMatchTheHandComputedTree | setUpCity | primMST("A"), kruskalMST() | both weigh 13 and are spanning trees; 5 edges; contains B-C and B-D; not A-B |
| Limit | mstOfASingleVertexHasNoEdges | one vertex | primMST("A"), kruskalMST() | 0 edges; spanning tree; 1 tree |
| Limit | emptyGraphHasNoVerticesEdgesOrComponents | empty | kruskalMST() | weight 0 |
| Limit | primFromMissingVertexThrows | setUpCity | primMST("Z") | VertexNotFoundException |
| Interesting | primAndKruskalHaveTheSameCostWithTiedWeights | complete K4 | primMST("Z"), kruskalMST() | both cost 3 with 3 edges (the trees may differ) |
| Interesting | mstOfADisconnectedGraphIsAForest | setUpDisconnected | primMST("A"), kruskalMST() | both weigh 14; 3 trees; not a spanning tree; 6 edges |

---

## 3. `UnionFind` (`UnionFindTest`)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | everyElementStartsInItsOwnSet | six singletons | find(i) for i = 0..5 | count = 6; find(i) = i; 0 and 1 not connected |
| Standard | unionJoinsTwoSetsAndIsTransitive | six singletons | union(0, 1), union(1, 2) | both true; 0 and 2 connected; 0 and 3 not; count = 4 |
| Limit | indexOutOfRangeThrows | six singletons | find(6); union(−1, 0); new UnionFind(−1) | IndexOutOfBoundsException ×2; IllegalArgumentException |
| Interesting | unionOfElementsAlreadyTogetherReturnsFalse | six singletons | union(0,1), union(1,2), union(2,0) | the last one returns false (Kruskal would close a cycle); count stays 4 |
| Interesting | longChainEndsInASingleSet | 1,000 elements | union(i − 1, i) for i = 1..999 | count = 1; find(999) = find(0) (path compression keeps it fast) |

---

## 4. Use of the graph in the SGMMS

### `RoadNetworkAnalyzer` — RF29, RF30, RF31 (`RoadNetworkAnalyzerTest`, 16 cases)

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | rf29_everyWalkableCellIsAVertexAndEveryAdjacentPairAnEdge | ring3x3 | new RoadNetworkAnalyzer(map, (0,0)) | 8 vertices (the obstacle is not one) and 8 roads, equal in lists and matrix; default weight 1 |
| Standard | rf29_routesFromJsonSetTheBaseDistanceOfEachRoad | open3x3 + routes | route (0,0)-(1,0) distance 4 | weight 4 in the lists and in the matrix |
| Interesting | rf29_routeBetweenNonAdjacentZonesAddsAnEdge | open3x3 + routes | route (0,0)-(2,0) distance 1.5 | a new edge (13 roads); least-cost route (0,0)→(2,0) = 1.5 |
| Limit | rf29_routeThatReferencesAMissingZoneIsRejected | ring3x3 + routes | route to the obstacle (1,1) | InvalidMapException "zona inexistente" |
| Standard | rf29_weightIsBaseDistanceTimesCongestionInBothRepresentations | open3x3 + routes | base 4, congestion factor 2 | weight 8 in both representations |
| Interesting | rf29_congestionGrowsWithTheVehiclesInTheZone | open3x3 | 2 vehicles in the same 3 × 3 zone, then none | factor 1 + 0.5 × 2 = 2.0 in both representations; back to 1.0 without vehicles |
| Standard | rf30_connectedMapIsValidAndCoverageGivesHopsFromTheCentre | open3x3 | validateMap, getHopsFromCenter | valid; hops to (0,0) = 0, to (2,2) = 4; coverage 100 % |
| Limit | rf30_unreachableZoneIsRejectedNamingTheVertex | island | validateMap | InvalidMapException naming (3,0); not connected |
| Limit | rf30_coverageOfAMapWithAnUnreachableZone | island | getHopsFromCenter, getCoveragePercentage | hops to (3,0) = −1, to (1,0) = 1; coverage 2/3 = 66.7 % |
| Standard | rf31_blockingARoadSplitsTheMapAndUnblockingJoinsIt | line1x4 | block, then unblock (1,0)-(2,0) | 2 components and no route (0,0)→(3,0); then 1 component and the route is back |
| Limit | rf31_blockingAMissingRoadIsRejected | ring3x3 | block (0,0)-(1,1) | InvalidMapException |
| Interesting | rf31_incidentInAComponentWithoutAvailableVehiclesIsReported | line1x4, (1,0)-(2,0) blocked | incidents at (1,0) and (3,0); the only vehicle on the right is EN_ROUTE | only the incident at (3,0) is isolated |
| Standard | rf31_detectsWhetherTheRoadNetworkHasCycles | ring3x3 / line1x4 | hasCycles | true / false |
| Interesting | rf31_cellOnACycleWhereTwoMovingRoutesConvergeIsARiskPoint | ring3x3 | two EN_ROUTE routes ending at (2,0); one AVAILABLE vehicle with a route | exactly one risk point: (2,0) (parked vehicles do not count) |
| Limit | rf31_sharedCellOutsideAnyCycleIsNotARiskPoint | line1x4 | two EN_ROUTE routes sharing (2,0) | no risk point (no cycle) |
| Interesting | rf31_accidentDetectorTreatsRiskPointsAsCriticalCrossings | ring3x3 | AccidentDetector with and without the network | with the network: 1 report RISKY_ROUTE_CROSSING at (2,0); without it: none |

### Dispatch with Dijkstra and the Floyd-Warshall matrix — RF32, RF33 (`DispatchRoutingTest`, `ResponseTimeMatrixTest`)

| Kind | Class / method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | DispatchRoutingTest.assignVehicle_withNetwork_setsLeastCostRouteFromVehicleToIncident | walled city | assign AMB-NEAR to an accident at (2,2) | planned route of 5 cells from (0,4) to (2,2); route cost 4 |
| Standard | DispatchRoutingTest.suggestVehicle_withNetwork_picksSmallestPrecomputedDistance | walled city | suggestVehicle | AMB-NEAR (graph distance 4), not AMB-FAR (Manhattan 2, graph 10) |
| Limit | DispatchRoutingTest.assignVehicle_unreachableIncident_isRejectedAndNothingChanges | walled city, road (2,3)-(2,4) blocked | assign | InvalidAssignmentException; vehicle AVAILABLE; no record |
| Limit | DispatchRoutingTest.suggestVehicle_noVehicleCanReachTheIncident_returnsNull | same | suggestVehicle | null |
| Interesting | DispatchRoutingTest.assignVehicle_congestedRoad_routeCostUsesCongestedWeights | walled city, factor 3 on (2,4)-(2,3) | assign AMB-NEAR | route cost 6 (1 + 1 + 3 + 1) |
| Interesting | DispatchRoutingTest.assignVehicle_farVehicle_recordIsWastefulAgainstFloydOptimum | walled city | assign AMB-FAR | cost 10, optimum 4, wasteful |
| Standard | ResponseTimeMatrixTest.getResponseTime_zoneBehindTheWall_followsTheGraphNotTheStraightLine | walled city | getResponseTime((2,2)) | 8 |
| Limit | ResponseTimeMatrixTest.getResponseTime_isolatedZone_isInfinite | (2,3)-(2,4) blocked | getResponseTime((2,2)) | +∞ |
| Limit | ResponseTimeMatrixTest.getDistance_obstacleOrOutside_throwsInvalidPosition | walled city | obstacle, (9,9), null | InvalidPositionException |
| Interesting | ResponseTimeMatrixTest.getDistance_everyPair_equalsDijkstra | walled city | every pair | Floyd-Warshall = Dijkstra (regression) |
| Interesting | ResponseTimeMatrixTest.blockRoad_matrixIsRecomputedOnceAndUsesTheDetour | walled city | block (0,1)-(0,2), query twice | detour 12; Floyd-Warshall ran only twice in total |
| Interesting | ResponseTimeMatrixTest.getDistance_repeatedQueries_doNotRecompute | walled city | 50 queries | 1 computation (O(1) per query) |

### Emergency corridors with Prim and Kruskal — RF34 (`EmergencyCorridorGraphTest`, `EmergencyCorridorServiceTest`, `CityMapCongestionTest`)

| Kind | Class / method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | EmergencyCorridorGraphTest.primAndKruskal_weightedNetwork_sameMinimumCost | weighted 3 × 2 | getPrimCost, getKruskalCost | 9 and 9 |
| Standard | EmergencyCorridorServiceTest.getEmergencyCorridors_open2x2Map_returnsThreeRoadsConnectingAllVertices | open 2 × 2 | getEmergencyCorridors | 3 roads, cost 3, all 4 cells connected |
| Limit | EmergencyCorridorGraphTest.singleCell_noCorridorsAndCostZero | 1 cell | getEmergencyCorridors | 0 roads, cost 0 |
| Limit | EmergencyCorridorServiceTest.getEmergencyCorridors_disconnectedMap_throwsInvalidMapException | map split by a wall | getEmergencyCorridors | InvalidMapException |
| Interesting | EmergencyCorridorGraphTest.tiedWeights_primAndKruskalStillAgreeOnCost | open 3 × 3, all weights 1 | both costs | 8 and 8, 8 roads |
| Interesting | EmergencyCorridorGraphTest.getCorridorCost_congestion_isIgnored | weighted 3 × 2, factor 10 on one road | getCorridorCost | still 9 (base distances) |
| Interesting | EmergencyCorridorGraphTest.blockRoad_corridorsAreRecomputedWithoutIt | weighted 3 × 2, block a corridor of cost 1 | both costs | 12 and 12; the blocked road is not a corridor |
| Standard | CityMapCongestionTest.applyCongestion_isUsedByTheRoadNetwork | open 2 × 2 | factor 5 on (0,0)-(1,0) | weight 5; Dijkstra avoids it (cost 3) |
| Limit | CityMapCongestionTest.applyCongestion_factorNotPositive_throwsAndKeepsTheFactor | open 2 × 2 | 0, −2, NaN | InvalidMapException ×3; factor still 1 |

### Routing score — RF35 (`ScoreRoutingTest`)

| Kind | Method | Inputs | Expected output |
|---|---|---|---|
| Standard | optimalVehicle_addsRoutingBonus | HIGH resolved in 30 s, cost 4 = optimum 4 | 100 + 20 + 10 = 130 |
| Standard | wastefulVehicle_appliesResourcePenalty | cost 10, optimum 4 | 100 + 20 − 15 = 105 |
| Limit | costExactlyAtWasteRatio_isNotPenalized | cost 6 = 1.5 × 4 | no penalty, 120 |
| Limit | dispatchRecord_zeroOptimum_vehicleAlreadyThere | cost 0, optimum 0 | optimal, not wasteful |
| Limit | recordOfAnotherIncident_throwsAndKeepsScore | record of I2 for I1 | InvalidScoreException; score 0 |
| Interesting | estimatedAttentionTimeOverMaximum_losesTimeBonus | dispatched at 50 s with cost 20 (estimate 70 s > 60 s) | no time bonus: 100 + 10 = 110 |

---

## 5. System test (`SimulationSystemTest`)

`SimulationSystem` builds every component from the JSON files, so these tests run the whole model together: load, BFS validation, incident structures, Floyd-Warshall suggestion, Dijkstra route, movement cycle by cycle, congestion, resolution, score, DFS, Prim/Kruskal, indicators, events and the operator's stack.

| Kind | Method | Scenario | Inputs | Expected output |
|---|---|---|---|---|
| Standard | fullCycle_accidentDispatchedByGraphRoutedResolvedAndScored | walled city (JSON) | report accident at (2,2), dispatchNext, tick until attended, resolve | AMB-NEAR sent with route cost 4; attention starts after 4 ticks; 130 points; indicators: 0 incidents, 3 available, coverage 100 %; events published |
| Standard | bundledFiles_loadAndAttendAFireEndToEnd | bundled city | fire at (4,4) | BOM-02 is sent (2 roads away); 70 + 20 + 10 = 100 points; structures consistent |
| Limit | fromFiles_disconnectedCity_isRejected | map split by a wall | fromFiles | InvalidMapException |
| Limit | tick_vehicleIsStillOnTheWayBeforeTheEndOfTheRoute | walled city | 3 ticks | still EN_ROUTE at (2,3); incident PENDING; clock = 3 |
| Interesting | wastefulManualDispatch_appliesResourcePenalty | walled city | assign AMB-FAR | 10 ticks to arrive; 105 points |
| Interesting | blockedRoad_isolatedIncidentIsReportedAndCannotBeDispatchedUntilUnblocked | walled city | block (2,3)-(2,4), report, dispatch, unblock, dispatch | isolated incident; InvalidAssignmentException; coverage < 100 %; after unblocking it is dispatched |
| Interesting | corridors_primAndKruskalAgreeAndFollowBlockedRoads | walled city | costs before and after blocking a ring road | 17 and 17; equal afterwards; the blocked road is not a corridor |
| Interesting | tick_updatesTheCongestionOfTheRoadsAroundTheVehicles | walled city | one tick | weight of (0,0)-(1,0) = 1.5 |
| Standard | operator_movesFromTheMonitoringCenterAndUndoes | walled city | move RIGHT, undo | back at the center (0,0) |

Load-time validation and graph indicators are also covered by `ConfigNetworkValidationTest` (6 cases: default and explicit center, unreachable zones named in the message, a route that crosses the wall, center on an obstacle, malformed center) and `IndicatorNetworkTest` (7 cases: full coverage and average response time, response time per zone, lower coverage and unreachable incident after a block, no incidents, null network or matrix, no network data, the basic refresh of RF-13 unchanged).

---

## 6. Graph features on the screens (`RoadBlockActionsTest`, `MonitoringGraphIndicatorsTest`)

The screens are JavaFX, so the logic they show is kept in classes without JavaFX and tested here.

### Blocking roads from the Traffic Map — RF31 (`RoadBlockActionsTest`, walled city)

| Kind | Method | Inputs | Expected output |
|---|---|---|---|
| Standard | block_gateRoad_reportsTwoComponentsAndTheIsolatedIncident | accident at (2,2), block (2,3)-(2,4) | road blocked; "2 componentes"; the accident is listed as isolated |
| Standard | unblock_afterBlocking_joinsTheCityAgain | unblock (2,4)-(2,3) (reversed order) | road open; "1 componente"; every incident has a vehicle |
| Interesting | block_roadOfACycle_keepsTheCityConnected | block (0,1)-(0,2), a road of the outer ring | still "1 componente" (the cycle keeps the city connected) |
| Interesting | block_twice_saysItWasAlreadyBlocked | block the same road twice | "ya estaba bloqueada", nothing changes |
| Limit | unblock_roadThatIsOpen_saysItWasNotBlocked | unblock an open road | "no estaba bloqueada" |
| Limit | block_cellsThatAreNotARoad_isRejected | (0,0) and (2,2) | InvalidMapException |
| Limit | block_withoutSimulation_asksToLoadIt | no simulation | InvalidMapException |

### Graph indicators of the Monitoring Center — RF30, RF33a (`MonitoringGraphIndicatorsTest`)

| Kind | Method | Inputs | Expected output |
|---|---|---|---|
| Standard | graphValues_connectedCity_coverageResponseTimeAndUnreachable | coverage 100, average 6.0, 0 unreachable | "100.0 %", "6.0 s", "0" |
| Interesting | graphValues_decimalsAreRoundedToOnePlaceWithDot | coverage 16/18, average 12.25, 1 unreachable | "88.9 %", "12.3 s", "1" |
| Limit | graphValues_withoutGraphData_showsZeros | indicators of RF-13 only | "0.0 %", "0.0 s", "0" |
| Limit | emptyGraphValues_noSimulationLoaded_showsDashes | no shared simulation | a dash per indicator |
| Limit | graphValues_nullIndicators_throws | null | IllegalArgumentException |
