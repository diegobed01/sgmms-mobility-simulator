Diego Bedoya - A00416492  
Martin Rivera - A00XXXXXX  
Juan David Penagos - A00XXXXXX

# Método de la Ingeniería — SGMMS: estructuras de datos (CyED I)

---

## Fase 1: Descripción del contexto problemático

**Cliente:** Alcaldía de Palmira.

**Usuario:** operador municipal del nuevo centro de monitoreo urbano de Palmira.

**Contexto del problema:**
Para atender los problemas recientes de movilidad y seguridad ciudadana, la Alcaldía de Palmira inició el desarrollo del Sistema de Gestión y Monitoreo de Movilidad y Seguridad (SGMMS). El usuario asume el rol de un operador municipal que monitorea en tiempo real un mapa 2D de la ciudad.

Durante la simulación se generan incidentes de tres tipos (accidente, robo e incendio), cada uno con una gravedad (alta, media o baja) y un estado (pendiente, en proceso o resuelto). El operador debe atenderlos asignando vehículos de atención compatibles (patrullas, ambulancias y camiones de bomberos), y gana puntos según la gravedad y la rapidez de la atención.

Para que el operador tome decisiones correctas, el sistema debe responder rápido a preguntas que se repiten constantemente:

- ¿Dónde está el incidente `INC-7` o el vehículo `AMB-02`?
- ¿Cuál es el incidente más urgente?
- ¿Cuál llegó primero y sigue sin vehículo?
- ¿Cuál fue la última acción?
- ¿Cómo deshago el último movimiento?

El curso exige que todas las estructuras de datos sean propias, genéricas y sin usar las colecciones de `java.util`.

**Causas y síntomas del problema:**

*Causas:*

- Los incidentes se generan de forma continua y en paralelo a la interacción del operador, así que la cantidad de datos crece durante toda la simulación.
- Vehículos e incidentes se identifican por un ID de texto (`INC-7`, `AMB-02`) y casi todas las acciones parten de ese ID.
- La prioridad de atención depende de varios criterios combinados: gravedad, antigüedad y, en caso de empate, el ID.
- La restricción del curso prohíbe `ArrayList`, `HashMap`, `PriorityQueue`, `Stack` y las demás colecciones de Java (RT-01), y exige que toda estructura lineal se construya sobre una lista enlazada propia (RT-02). No existe una estructura ya hecha que se pueda usar.

*Síntomas:*

- Sin estructuras adecuadas, encontrar un incidente o vehículo exige recorrer todos los elementos, y el sistema se vuelve más lento a medida que avanza la simulación.
- Determinar el incidente más urgente obliga a revisar todos los activos cada vez que el operador lo consulta.
- Si no se guarda el historial, el operador no puede deshacer un movimiento ni ver su última acción.
- Si los eventos de la simulación no se guardan en orden, la interfaz los muestra desordenados o los pierde.
- Si una operación inválida modifica a medias las estructuras, la información de incidentes y vehículos queda inconsistente (RNF5).

**Identificación concreta del problema:**
Diseñar e implementar estructuras de datos propias y genéricas (lista enlazada, pila, cola, tabla hash y cola de prioridad) que permitan al SGMMS registrar, buscar, priorizar y despachar incidentes y vehículos, deshacer movimientos y procesar eventos en orden, cumpliendo las complejidades exigidas (O(1) en pila y cola, O(1) promedio en la tabla hash y O(log n) en la cola de prioridad) sin usar colecciones de `java.util`.

**Requerimientos funcionales:**

Requerimientos del cliente:

- RF1 – Gestionar incidentes
- RF2 – Gestionar la prioridad de los incidentes
- RF3 – Gestionar vehículos de atención
- RF4 – Asignar vehículos a incidentes

Requerimientos funcionales asociados a las estructuras de datos (CyED I):

