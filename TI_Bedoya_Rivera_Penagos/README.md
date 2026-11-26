# SGMMS — Sistema de Gestión y Monitoreo de Movilidad y Seguridad

Tarea Integradora 2026-2 · Universidad Icesi
**Algoritmos y Programación II · Computación y Estructuras Discretas I · Ingeniería de Software II**

## Descripción del proyecto

Prototipo en Java para la Alcaldía de Palmira. Un operador municipal observa un mapa 2D de la ciudad, atiende los incidentes que se generan durante la simulación (accidentes, robos e incendios) y asigna vehículos de atención (patrullas, ambulancias y camiones de bomberos). Gana puntos según la gravedad y la rapidez de la atención.

## Integrantes

| Nombre |
|---|
| Diego Bedoya |
| Martin Rivera |
| Juan David Penagos |

## Tecnologías

Java 17 · Maven · JUnit 5 · JaCoCo · JavaFX (vista, APO II)

## Cómo ejecutar

```bash
mvn clean compile                          # compilar
mvn test                                   # pruebas unitarias
mvn test surefire-report:report-only       # reporte HTML -> target/reports/surefire.html
mvn javadoc:javadoc                        # Javadoc (incluye complejidades)
mvn javafx:run                             # interfaz gráfica
```

La interfaz es una sola ventana: arriba los controles de la simulación (iniciar, pausar, guardar, cargar) y los indicadores en vivo; a la izquierda el menú con los tres escenarios (Centro de Monitoreo, Mapa y despacho, Panel de incidentes) y las herramientas (vehículos, estadísticas, árbol de incidentes). En el Mapa, el panel de la derecha permite atender, asignar, iniciar y resolver incidentes mientras se ven los vehículos moverse.

## Estructura

```
src/main/java/
├── exceptions/          excepciones propias
└── model/               dominio (IncidentManager, VehicleManager, DispatchManager, Operator...)
    └── structures/      estructuras propias: LinkedList, Stack, Queue, HashTable, PriorityQueue, BinarySearchTree,
                         IGraph, Graph, AdjacencyListGraph, AdjacencyMatrixGraph, UnionFind
src/test/java/
└── model/               pruebas de integración
    └── structures/      pruebas de cada estructura
docs/
├── cyed/                TADs, complejidad, BST vs heap, método de ingeniería, diseño de pruebas (CyED I)
└── ...                  requerimientos, historias de usuario, PESTLE, diagramas (Ingesoft II / APO II)
```

## Estructuras de datos (CyED I, Entrega 1)

Todas son genéricas y propias; no se usa `ArrayList`, `LinkedList`, `HashMap`, `PriorityQueue`, `Stack` ni `ArrayDeque` de Java. Toda estructura lineal interna se construye sobre la `LinkedList<T>` propia.

| Estructura | Uso en el SGMMS | RF |
|---|---|---|
| `Stack<Movement>` | Historial de movimientos del operador y deshacer (U) — `Operator` | RF21 |
| `Stack<OperatorAction>` | Última acción de gestión — `DispatchManager` | RF22 |
| `Queue<Incident>` | Cola de despacho: incidentes sin vehículo, en orden de llegada — `IncidentManager` | RF23 |
| `Queue<SimulationEvent>` | Cola de eventos para la interfaz — `SimulationEventQueue` | RF24 |
| `HashTable<String, Vehicle>` | Vehículos por ID — `VehicleManager` | RF25 |
| `HashTable<String, Incident>` | Incidentes por ID — `IncidentManager` | RF26 |
| `PriorityQueue<Incident>` | Incidente de mayor prioridad en O(1) — `IncidentManager` | RF27 |
| `PriorityQueue<Vehicle>` | Vehículo candidato — `DispatchManager.suggestVehicle` | RF28 |

## Grafo de la ciudad (CyED I, Entrega 2)

