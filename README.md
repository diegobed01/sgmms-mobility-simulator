# SGMMS – Mobility & Safety Monitoring Simulator

> 🇪🇸 *Versión en español más abajo.*

A desktop simulation for a city's emergency monitoring center, built as a prototype for the municipality of Palmira, Colombia. Incidents (accidents, robberies and fires) appear on a 2D city map. The operator decides which vehicle to send (police cars, ambulances or fire trucks) and earns points based on how serious the incident was and how fast it was handled.

<!-- Add a screenshot here: drag an image into this file while editing it on GitHub -->
<!-- ![SGMMS screenshot](docs/screenshot.png) -->

## Highlights
- **Custom data structures only.** No `ArrayList`, `HashMap`, `PriorityQueue` or other Java collections: we wrote our own generic linked list, stack, queue, hash table, priority queue (min-heap), binary search tree, graph and union-find.
- **The city is a weighted graph.** Each road segment costs *distance × congestion*, and the graph exists in two synchronized versions (adjacency list and adjacency matrix).
- **Graph algorithms with a real job:**
  - **Dijkstra** finds the route for each dispatched vehicle.
  - **Floyd-Warshall** precomputes response times per zone for the live dashboard.
  - **BFS** checks that every zone can be reached when a map is loaded.
  - **DFS** finds isolated areas when a road is blocked.
  - **Prim & Kruskal** build emergency corridors.
- **480+ unit tests** with JUnit 5, written test-first (TDD), with quality metrics tracked on every iteration.
- **Team workflow** with Gitflow (`main` / `develop` / `feat/*`) and pull requests.

## Tech stack
Java 17 · JavaFX · Maven · JUnit 5 · JaCoCo

## Run it
Requires JDK 17+ and Maven.

```bash
mvn clean compile     # build
mvn test              # run unit tests
mvn javafx:run        # launch the app
```

## Project structure
```
src/main/java/
├── model/          domain logic (incidents, vehicles, dispatch, simulation, graph analysis)
│   └── structures/ custom data structures and graph implementations
├── controller/     JavaFX controllers
├── view/           map and tree renderers
└── exceptions/     custom exceptions
docs/               requirements, user stories, ADTs, complexity analysis, test design
```

## Team
- **Diego Bedoya**
- Martín Rivera
- Juan David Penagos

Built for Universidad Icesi (Algorithms & Programming II, Discrete Structures I, Software Engineering II), 2026.

---

## 🇪🇸 Español

Simulador de escritorio para un centro de monitoreo de emergencias, hecho como prototipo para la Alcaldía de Palmira. Los incidentes (accidentes, robos e incendios) aparecen en un mapa 2D. El operador despacha patrullas, ambulancias o bomberos y gana puntos según la gravedad del incidente y la rapidez de la atención.

Todas las estructuras de datos son propias, y la ciudad se modela como un grafo ponderado. Las rutas, los tiempos de respuesta y los corredores de emergencia se calculan con Dijkstra, Floyd-Warshall, BFS/DFS, Prim y Kruskal. El proyecto tiene más de 480 pruebas unitarias hechas con TDD y usa Gitflow.