- RF21 – Registrar los movimientos del operador y deshacer el último (pila)
- RF22 – Registrar las acciones de gestión y consultar la última (pila)
- RF23 – Mantener los incidentes sin vehículo en orden de llegada (cola de despacho)
- RF24 – Registrar los eventos de la simulación para que la interfaz los procese en orden (cola de eventos)
- RF25 – Registrar y buscar vehículos por ID (tabla hash)
- RF26 – Registrar y buscar incidentes por ID (tabla hash)
- RF27 – Consultar y atender el incidente de mayor prioridad (cola de prioridad)
- RF28 – Proponer el vehículo candidato para un incidente (cola de prioridad)

**Requerimientos no funcionales:**

- RNF1 – La aplicación se debe desarrollar en Java
- RNF2 – La interfaz gráfica debe ser comprensible y consistente entre los escenarios
- RNF3 – El sistema debe dar mensajes claros cuando una operación se completa, es inválida o falla
- RNF4 – Los elementos visibles de la interfaz deben mantenerse actualizados con el estado de la simulación
- RNF5 – El sistema debe mantener consistente la información de los objetos contenidos en las estructuras de datos
- RNF6 – El sistema debe controlar los errores mediante excepciones y preservar un estado consistente
- RNF7 – El sistema debe recuperar de forma consistente una simulación almacenada (persistencia)
- RNF8 – El código debe seguir buenas prácticas de programación orientada a objetos

**Restricciones técnicas del curso:**

- RT-01 – No se pueden usar las colecciones de `java.util` para las estructuras requeridas
- RT-02 – Toda estructura lineal (pila, cola, buckets de la tabla hash) se debe construir sobre la `LinkedList` propia

**Requerimientos de proceso:**

- RP1 – Gestión de la configuración y control de versiones
- RP2 – Flujo de ramas Gitflow
- RP3 – Estructura clara del repositorio (README.md, carpeta docs/, .gitignore)
- RP4 – Seguimiento progresivo de indicadores de calidad (densidad de fallos, confiabilidad y completitud)
- RP5 – Documentación de la complejidad temporal y espacial en Javadoc
- RP6 – Especificar las estructuras de datos como TAD antes de implementarlas

---

## Fase 2: Búsqueda de información

Se investigaron los siguientes conceptos para dar solución al problema. El número entre corchetes indica la fuente, listada al final de la fase.

**Lista enlazada:**
Estructura lineal formada por nodos, donde cada nodo guarda un dato y la referencia al siguiente [1, 2]. Insertar o quitar en un extremo cuesta O(1) si se guarda una referencia a ese extremo. En una lista simple, quitar el último exige encontrar el penúltimo, lo que cuesta O(n). En una lista doblemente enlazada cada nodo guarda también el anterior, lo que permite quitar en ambos extremos en O(1), a cambio de una referencia extra por nodo [1]. Es la base exigida por RT-02.

**Pila (LIFO):**
El último elemento en entrar es el primero en salir [1, 2]. Es la estructura natural para implementar *deshacer*: cada acción válida se apila y deshacer saca la más reciente. Este es el principio de los patrones *Command* y *Memento*, que guardan acciones o estados para revertirlos [7]. Aplica a RF21 (deshacer movimientos con la tecla U) y a RF22 (consultar la última acción).

**Cola (FIFO):**
El primer elemento en entrar es el primero en salir [1, 2]. Es la estructura natural para atender por orden de llegada (RF23, la cola de despacho) y para el patrón productor-consumidor, en el que un hilo genera eventos y otro los consume en el mismo orden (RF24). Cuando dos hilos acceden a la misma cola, sus métodos deben sincronizarse (`synchronized`) para no perder ni duplicar eventos [8].

**Tabla hash:**
Asocia claves con valores usando una función hash que convierte la clave en una posición de un arreglo [1, 2, 3]. Con una buena distribución, buscar, insertar y eliminar cuestan O(1) en promedio. Las colisiones (dos claves en la misma posición) se resuelven por **encadenamiento** (cada posición guarda una lista) o por **direccionamiento abierto** (se busca otra posición libre del arreglo; al eliminar hay que dejar marcas de borrado, y con sondeo lineal se forman grupos contiguos) [1, 3]. El factor de carga α = n/m mide qué tan llena está la tabla; al superar un máximo (comúnmente 0.75) se hace *rehash* a un arreglo más grande [2, 5]. Una capacidad prima reparte mejor las claves cuando la posición se calcula con el módulo [1]. En Java, `String.hashCode()` produce valores muy parecidos para textos que solo cambian al final, como `PAT-01` y `PAT-02` [4]. Por eso `java.util.HashMap` mezcla los bits altos con los bajos mediante `h ^ (h >>> 16)` [5]. Aplica a RF25 y RF26.