El mapa de Palmira tiene una representación dual (RF29): la matriz 2D para la vista y un grafo ponderado no dirigido para el análisis. Cada celda transitable es un vértice y cada tramo de vía es una arista con peso `distancia base × factor de congestión`. `IGraph<T>` tiene dos implementaciones, ambas genéricas y propias: listas de adyacencia sobre la `LinkedList` propia y matriz de adyacencia. Los seis algoritmos se escriben una sola vez en `Graph<T>`.

| Algoritmo / estructura | Uso en el SGMMS | Clase | RF |
|---|---|---|---|
| `AdjacencyListGraph` + `AdjacencyMatrixGraph` | Mapa como grafo, ambas representaciones sincronizadas | `RoadNetworkAnalyzer` | RF29 |
| BFS (`Queue` propia) | Valida al cargar el JSON que toda zona sea alcanzable desde el Centro de Monitoreo; cobertura y tramos desde el centro (indicador "Cobertura del centro" del Centro de Monitoreo) | `ConfigLoader`, `RoadNetworkAnalyzer` | RF30 |
| DFS iterativo (`Stack` propia, *low-links*) | Componentes con vías bloqueadas (botones "Bloquear vía" / "Desbloquear vía" del Mapa de Tráfico), incidentes aislados, ciclos y puntos de riesgo | `RoadNetworkAnalyzer`, `RoadBlockActions`, `AccidentDetector` | RF31 |
| Dijkstra (`PriorityQueue` propia como min-heap) | Ruta del vehículo despachado y su costo | `DispatchManager`, `DispatchRecord` | RF32 |
| Floyd-Warshall (matriz) | Tiempo de respuesta por zona en O(1) (indicadores "Tiempo medio de respuesta" e "Incidentes sin ruta" del Centro de Monitoreo) y vehículo candidato por distancia real | `ResponseTimeMatrix`, `IndicatorService` | RF33 |
| Prim y Kruskal (`UnionFind` propio) | Corredores de emergencia sobre distancias base | `EmergencyCorridorService` | RF34 |
| Puntuación por ruteo | Bonificación por enviar el vehículo óptimo y penalización por recurso | `ScoreCalculator` | RF35 |

`SimulationSystem` conecta todo el modelo (carga de JSON, despacho, movimiento por ciclos, congestión, puntaje, corredores e indicadores) y `SimulationSystemTest` lo prueba de punta a punta.

Documentación de la Entrega 2 (en inglés): [Engineering method](docs/cyed/graph-engineering-method.md) · [Graph and Union-Find ADTs](docs/cyed/graph-ADT.md) · [Complexity analysis](docs/cyed/graph-complexity.md) · [Unit test design](docs/cyed/graph-test-design.md) · [Class diagram material](docs/cyed/graph-class-diagram.md)

Documentación de la Entrega 1: [TADs](docs/cyed/TADs.md) · [Complejidad](docs/cyed/complejidad.md) · [BST vs Heap](docs/cyed/comparacion-bst-vs-heap.md) · [Método de ingeniería](docs/cyed/metodo-ingenieria.md) · [Diseño de pruebas](docs/cyed/diseño-pruebas-unitarias-cyed.md)

## Flujo de trabajo (Gitflow)

- `main`: línea base. Se actualiza en cada entrega con un Pull Request desde `develop`.
- `develop`: integración de funcionalidades.
- `feat/<nombre>`: una rama por funcionalidad (por ejemplo, `feat/stack` o `feat/dispatch-queue`).

## Indicadores de calidad

- **Densidad de errores-fallos** = total de fallos / total de pruebas
- **Confiabilidad** = 1 − densidad de fallos
- **Completitud** = casos de prueba / total de funcionalidades

Se reportan 15 commits por entrega. Cada iteración indica el SHA del commit en el que se midieron los indicadores; ese commit incluye las pruebas unitarias.

### Entrega 1 — CyED I

Funcionalidades evaluadas: RF21 a RF28 (8).


