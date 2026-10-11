# Diseño de pruebas unitarias — CyED I, Entrega 1

Ubicación: `src/test/java/model/structures/` (estructuras) y `src/test/java/model/` (integración).
Ejecución: `mvn test`. Reporte HTML: `mvn test surefire-report:report-only` → `target/reports/surefire.html`.

## Escenarios

| Escenario | Clase de prueba | Descripción |
|---|---|---|
| setUp vacío | LinkedListTest, StackTest, QueueTest, HashTableTest | Estructura recién creada, vacía. |
| setUp heap | PriorityQueueTest | `PriorityQueue<Incident>` vacía con `IncidentPriorityOrder`. |
| setUp árbol | BinarySearchTreeTest | BST de enteros con 50, 30, 70, 20, 40, 60, 80. |
| setUp mapa 3x3 | OperatorTest | Mapa 3x3 con un obstáculo en (1,1); operador en (0,0). |
| setUp sistema | CyedIntegrationTest | Mapa 5x5 de vías, reloj en 0 s y cola de eventos conectada. Vehículos: PAT-01 (0,0), AMB-01 (4,4), AMB-02 (1,1), BOM-01 (2,2). |

## LinkedList (8 casos)

| Método de prueba | Entrada | Resultado esperado |
|---|---|---|
| newListIsEmpty | — | isEmpty = true, size = 0 |
| addFirstAndAddLastKeepOrder | addLast B, addFirst A, addLast C | first A, last C, get(1) B |
| removeLastElementUpdatesTail | [A, B], remove B, addLast C | last = C, size 2 |
| removeMissingReturnsFalse | [A], remove Z | false, size 1 |
| removeFirstOnEmptyThrows | lista vacía | EmptyStructureException |
| removeUntilEmptyResetsHeadAndTail | [A], removeFirst, addLast B | first = last = B |
| getOutOfRangeThrows | [A], get(1), get(-1) | IndexOutOfBoundsException |
| iteratorTraversesInOrder | [A, B, C] | "ABC" |

## Stack (6 casos)

| Método de prueba | Entrada | Resultado esperado |
|---|---|---|
| pushThenPeekReturnsLastPushed | push 1, 2 | peek = 2, size 2 |
| popFollowsLifoOrder | push 1, 2, 3 | pop 3, 2, 1, vacía |
| peekDoesNotRemove | push 7, peek | size 1 |
| popOnEmptyThrows | vacía | EmptyStructureException |
| peekOnEmptyThrows | vacía | EmptyStructureException |
| manyElements | 1000 push | size 1000, pop 999 |

## Queue (7 casos)

| Método de prueba | Entrada | Resultado esperado |
|---|---|---|
| dequeueFollowsFifoOrder | enqueue A, B, C | dequeue A, B, C |
| frontDoesNotRemove | A, B | front A, size 2 |
| dequeueOnEmptyThrows | vacía | EmptyStructureException |
| frontOnEmptyThrows | vacía | EmptyStructureException |
| enqueueAfterEmptyingWorks | A, dequeue, B | front B |
| removeFromMiddleKeepsOrder | A, B, C, remove B | dequeue A, C |
| removeLastThenEnqueueKeepsTail | A, B, remove B, C | dequeue A, C |

## HashTable (7 casos)

Ver la sección 8 de `metodo-ingenieria.md`. Incluye la **colisión** obligatoria ("Aa" y "BB" en el mismo bucket).

## PriorityQueue (7 casos)

| Método de prueba | Entrada | Resultado esperado |
|---|---|---|
| peekReturnsHighestSeverityWithoutRemoving | LOW, HIGH, MEDIUM | peek HIGH dos veces, size 3 |
| extractReturnsInPriorityOrder | LOW, HIGH, MEDIUM | HIGH, MEDIUM, LOW |
| **severityTieIsBrokenByAge** | HIGH t = 30, 0, 10 | se extraen en orden t = 0, 10, 30 |
| fullTieIsBrokenById | MEDIUM t = 40 "INC-10", "INC-9" | INC-9 primero |
| extractAndPeekOnEmptyThrow | vacía | EmptyStructureException |
| removeArbitraryElementKeepsHeapProperty | 20 incidentes, remove uno | las extracciones salen estrictamente en orden |
| growsBeyondInitialCapacity | 100 enteros | peek 99, size 100 |

## BinarySearchTree (4 casos)

| Método de prueba | Resultado esperado |
|---|---|
| maxIsRightmost | 80 |
| duplicatesAreRejected | insert(50) = false, size 7 |
| removeNodeWithTwoChildren | remove 50 → [80, 70, 60, 40, 30, 20] |
| removeLeafAndMissing | remove 20 = true, remove 999 = false |

## IncidentComparator (5 casos, RF-5)

Corresponden a los casos 1–5 del documento de diseño de pruebas RF-5: HIGH antes que LOW; MEDIUM entre HIGH y LOW; con igual gravedad gana el menor generationTime; con todo igual retorna 0; y generatedAt no influye.

## Operator — pila de movimientos (4 casos, RF21)

| Método de prueba | Entrada | Resultado esperado |
|---|---|---|
| validMoveIsPushed | RIGHT | posición (1,0), 1 movimiento |
| invalidMoveIsNotPushed | UP (fuera del mapa); RIGHT y luego DOWN (obstáculo) | InvalidMovementException; solo 1 movimiento apilado |
| undoRestoresPositionsInLifoOrder | RIGHT, RIGHT, DOWN, undo, undo | (2,0) y luego (1,0) |
| undoWithEmptyHistoryThrows | sin movimientos | EmptyStructureException; la posición no cambia |

## Integración — CyedIntegrationTest (15 casos)

| Método de prueba | Requisito | Resultado esperado |
|---|---|---|
| **generatedIncidentGoesToDispatchQueueAndMoveGoesToStack** | RT-10 | el incidente está al frente de la cola de despacho y el movimiento queda en la pila |
| dispatchQueueIsFifoWhileHeapIsBySeverity | RF23, RF27 | la cola da el primero en llegar (LOW) y el heap el más grave (HIGH) |
| assignmentLeavesDispatchQueueAndPushesAction | RF22, RF23 | sale de la cola, vehículo EN_ROUTE, última acción ASSIGN_VEHICLE |
| notConfirmedAssignmentChangesNothing | RF-7 | false y nada cambia |
| incompatibleVehicleIsRejectedWithoutChanges | RF-7 | IncompatibleVehicleTypeException y nada cambia |
| busyVehicleAndAssignedIncidentAreRejected | RF-7 | VehicleNotAvailableException / InvalidAssignmentException |
| unknownIdsThrowDomainExceptions | RF25, RF26 | VehicleNotFoundException / IncidentNotFoundException |
| **resolveKeepsHashAndTreeConsistent** | RT-10 | sigue en el hash como RESOLVED, sale del BST y del heap, `isConsistent()` = true |
| suggestVehiclePrefersNaturalTypeThenClosest | RF28 | AMB-02 |
| suggestVehicleReturnsNullWhenNoneIsCompatible | RF28 | null |
| attendNextAssignsMostUrgentIncident | RF27 | el incendio HIGH recibe BOM-01 |
| attendNextWithoutIncidentsThrows | RF27 | EmptyStructureException |
| highestPriorityIgnoresResolvedIncidents | RF-5 caso 4 | retorna el LOW activo |
| emptyManagerThrowsOnPriorityQueries | RF-5 | EmptyStructureException |
| eventsAreConsumedInArrivalOrder | RF24 | INCIDENT_CREATED, luego VEHICLE_ASSIGNED, luego null |

**Total: 63 casos.**