**Cola de prioridad y montículo binario (*heap*):**
Una cola de prioridad entrega siempre el elemento de mayor prioridad [1, 2]. Puede implementarse con:

- una lista no ordenada: insertar O(1), extraer O(n);
- una lista ordenada: insertar O(n), extraer O(1);
- un **max-heap binario**: un árbol binario completo guardado en un arreglo, donde todo padre tiene prioridad mayor o igual que sus hijos, de modo que el máximo está en la raíz. Consultar el máximo cuesta O(1), y insertar o extraer O(log n) [1, 2].

La prioridad se define con un `Comparator`, lo que permite cambiar el criterio sin modificar la estructura [6]. Aplica a RF27 (incidente más urgente: gravedad, luego antigüedad y luego ID) y a RF28 (vehículo candidato).

**Árbol binario de búsqueda (BST):**
Cada nodo tiene los menores a la izquierda y los mayores a la derecha [1, 3]. Cuesta O(log n) si está equilibrado y O(n) si se degenera en una lista, por ejemplo al insertar datos ya ordenados. Un recorrido en orden entrega todos los elementos ordenados en O(n). El proyecto ya usa un BST para listar los incidentes activos (RF1).

**Direccionamiento directo:**
Si las claves son enteros pequeños, pueden usarse directamente como índice de un arreglo, con costo O(1) sin función hash [1]. Solo funciona con claves numéricas acotadas.

**Arreglo dinámico:**
Arreglo que duplica su capacidad al llenarse; insertar al final cuesta O(1) amortizado [2]. Es la base de `ArrayList`, prohibida por RT-01, y una pila o cola sobre arreglo incumpliría RT-02.

**Serialización:**
La interfaz `Serializable` permite guardar objetos completos en archivos binarios. Para que una simulación se pueda guardar y recuperar (RNF7), las estructuras propias y sus componentes, incluidos los comparadores, deben ser serializables [9].

### Referencias

1. Cormen, T. H., Leiserson, C. E., Rivest, R. L. y Stein, C. (2009). *Introduction to Algorithms* (3.ª ed.): cap. 6 "Heapsort" (colas de prioridad), cap. 10 "Elementary Data Structures", cap. 11 "Hash Tables" y cap. 12 "Binary Search Trees". MIT Press.
2. Sedgewick, R. y Wayne, K. (2011). *Algorithms* (4.ª ed.): secc. 1.3 "Bags, Queues, and Stacks", 2.4 "Priority Queues" y 3.4 "Hash Tables". Addison-Wesley.
3. Weiss, M. A. (2012). *Data Structures and Algorithm Analysis in Java* (3.ª ed.): cap. 4 "Trees" y cap. 5 "Hashing". Pearson.
4. Oracle. *Java SE 17 API: String.hashCode()*. https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/String.html#hashCode()
5. OpenJDK. *Código fuente de `java.util.HashMap`*. https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/HashMap.java
6. Oracle. *Java SE 17 API: Comparator*. https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Comparator.html
7. Gamma, E., Helm, R., Johnson, R. y Vlissides, J. (1994). *Design Patterns: Elements of Reusable Object-Oriented Software*: patrones Command y Memento. Addison-Wesley.
8. Oracle. *The Java Tutorials: Synchronized Methods*. https://docs.oracle.com/javase/tutorial/essential/concurrency/syncmeth.html
9. Oracle. *Java SE 17 API: Serializable*. https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/io/Serializable.html
10. Osborn, A. F. (1953). *Applied Imagination: Principles and Procedures of Creative Thinking*. Charles Scribner's Sons.

