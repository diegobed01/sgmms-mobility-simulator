# SGMMS — Sistema de Gestión y Monitoreo de Movilidad y Seguridad

Tarea Integradora 2026-2 · Universidad Icesi
**Algoritmos y Programación II · Computación y Estructuras Discretas I · Ingeniería de Software II**

## Descripción del proyecto

Prototipo en Java para la Alcaldía de Palmira. Un operador municipal observa un mapa 2D de la ciudad, atiende los incidentes que se generan durante la simulación (accidentes, robos e incendios) y asigna vehículos de atención (patrullas, ambulancias y camiones de bomberos). Gana puntos según la gravedad y la rapidez de la atención.

## Integrantes

| Nombre | Código |
|---|---|
| _Nombre_ Bedoya | A00XXXXXX |
| _Nombre_ Rivera | A00XXXXXX |
| _Nombre_ Penagos | A00XXXXXX |

## Tecnologías

Java 17 · Maven · JUnit 5 · JaCoCo · JavaFX (vista, APO II)

## Cómo ejecutar

```bash
mvn clean compile                          # compilar
mvn test                                   # pruebas unitarias
mvn test surefire-report:report-only       # reporte HTML -> target/reports/surefire.html
mvn javadoc:javadoc                        # Javadoc (incluye complejidades)
```

## Estructura

```
src/main/java/
├── exceptions/          excepciones propias
└── model/               dominio (IncidentManager, VehicleManager, DispatchManager, Operator...)
    └── structures/      estructuras propias: LinkedList, Stack, Queue, HashTable, PriorityQueue, BinarySearchTree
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

Documentación: [TADs](docs/cyed/TADs.md) · [Complejidad](docs/cyed/complejidad.md) · [BST vs Heap](docs/cyed/comparacion-bst-vs-heap.md) · [Método de ingeniería](docs/cyed/metodo-ingenieria.md) · [Diseño de pruebas](docs/cyed/diseño-pruebas-unitarias-cyed.md)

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

> **Nota:** las iteraciones 1 a 4 se midieron de forma retroactiva. Las pruebas unitarias de cada estructura se ejecutaron sobre su código, que no cambió después del commit en el que se agregó. La iteración 5 corresponde al commit que completa la entrega: implementa `Stack`, integra las estructuras al modelo y agrega las pruebas de integración.

| Iteración | Commit SHA | Contenido | Pruebas | Fallos | Densidad de fallos | Confiabilidad | Completitud |
|---|---|---|---|---|---|---|---|
| 1 | `xxxxxxx` | LinkedList | 8 | 0 | 0.0000 | 1.0000 | 1.00 |
| 2 | `xxxxxxx` | + HashTable | 15 | 0 | 0.0000 | 1.0000 | 1.88 |
| 3 | `xxxxxxx` | + BinarySearchTree | 19 | 0 | 0.0000 | 1.0000 | 2.38 |
| 4 | `xxxxxxx` | + Queue | 26 | 0 | 0.0000 | 1.0000 | 3.25 |
| 5 | `xxxxxxx` | + Stack, PriorityQueue integrada, RF21–RF28 e integración | 63 | 0 | 0.0000 | 1.0000 | 7.88 |
