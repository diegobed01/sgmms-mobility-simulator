## Entrega 3 — Algoritmos y Programación II

> Borrador para añadir al final de `README.md`. Las cifras se midieron el 25 de noviembre de 2026 (noche) sobre `feat/D-mapa` en `b39af59`, que es `origin/develop` (`335c2af`, con las pantallas de Martín y los grafos de Diego) unido con D2 y los sprites del mapa, más el Javadoc de complejidad de cierre. Es el estado que queda cuando `feat/D-mapa` entre a `develop`.

### Qué incluye

- **Interfaz 2D con JavaFX y FXML.** `app.Launcher` arranca `app.Main`, que carga `fxml/main-view.fxml` (controles de la simulación y botones a las pantallas de Estadísticas, Escenarios, Vehículos e Incidentes). Los escenarios (RF-1) son el Centro de Monitoreo, el Mapa de tráfico (`fxml/map-view.fxml`) y el Panel de incidentes (`fxml/incident-view.fxml`). El mapa se dibuja en un `Canvas` por `view.MapRenderer`: celdas, vehículos y operador con sprites (`view.sprites`), y encima los incidentes, las rutas planeadas y los corredores de emergencia (RF-2, RF-12).
- **Patrón MVC.** El modelo (`model`, `model.structures`, `exceptions`) no importa nada de JavaFX y se prueba con JUnit sin ventana. La vista (`view`, FXML) solo dibuja lo que recibe en `MapSnapshot`. Los controladores (`controller`) son los únicos que conocen al modelo y a la vista.
- **Concurrencia.** `SimulationController` ejecuta los ciclos en un hilo propio (órdenes START, PAUSE, RESUME y STOP). `EventManager` guarda los eventos pendientes en una cola de prioridad por instante, con métodos sincronizados. `SimulationRunner` (controlador) procesa los eventos en cada ciclo y actualiza la pantalla con `Platform.runLater` a través de `FxUiExecutor`; el modelo nunca toca la interfaz (RF-18, RF-20).
- **Árbol binario de búsqueda.** `IncidentManager` mantiene los incidentes activos en un `BinarySearchTree<Incident>` propio ordenado por prioridad (`IncidentPriorityOrder`). La pantalla `fxml/incident-tree-view.fxml` (`IncidentTreeController`, `view.TreeRenderer`) dibuja el árbol.
- **Puntaje, indicadores y movilidad.** `ScoreCalculator` (RF-14), `IndicatorService` e `Indicators` (RF-13) y `MobilityService` (RF-11).
- **Teclado del operador.** W/A/S/D y flechas mueven al operador y U deshace el último movimiento (`controller.OperatorKeyHandler`).

### Cómo ejecutar la interfaz

```bash
mvn javafx:run                                     # ventana principal (app.Launcher)
mvn javafx:run -Dmain.class=app.MapPreviewLauncher  # vista previa del mapa de tráfico
mvn test jacoco:report                             # pruebas + cobertura -> target/site/jacoco/index.html
mvn javadoc:javadoc                                # Javadoc con complejidad temporal y espacial
```

### Estado y limitaciones conocidas

- Pasan 435 de 436 pruebas. La única que falla es `SGMMSExceptionTest.domainExceptions_inheritFromSGMMSException`: `SGMMSException` ya es comprobada (`extends Exception`), pero las excepciones del dominio (por ejemplo `VehicleNotFoundException`) siguen heredando de `RuntimeException`.
- En el Mapa de tráfico, el mapa, los vehículos y los incidentes siguen siendo datos de prueba escritos en `MapController`; todavía no se leen de los JSON de `src/main/resources/json`.
- La parte de dibujo (`MapRenderer.draw`, controladores de pantalla) no tiene pruebas automáticas: se revisa ejecutando la aplicación.

### Indicadores de calidad — Entrega 3

Fórmulas: densidad de fallos = fallos / pruebas; confiabilidad = 1 − densidad; completitud = pruebas / funcionalidades. Funcionalidades evaluadas: RF-1 a RF-20 (20).

Método: en cada commit se compiló el código y se ejecutaron todas las pruebas que compilan. Antes de `6121172`, algunas clases de prueba de paquetes aún no implementados no compilaban; se excluyeron y se indica cuántas en la columna "Clases excluidas".