---

## Fase 3: Generación de ideas y alternativas de solución

**Técnica de generación de ideas: lluvia de ideas (*brainstorming*) [10].**
El equipo propuso en una sesión corta la mayor cantidad de ideas posible para cada subproblema, sin criticarlas en ese momento. Se permitió combinar y mejorar las ideas de otros, y la evaluación se dejó para las fases 4 y 5. Como punto de partida se usaron las aproximaciones de la Fase 2, y luego se buscaron ideas propias aprovechando características del SGMMS: IDs secuenciales con prefijo, solo tres niveles de gravedad y la lista enlazada propia ya disponible.

El problema se dividió en cinco subproblemas, uno por decisión de diseño.

### Subproblema 1 — Lista base para las estructuras lineales (RT-02)

**Alternativa 1.1 — Lista simplemente enlazada con `head` y `tail`:**
Cada nodo guarda el dato y el siguiente; la lista guarda referencias al primero y al último y un contador `size`.

**Alternativa 1.2 — Lista simplemente enlazada solo con `head`:**
Igual que la anterior, pero sin referencia al último nodo.

**Alternativa 1.3 — Lista doblemente enlazada con `head` y `tail`:**
Cada nodo guarda el dato, el siguiente y el anterior.

### Subproblema 2 — Historial y deshacer (RF21, RF22)

**Alternativa 2.1 — Pila sobre la `LinkedList` con el tope en `head`:**
`push` inserta al inicio y `pop` quita del inicio.

**Alternativa 2.2 — Pila sobre la `LinkedList` con el tope en `tail`:**
`push` inserta al final y `pop` quita del final.

**Alternativa 2.3 — Pila sobre un arreglo dinámico:**
El tope es la última posición ocupada del arreglo, que se duplica al llenarse.

### Subproblema 3 — Orden de llegada y eventos (RF23, RF24)

**Alternativa 3.1 — Cola sobre la `LinkedList`, entrando por `tail` y saliendo por `head`.**

**Alternativa 3.2 — Cola sobre la `LinkedList`, entrando por `head` y saliendo por `tail`.**

**Alternativa 3.3 — Cola circular sobre un arreglo:**
Dos índices, frente y final, que avanzan dando la vuelta al arreglo.

### Subproblema 4 — Búsqueda por ID (RF25, RF26)

**Alternativa 4.1 — Lista enlazada sin índice:** buscar recorriendo la lista hasta encontrar el ID.

**Alternativa 4.2 — Arreglo ordenado por ID con búsqueda binaria.**

**Alternativa 4.3 — Árbol binario de búsqueda ordenado por ID.**

**Alternativa 4.4 — Tabla hash con direccionamiento abierto (sondeo lineal).**

**Alternativa 4.5 — Tabla hash con encadenamiento sobre la `LinkedList` propia:** un arreglo de buckets donde cada bucket es una `LinkedList` de pares (clave, valor).

**Alternativa 4.6 (idea propia) — Direccionamiento directo por el número del ID:**
Extraer el número de `INC-7` y usarlo como índice de un arreglo, con un arreglo por cada prefijo (`INC`, `PAT`, `AMB`, `BOM`).

### Subproblema 5 — Incidente de mayor prioridad y vehículo candidato (RF27, RF28)

**Alternativa 5.1 — Lista no ordenada:** insertar al final y recorrer toda la lista para encontrar el más prioritario.

**Alternativa 5.2 — Lista ordenada por prioridad:** insertar en su lugar, de modo que el más prioritario siempre esté al inicio.

**Alternativa 5.3 — Árbol binario de búsqueda ordenado por prioridad:** el más prioritario es el nodo más a la derecha.

**Alternativa 5.4 — Max-heap binario sobre un arreglo, con la prioridad definida por un `Comparator`.**

**Alternativa 5.5 (idea propia) — Tres colas FIFO, una por gravedad:**
Como solo hay tres gravedades y dentro de cada una se atiende al más antiguo, cada incidente se encola en la cola de su gravedad y se atiende primero la cola ALTA, luego la MEDIA y luego la BAJA.

