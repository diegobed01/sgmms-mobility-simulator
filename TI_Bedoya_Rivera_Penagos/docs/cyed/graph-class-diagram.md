# Class diagram material — Delivery 2 (graph)

Material to draw the Delivery 2 part of the class diagram in Visual Paradigm. The PlantUML below lists the new classes, their main attributes and methods, and their relationships. It can be pasted into any PlantUML viewer to see the layout first.

Relationship legend: `<|--` inheritance, `<|..` realization (implements), `*--` composition, `o--` aggregation, `-->` association, `..>` dependency (uses / creates).

```plantuml
@startuml
skinparam classAttributeIconSize 0
hide empty members

package model.structures {
  interface "IGraph<T>" as IGraph {
    +addVertex(v: T): boolean
    +containsVertex(v: T): boolean
    +addEdge(u: T, v: T, w: double): boolean
    +removeEdge(u: T, v: T): boolean
    +hasEdge(u: T, v: T): boolean
    +getWeight(u: T, v: T): double
    +getAdjacent(v: T): LinkedList<T>
    +getVertices(): LinkedList<T>
    +getEdges(): LinkedList<Edge<T>>
    +vertexCount(): int
    +edgeCount(): int
    +bfs(s: T): BfsResult<T>
    +dfs(): DfsResult<T>
    +dijkstra(s: T): ShortestPaths<T>
    +floydWarshall(): DistanceMatrix<T>
    +primMST(s: T): MinimumSpanningTree<T>
    +kruskalMST(): MinimumSpanningTree<T>
  }

  abstract class "Graph<T>" as Graph {
    -indexOf: HashTable<T, Integer>
    -vertices: Object[]
    -vertexCount: int
    -edgeCount: int
    #{abstract} onVertexAdded(index: int)
    #{abstract} putEdge(u: int, v: int, w: double): boolean
    #{abstract} deleteEdge(u: int, v: int): boolean
    #{abstract} weightAt(u: int, v: int): double
    #{abstract} arcsFrom(u: int): LinkedList<Arc>
  }

  class "AdjacencyListGraph<T>" as ListGraph {
    -adjacency: LinkedList<Arc>[]
  }

  class "AdjacencyMatrixGraph<T>" as MatrixGraph {
    -weights: double[][]
  }

  class Arc {
    target: int
    weight: double
  }

  class UnionFind {
    -parent: int[]
    -rank: int[]
    -count: int
    +UnionFind(n: int)
    +find(x: int): int
    +union(a: int, b: int): boolean
    +connected(a: int, b: int): boolean
    +count(): int
    +size(): int
  }

  class "Edge<T>" as Edge {
    -source: T
    -target: T
    -weight: double
  }
  class "BfsResult<T>" as BfsResult
  class "DfsResult<T>" as DfsResult
  class "ShortestPaths<T>" as ShortestPaths
  class "DistanceMatrix<T>" as DistanceMatrix
  class "MinimumSpanningTree<T>" as MST

  class "LinkedList<T>" as LinkedList
  class "Queue<T>" as Queue
  class "Stack<T>" as Stack
  class "PriorityQueue<T>" as PriorityQueue
  class "HashTable<K,V>" as HashTable
}

package model {
  class RoadNetworkAnalyzer {
    +CONGESTION_STEP: double = 0.5
    -monitoringCenter: Position
    -graph: AdjacencyListGraph<Position>
    -matrix: AdjacencyMatrixGraph<Position>
    -roads: HashTable<Road, Road>
    -blocked: HashTable<Road, Road>
    -topologyVersion: int
    -revision: int
    +updateCongestion(vehicles: LinkedList<Vehicle>)
    +validateMap()
    +getCoveragePercentage(): double
    +getHopsFromCenter(p: Position): int
    +blockRoad(a: Position, b: Position)
    +unblockRoad(a: Position, b: Position)
    +getComponents(): LinkedList<LinkedList<Position>>
    +findIsolatedIncidents(i: LinkedList<Incident>, v: LinkedList<Vehicle>): LinkedList<Incident>
    +findRiskPoints(v: LinkedList<Vehicle>): LinkedList<Position>
    +findLeastCostRoute(o: Position, d: Position): LeastCostRoute
  }

  class Road {
    -from: Position
    -to: Position
    -baseDistance: double
    -congestionFactor: double
    +getWeight(): double
  }

  class ResponseTimeMatrix {
    +RESPONSE_SPEED: double = 1.0
    -distances: DistanceMatrix<Position>
    -computedRevision: int
    +getDistance(from: Position, to: Position): double
    +getResponseTime(zone: Position): double
  }

  class EmergencyCorridorService {
    -layerVisible: boolean
    -prim: MinimumSpanningTree<Position>
    -kruskal: MinimumSpanningTree<Position>
    +getEmergencyCorridors(): LinkedList<Road>
    +getPrimCost(): double
    +getKruskalCost(): double
    +setLayerVisible(visible: boolean)
  }

  class DispatchRecord {
    +WASTE_RATIO: double = 1.5
    -incidentId: String
    -vehicleId: String
    -route: LinkedList<Position>
    -routeCost: double
    -optimalCost: double
    +getEstimatedAttentionTime(): double
    +isOptimal(): boolean
    +isWasteful(): boolean
  }

  class DispatchManager {
    -dispatches: HashTable<String, DispatchRecord>
    +setRoadNetwork(n: RoadNetworkAnalyzer)
    +suggestVehicle(incidentId: String): Vehicle
    +assignVehicle(vehicleId: String, incidentId: String, confirmed: boolean): boolean
    +getDispatchRecord(incidentId: String): DispatchRecord
  }

  class VehicleCandidateOrder
  class ScoreCalculator {
    +ROUTING_BONUS: int = 10
    +RESOURCE_PENALTY: int = 15
    +calculateScore(i: Incident, o: Operator, d: DispatchRecord): ScoreResult
  }

  class ConfigLoader {
    +loadAll(map: String, routes: String, vehicles: String): SimulationConfig
  }
  class SimulationConfig
  class IndicatorService {
    +refresh(i, v, score, network: RoadNetworkAnalyzer, matrix: ResponseTimeMatrix)
    +getZoneResponseTime(zone: Position): double
  }
  class Indicators {
    -coveragePercentage: double
    -averageResponseTime: double
    -unreachableIncidents: int
  }
  class CityMap {
    +applyCongestion(a: Position, b: Position, factor: double)
    +getCongestionFactor(a: Position, b: Position): double
  }

  class SimulationSystem {
    +fromFiles(map: String, routes: String, vehicles: String): SimulationSystem
    +reportIncident(...): Incident
    +dispatchNext(): Incident
    +tick()
    +resolve(incidentId: String): ScoreResult
    +refreshIndicators(): Indicators
  }
}

IGraph <|.. Graph
Graph <|-- ListGraph
Graph <|-- MatrixGraph
Graph *-- HashTable : indexOf
ListGraph *-- LinkedList : adjacency lists
ListGraph *-- Arc
Graph ..> Queue : BFS
Graph ..> Stack : DFS
Graph ..> PriorityQueue : Dijkstra, Prim, Kruskal
Graph ..> UnionFind : Kruskal
Graph ..> BfsResult
Graph ..> DfsResult
Graph ..> ShortestPaths
Graph ..> DistanceMatrix
Graph ..> MST
MST o-- Edge

RoadNetworkAnalyzer *-- ListGraph : graph
RoadNetworkAnalyzer *-- MatrixGraph : matrix
RoadNetworkAnalyzer *-- "*" Road
RoadNetworkAnalyzer --> CityMap
ResponseTimeMatrix --> RoadNetworkAnalyzer
ResponseTimeMatrix o-- DistanceMatrix
EmergencyCorridorService --> RoadNetworkAnalyzer
EmergencyCorridorService o-- MST
DispatchManager --> RoadNetworkAnalyzer
DispatchManager *-- ResponseTimeMatrix
DispatchManager *-- "*" DispatchRecord
DispatchManager ..> VehicleCandidateOrder
VehicleCandidateOrder --> ResponseTimeMatrix
ScoreCalculator ..> DispatchRecord
ConfigLoader ..> SimulationConfig : creates
SimulationConfig *-- RoadNetworkAnalyzer
IndicatorService ..> RoadNetworkAnalyzer
IndicatorService --> ResponseTimeMatrix
IndicatorService *-- Indicators

SimulationSystem *-- RoadNetworkAnalyzer
SimulationSystem *-- DispatchManager
SimulationSystem *-- EmergencyCorridorService
SimulationSystem *-- IndicatorService
SimulationSystem *-- ScoreCalculator
SimulationSystem ..> ConfigLoader
@enduml
```

**Notes for the diagram**

- `Arc` is a `protected static` nested class of `Graph<T>`; it can be drawn inside `Graph` or as a small separate class.
- `SimulationSystem` also owns `VehicleManager`, `IncidentManager`, `Operator`, `SimulationClock` and `SimulationEventQueue` (classes already in the Delivery 1 diagram); only the new relationships are listed above.
- `DispatchManager`, `ScoreCalculator`, `ScoreResult`, `IndicatorService`, `Indicators`, `CityMap` and `ConfigLoader` already exist in the diagram; they only gain the attributes and methods shown here.