| Iteración | Commit SHA | Contenido | Pruebas | Fallos | Clases excluidas | Densidad de fallos | Confiabilidad | Completitud |
|---|---|---|---|---|---|---|---|---|
| 1 | `a37fedd` | Base compilando (paquete A) | 85 | 19 | 9 | 0.2235 | 0.7765 | 4.25 |
| 2 | `38898bd` | Esqueleto MVC con JavaFX (H) | 85 | 19 | 9 | 0.2235 | 0.7765 | 4.25 |
| 3 | `1c5aa5c` | Enums alineados con el documento de pruebas | 103 | 37 | 7 | 0.3592 | 0.6408 | 5.15 |
| 4 | `41f76e0` | Puntaje e indicadores (RF-13, RF-14) | 121 | 36 | 5 | 0.2975 | 0.7025 | 6.05 |
| 5 | `42fe617` | Servicio de movilidad (RF-11) | 121 | 31 | 5 | 0.2562 | 0.7438 | 6.05 |
| 6 | `43e673c` | Gestor de eventos y simulación con hilos (RF-18, RF-20) | 132 | 22 | 3 | 0.1667 | 0.8333 | 6.60 |
| 7 | `070a737` | Pantalla actualizada con `Platform.runLater` (RF-20) | 141 | 22 | 3 | 0.1560 | 0.8440 | 7.05 |
| 8 | `80a420f` | Mapa en Canvas y teclado del operador (RF-2) | 161 | 22 | 3 | 0.1366 | 0.8634 | 8.05 |
| 9 | `9c3575c` | UnionFind (CyED) | 166 | 22 | 3 | 0.1325 | 0.8675 | 8.30 |
| 10 | `17c20f2` | Grafo genérico y algoritmos (CyED) | 166 | 22 | 3 | 0.1325 | 0.8675 | 8.30 |
| 11 | `6121172` | Toda la suite de pruebas compila | 190 | 36 | 0 | 0.1895 | 0.8105 | 9.50 |
| 12 | `cba900c` | Vehículos, incidentes y corredores en el mapa (RF-2, RF-12) | 177 | 22 | 3 | 0.1243 | 0.8757 | 8.85 |

| 13 | `335c2af` | Pantallas, persistencia, errores y grafos del equipo (`origin/develop`) | 420 | 1 | 0 | 0.0024 | 0.9976 | 21.00 |
| 14 | `b39af59` | D2 unido con `develop` y los sprites del mapa | 436 | 1 | 0 | 0.0023 | 0.9977 | 21.80 |

La iteración 15 es el commit de documentación de cierre (Javadoc de complejidad y este README); no cambia código ni pruebas, así que sus cifras son las de la fila 14.

### Cobertura (JaCoCo 0.8.12)

Medida con el agente de JaCoCo sobre la suite completa, en el estado integrado (fila 14).

| Paquete | Líneas | Ramas |
|---|---|---|
| `model` | 84.7 % (1720/2030) | 71.0 % |
| `model.structures` | 95.2 % (798/838) | 87.4 % |
| `controller` | 17.9 % (142/794) | 26.5 % |
| `view` | 54.0 % (239/443) | 58.2 % |
| `view.sprites` | 48.1 % (51/106) | 52.9 % |
| `exceptions` | 88.5 % (46/52) | — |
| `app` | 0.0 % (0/23) | — |
| **Total** | **69.9 % (2997/4290)** | **68.4 % (1481/2165)** |

Las clases de APO II de esta entrega con lógica propia tienen cobertura alta: `ScoreCalculator` 97.4 %, `IndicatorService` 94.9 %, `Indicators` 100 %, `SimulationController` 91.4 %, `SimulationRunner` 89.6 %, `EventManager` 81.5 %, `MobilityService` 81.3 %, `OperatorKeyHandler` 100 %, `MapGeometry` 100 % y `MapSnapshot` 92.1 % de líneas. Lo que baja el total es código que necesita una ventana JavaFX para ejecutarse (`app`, los controladores de pantalla como `MainController` y `MapController`, y la parte de dibujo de `MapRenderer` y de los sprites).