---

## Fase 4: Evaluación y descarte de ideas

### Descarte de ideas no viables

**Descartada: Alternativa 1.2 (lista solo con `head`).**
Insertar al final exige recorrer toda la lista, O(n). La cola (Subproblema 3) necesita insertar por un extremo y sacar por el otro en O(1), así que esta lista no permite cumplir la complejidad exigida para la cola.

**Descartada: Alternativa 2.3 (pila sobre arreglo dinámico).**
Incumple RT-02, que exige construir las estructuras lineales sobre la `LinkedList` propia.

**Descartada: Alternativa 3.3 (cola circular sobre arreglo).**
Incumple RT-02 por la misma razón. Además exige manejar el crecimiento del arreglo y el paso del índice al inicio.

**Descartada: Alternativa 4.1 (lista sin índice).**
Buscar cuesta O(n). Con cientos de incidentes y varias búsquedas por cada acción del operador, no cumple el costo O(1) promedio que exigen RF25 y RF26.

**Descartada: Alternativa 4.6 (direccionamiento directo por el número del ID).**
Depende del formato exacto de los IDs: la estructura dejaría de ser genérica, habría que mantener un arreglo por prefijo y un cambio en el formato de los IDs la rompería. Los incidentes resueltos o eliminados dejarían además huecos en el arreglo.

**Descartada: Alternativa 5.1 (lista no ordenada).**
Consultar el más prioritario obliga a recorrer todos los incidentes activos, O(n). Eso contradice el requerimiento derivado RNF-E-2-1 del análisis PESTLE ("consultar el incidente de mayor prioridad no debe requerir recorrer todos los incidentes activos").

**Descartada: Alternativa 5.5 (tres colas por gravedad).**
Solo funciona porque la gravedad tiene tres valores fijos y el desempate coincide con el orden de llegada. No sirve para RF28, donde la prioridad del vehículo depende de la distancia, y se rompería si cambia el criterio de prioridad. Eso contradice RNF-P-2-1 ("el criterio de prioridad debe estar aislado en un componente reemplazable").

En cada subproblema quedan al menos dos ideas, más que las que finalmente se seleccionarán. A continuación se formula un diseño preliminar para cada una.

### Diseños preliminares

#### Subproblema 1 — Lista base

**Alternativa 1.1 — Lista simple con `head` y `tail`**

- Representación: `Node<T> head`, `Node<T> tail`, `int size`; cada nodo tiene `value` y `next`.
- `addFirst`: el nuevo nodo apunta a `head` y pasa a ser `head`. O(1).
- `addLast`: `tail.next` apunta al nuevo nodo y este pasa a ser `tail`. O(1).
- `removeFirst`: `head` avanza a `head.next`; si queda vacía, `tail = null`. O(1).
- `remove(e)`: recorre con dos referencias (`previous`, `current`) y desenlaza. O(n).

```
head → [A] → [B] → [C] → null
                    ↑ tail
```

**Alternativa 1.3 — Lista doble con `head` y `tail`**

- Representación: igual que la anterior, pero cada nodo tiene además `prev`.
- Todas las operaciones de los extremos son O(1), incluida `removeLast`.
- Cada inserción o eliminación debe actualizar dos referencias por nodo vecino.

```
null ← [A] ⇄ [B] ⇄ [C] → null
```

#### Subproblema 2 — Pila

**Alternativa 2.1 — Tope en `head`**

- Representación: una `LinkedList<T> list` interna.
- `push(e)` = `list.addFirst(e)`; `pop()` = `list.removeFirst()`; `peek()` = `list.getFirst()`. Todas O(1).

```
tope → [mov 3] → [mov 2] → [mov 1] → null
```

**Alternativa 2.2 — Tope en `tail`**

- `push(e)` = `list.addLast(e)`, O(1).
- `pop()` debe quitar el último. En una lista simple hay que recorrerla para encontrar el penúltimo y actualizar `tail`: O(n).
- `peek()` = `list.getLast()`, O(1).