| Iteración | Commit SHA | Contenido | Pruebas | Fallos | Densidad de fallos | Confiabilidad | Completitud |
|---|---|---|---|---|---|---|---|
| 1 | `06757a2` | LinkedList | 8 | 0 | 0.0000 | 1.0000 | 1.00 |
| 2 | `76f794f` | + HashTable | 15 | 0 | 0.0000 | 1.0000 | 1.88 |
| 3 | `4e3d18c` | + BinarySearchTree | 19 | 0 | 0.0000 | 1.0000 | 2.38 |
| 4 | `c5b6e77` | + Queue | 26 | 0 | 0.0000 | 1.0000 | 3.25 |
| 5 | `91447b9` | + Stack, PriorityQueue integrada, RF21–RF28 e integración | 63 | 0 | 0.0000 | 1.0000 | 7.88 |

### Entrega 2 — CyED I

Funcionalidades evaluadas: RF29 a RF35 (7). Se reportan 15 commits de la Entrega 2 repartidos en el tiempo, desde la corrección de la suite de pruebas hasta la documentación final. Los conteos incluyen todas las pruebas del proyecto en ese commit, medidas con `mvn clean test`; **fallos = failures + errors** de Surefire. Las fallas que no son del grafo corresponden a funcionalidades de APO II que en ese momento seguían sin implementar. Las filas 🔴 son la fase roja de TDD (pruebas escritas antes de la implementación) y las 🟢 la fase verde.

| Iteración | Commit SHA | Contenido | Pruebas | Fallos | Densidad de fallos | Confiabilidad | Completitud |
|---|---|---|---|---|---|---|---|
| 1 | `6121172` | Corrección de compilación de toda la suite de pruebas | 190 | 36 | 0.1895 | 0.8105 | 27.14 |
| 2 | `291b70a` | AdjacencyMatrixGraph y suite de pruebas común del grafo | 246 | 36 | 0.1463 | 0.8537 | 35.14 |
| 3 | `f33e314` | Carga de mapa, rutas y vehículos desde JSON | 246 | 21 | 0.0854 | 0.9146 | 35.14 |
| 4 | `84546cc` | 🔴 Pruebas RF29–RF31 (grafo de la ciudad) | 262 | 36 | 0.1374 | 0.8626 | 37.43 |
| 5 | `635984b` | 🟢 RF29–RF31: cobertura BFS, componentes DFS y puntos de riesgo | 262 | 21 | 0.0802 | 0.9198 | 37.43 |
| 6 | `633d256` | 🔴 Pruebas RF32–RF35 (ruteo, Floyd-Warshall, corredores, puntaje) | 309 | 67 | 0.2168 | 0.7832 | 44.14 |
| 7 | `b350233` | 🟢 RF32–RF35: Dijkstra, Floyd-Warshall, Prim/Kruskal y puntaje | 309 | 15 | 0.0485 | 0.9515 | 44.14 |
| 8 | `2cf4dd8` | Ejecutor de operaciones (APO II) | 360 | 9 | 0.0250 | 0.9750 | 51.43 |
| 9 | `06f21aa` | Persistencia serializada y datos JSON (APO II) | 364 | 2 | 0.0055 | 0.9945 | 52.00 |
| 10 | `4116faa` | Pantallas de incidentes y escenarios (APO II) | 398 | 2 | 0.0050 | 0.9950 | 56.86 |
| 11 | `0a358a2` | 🔴 Pruebas de validación de red, indicadores y sistema completo | 411 | 24 | 0.0584 | 0.9416 | 58.71 |
| 12 | `6ec1674` | 🟢 Validación BFS al cargar, indicadores del grafo y `SimulationSystem` | 411 | 2 | 0.0049 | 0.9951 | 58.71 |
| 13 | `d08f2e2` | Javadoc de complejidad e indicadores (APO II) | 436 | 2 | 0.0046 | 0.9954 | 62.29 |
| 14 | `56b3e57` | Simulación compartida (APO II) | 456 | 1 | 0.0022 | 0.9978 | 65.14 |
| 15 | `1f17def` | Documentación de la Entrega 2 y pruebas adicionales del grafo | 488 | 1 | 0.0020 | 0.9980 | 69.71 |