#### Subproblema 3 — Cola

**Alternativa 3.1 — Entra por `tail`, sale por `head`**

- `enqueue(e)` = `list.addLast(e)`; `dequeue()` = `list.removeFirst()`; `front()` = `list.getFirst()`. Todas O(1).
- `remove(e)`, necesaria cuando un incidente recibe vehículo sin estar al frente: `list.remove(e)`, O(n).

```
sale ← [INC-1] [INC-2] [INC-3] ← entra
```

**Alternativa 3.2 — Entra por `head`, sale por `tail`**

- `enqueue(e)` = `list.addFirst(e)`, O(1).
- `dequeue()` debe quitar el último: O(n) en una lista simple, por el mismo motivo que en la Alternativa 2.2.

#### Subproblema 4 — Búsqueda por ID

**Alternativa 4.2 — Arreglo ordenado con búsqueda binaria**

- Representación: `Entry<K,V>[] data` ordenado por clave, `int size`, y capacidad que se duplica.
- Buscar: búsqueda binaria, O(log n).
- Insertar y eliminar: desplazar los elementos siguientes, O(n).
- Requiere claves comparables. Con orden de texto, `INC-10` quedaría antes que `INC-2`.

```
[ INC-1 | INC-2 | INC-3 | INC-5 | ___ ]   insertar INC-4 → desplazar INC-5
```

**Alternativa 4.3 — BST por ID**

- Representación: nodos con `key`, `value`, `left` y `right`.
- Buscar, insertar y eliminar: O(h), donde h es la altura.
- Como los IDs se generan en orden creciente, el árbol se degenera:

```
INC-1
   \
   INC-2
      \
      INC-3      ← h = n, todo cuesta O(n)
```

**Alternativa 4.4 — Hash con direccionamiento abierto**

- Representación: `Entry<K,V>[] table`, `int size` y una marca `DELETED`.
- Posición: `h(k) mod m`; si está ocupada, se prueba la siguiente.
- Eliminar exige dejar `DELETED`, que alarga las búsquedas posteriores.
- IDs parecidos ocupan posiciones contiguas y forman grupos:

```
[4: PAT-01 | 5: PAT-02 | 6: PAT-03 | 7: AMB-01 (desplazado desde 5)]
```

**Alternativa 4.5 — Hash con encadenamiento**

- Representación: `LinkedList<Entry<K,V>>[] buckets` con capacidad prima (empieza en 11) e `int size`.
- Posición: `h = k.hashCode(); h ^= h >>> 16; i = (h & 0x7FFFFFFF) % m`.
- Buscar: recorrer solo la lista del bucket comparando con `equals`. O(1) promedio.
- Insertar: reemplazar el valor si la clave existe; si no, agregar al bucket. Si α > 0.75, rehash al siguiente primo ≥ 2m.
- Eliminar: desenlazar el nodo del bucket.

```
[0] → BB → Aa        ("Aa" y "BB" tienen el mismo hashCode)
[4] → AMB-02
```

#### Subproblema 5 — Prioridad

**Alternativa 5.2 — Lista ordenada por prioridad**

- Representación: `LinkedList<T>` ordenada de mayor a menor según el `Comparator`.
- Insertar: recorrer hasta encontrar la posición, O(n).
- Consultar y extraer el máximo: es el primero, O(1).

**Alternativa 5.3 — BST por prioridad**

- Representación: nodos con `value`, `left` y `right`, ordenados con el `Comparator`.
- Insertar y extraer el máximo: O(h). El máximo es el nodo más a la derecha.
- Si los incidentes llegan ordenados por gravedad, el árbol se degenera y todo cuesta O(n).
- Su ventaja es el listado completo en orden (recorrido en orden), O(n).

**Alternativa 5.4 — Max-heap binario**

- Representación: `Object[] heap`, `int size` y un `Comparator`. El padre de i está en (i − 1)/2 y los hijos en 2i + 1 y 2i + 2.
- `peekMax`: lee `heap[0]`, O(1).
- `insert`: agrega al final y sube (*siftUp*), O(log n).
- `extractMax`: pone el último en la raíz y lo baja (*siftDown*), O(log n).
- Como el árbol siempre es completo, la altura es siempre ⌊log₂ n⌋ y nunca se degenera.

```
          INC-3 (ALTA)
         /            \
   INC-8 (MEDIA)   INC-5 (ALTA, más reciente)
```

---

## Fase 5: Criterios de evaluación y selección

### Criterios

Se definieron cinco criterios. Al lado de cada valor posible se indica un peso numérico: a mayor número, más deseable. El criterio A usa una escala con el doble de valor porque la eficiencia es la exigencia principal del enunciado.

**Criterio A. Eficiencia.** Costo de la operación más lenta entre las principales del subproblema: los extremos en la lista, `push` y `pop` en la pila, `enqueue` y `dequeue` en la cola, buscar, insertar y eliminar por ID, e insertar, consultar y extraer el máximo en la prioridad.

- [6] Constante: O(1), en promedio o amortizado
- [4] Logarítmico: O(log n)
- [2] Lineal: O(n)

**Criterio B. Robustez ante los datos reales del SGMMS.** Indica si el costo se mantiene con IDs secuenciales y parecidos, incidentes que llegan ordenados por gravedad, e inserciones y eliminaciones continuas.

- [2] Mantiene su costo
- [1] Puede degradarse

**Criterio C. Simplicidad de las operaciones.** Mide cuánto trabajo y riesgo de error implican las operaciones, en especial la eliminación.

- [2] Solo reasignan referencias en los extremos o desenlazan un nodo
- [1] Requieren recorridos para mantener un orden, desplazamientos, reacomodos de árbol o marcas de borrado

**Criterio D. Genericidad.** Indica si la estructura sirve para cualquier tipo de dato, como exige el enunciado.

- [2] Funciona con cualquier tipo usando solo `equals`/`hashCode` o un `Comparator`
- [1] Exige restricciones adicionales sobre el tipo, como claves comparables o un formato de ID

**Criterio E. Uso de memoria.** Memoria adicional que necesita cada elemento.

- [2] A lo sumo una referencia adicional por elemento
- [1] Más de una referencia adicional por elemento

### Evaluación

**Subproblema 1 — Lista base**

| Alternativa | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 1.1 Lista simple con `head` y `tail` | Constante<br>6 | Mantiene<br>2 | Extremos<br>2 | Genérica<br>2 | Una ref.<br>2 | **14** |
| 1.3 Lista doble | Constante<br>6 | Mantiene<br>2 | Extremos<br>2 | Genérica<br>2 | Dos ref.<br>1 | 13 |

**Subproblema 2 — Pila**

| Alternativa | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 2.1 Tope en `head` | Constante<br>6 | Mantiene<br>2 | Extremos<br>2 | Genérica<br>2 | Una ref.<br>2 | **14** |
| 2.2 Tope en `tail` | Lineal (`pop`)<br>2 | Mantiene<br>2 | Recorrido<br>1 | Genérica<br>2 | Una ref.<br>2 | 9 |

**Subproblema 3 — Cola**

| Alternativa | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 3.1 Entra por `tail`, sale por `head` | Constante<br>6 | Mantiene<br>2 | Extremos<br>2 | Genérica<br>2 | Una ref.<br>2 | **14** |
| 3.2 Entra por `head`, sale por `tail` | Lineal (`dequeue`)<br>2 | Mantiene<br>2 | Recorrido<br>1 | Genérica<br>2 | Una ref.<br>2 | 9 |

**Subproblema 4 — Búsqueda por ID**

| Alternativa | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 4.2 Arreglo ordenado | Lineal (insertar)<br>2 | Mantiene<br>2 | Desplazamientos<br>1 | Claves comparables<br>1 | Sin ref.<br>2 | 8 |
| 4.3 BST por ID | Logarítmico<br>4 | Se degenera<br>1 | Reacomodos<br>1 | Claves comparables<br>1 | Dos ref.<br>1 | 8 |
| 4.4 Hash abierto | Constante<br>6 | Agrupamiento<br>1 | Marcas de borrado<br>1 | Genérica<br>2 | Sin ref.<br>2 | 12 |
| 4.5 Hash encadenado | Constante<br>6 | Mantiene<br>2 | Desenlaza<br>2 | Genérica<br>2 | Una ref.<br>2 | **14** |

**Subproblema 5 — Prioridad**

| Alternativa | A | B | C | D | E | Total |
|---|---|---|---|---|---|---|
| 5.2 Lista ordenada | Lineal (insertar)<br>2 | Mantiene<br>2 | Recorrido<br>1 | Comparator<br>2 | Una ref.<br>2 | 9 |
| 5.3 BST por prioridad | Logarítmico<br>4 | Se degenera<br>1 | Reacomodos<br>1 | Comparator<br>2 | Dos ref.<br>1 | 9 |
| 5.4 Max-heap binario | Logarítmico<br>4 | Mantiene<br>2 | Reacomodos<br>1 | Comparator<br>2 | Sin ref.<br>2 | **11** |

### Selección

Con base en los totales, se seleccionan las siguientes alternativas:

- **Subproblema 1:** Alternativa 1.1, lista simplemente enlazada con `head` y `tail` (14 puntos). Iguala a la lista doble en eficiencia y gasta una referencia menos por nodo; la operación que la doble agrega (`removeLast` en O(1)) no se necesita gracias a las decisiones de los subproblemas 2 y 3.
- **Subproblema 2:** Alternativa 2.1, pila con el tope en `head` (14 puntos).
- **Subproblema 3:** Alternativa 3.1, cola que entra por `tail` y sale por `head` (14 puntos).
- **Subproblema 4:** Alternativa 4.5, tabla hash con encadenamiento (14 puntos). Además reutiliza la `LinkedList` propia en cada bucket. Su punto débil es el peor caso O(n) cuando muchas claves caen en el mismo bucket; se maneja con la mezcla de bits `h ^ (h >>> 16)`, una capacidad prima y un factor de carga máximo de 0.75.
- **Subproblema 5:** Alternativa 5.4, max-heap binario (11 puntos). Su punto débil es la complejidad de los reacomodos (*siftUp* y *siftDown*), que se cubre con pruebas unitarias.

El BST (5.3) no se selecciona para responder "¿cuál es el más urgente?", pero se conserva para el listado ordenado de incidentes activos que exige RF1, donde su recorrido en orden es O(n). La comparación completa está en `comparacion-bst-vs-heap.md`.

**Diseño seleccionado:**

| Estructura | Clase | Uso en el SGMMS | RF |
|---|---|---|---|
| Lista enlazada | `LinkedList<T>` | Base de la pila, la cola y los buckets de la tabla hash | RT-02 |
| Pila | `Stack<Movement>` en `Operator` | Movimientos del operador y deshacer con la tecla U | RF21 |
| Pila | `Stack<OperatorAction>` en `DispatchManager` | Acciones de gestión y consulta de la última | RF22 |
| Cola | `Queue<Incident>` en `IncidentManager` | Incidentes sin vehículo, en orden de llegada | RF23 |
| Cola | `Queue<SimulationEvent>` en `SimulationEventQueue` | Eventos de la simulación para la interfaz | RF24 |
| Tabla hash | `HashTable<String, Vehicle>` en `VehicleManager` | Vehículos por ID | RF25 |
| Tabla hash | `HashTable<String, Incident>` en `IncidentManager` | Incidentes por ID, incluidos los resueltos | RF26 |
| Cola de prioridad | `PriorityQueue<Incident>` en `IncidentManager` | Incidente de mayor prioridad | RF27 |
| Cola de prioridad | `PriorityQueue<Vehicle>` en `DispatchManager` | Vehículo candidato | RF28 |
| Árbol binario de búsqueda | `BinarySearchTree<Incident>` en `IncidentManager` | Listado ordenado de incidentes activos | RF1 |
