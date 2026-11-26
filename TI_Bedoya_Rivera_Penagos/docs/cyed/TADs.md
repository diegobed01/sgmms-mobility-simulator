Diego Bedoya - A00416492  
Martin Rivera - A00XXXXXX  
Juan David Penagos - A00XXXXXX

# Tipos Abstractos de Datos — SGMMS (CyED I)

Todas las estructuras son genéricas, propias (no usan colecciones de `java.util`) y están en el paquete `model.structures`.

**Cómo leer cada TAD:**

- **Objeto abstracto:** qué representa la estructura.
- **Tipo de dato:** qué clase de colección es, de qué tipo son sus elementos y cómo se representa por dentro.
- **Invariante:** condición que se cumple siempre, antes y después de cada operación.
- **Tipo de operación:**
  - **Constructora:** crea la estructura.
  - **Modificadora:** agrega un elemento o reemplaza un valor.
  - **Destructora:** elimina uno o todos los elementos.
  - **Analizadora:** consulta sin cambiar la estructura.
- **Precondición:** lo que debe cumplirse *antes* de llamar a la operación. Si no se cumple, se lanza la excepción indicada y la estructura no cambia. "Ninguna" significa que la operación es válida en cualquier estado.
- **Poscondición:** lo que queda garantizado *después* de ejecutarla.

---

# TAD: LinkedList (Lista Enlazada)

**Objeto abstracto:**  
Colección lineal dinámica de elementos conectados mediante referencias. Cada nodo almacena un dato y una referencia al siguiente nodo.

**Tipo de dato:**  
Secuencia `L = <e1, e2, ..., en>`, con n ≥ 0, de elementos de tipo genérico `T` (cualquier clase). Es mutable y se representa con nodos simplemente enlazados y tres atributos: `head` (primer nodo), `tail` (último nodo) y `size` (cantidad de elementos).

**Invariante:**  
`size = n`. La lista está vacía si y solo si `head = null` y `tail = null`. Si n > 0, `head` apunta a e1, `tail` apunta a en y `tail.next = null`.

## Operaciones

| Operación | Tipo | Entrada | Salida | Precondición | Poscondición | Descripción |
|---|---|---|---|---|---|---|
| LinkedList() | Constructora | ninguna | LinkedList\<T\> | Ninguna | L = < >, size = 0 | Crea una lista vacía |
| addFirst(element) | Modificadora | T element | void | Ninguna | L' = <element, e1, ..., en>; size' = n + 1 | Inserta un elemento al inicio |
| addLast(element) | Modificadora | T element | void | Ninguna | L' = <e1, ..., en, element>; size' = n + 1 | Inserta un elemento al final |
| removeFirst() | Destructora | ninguna | T | La lista no está vacía (n > 0); si no, `EmptyStructureException` | Retorna e1; L' = <e2, ..., en>; size' = n − 1 | Elimina y retorna el primer elemento |
| remove(element) | Destructora | T element | boolean | Ninguna (si no está, no es un error) | Si el elemento está, se elimina su primera ocurrencia y retorna true; si no, retorna false y L no cambia | Elimina la primera ocurrencia de un elemento |
| clear() | Destructora | ninguna | void | Ninguna | L' = < >; size' = 0 | Elimina todos los elementos |
| getFirst() | Analizadora | ninguna | T | n > 0; si no, `EmptyStructureException` | Retorna e1; L no cambia | Retorna el primer elemento sin eliminarlo |
| getLast() | Analizadora | ninguna | T | n > 0; si no, `EmptyStructureException` | Retorna en; L no cambia | Retorna el último elemento sin eliminarlo |
| get(index) | Analizadora | int index | T | 0 ≤ index < n; si no, `IndexOutOfBoundsException` | Retorna e(index+1); L no cambia | Retorna el elemento de la posición indicada |
| contains(element) | Analizadora | T element | boolean | Ninguna | Retorna true si el elemento está; L no cambia | Indica si un elemento está en la lista |
| size() | Analizadora | ninguna | int | Ninguna | Retorna n | Retorna la cantidad de elementos |
| isEmpty() | Analizadora | ninguna | boolean | Ninguna | Retorna true si n = 0 | Indica si la lista está vacía |

## Complejidad

- addFirst, addLast: O(1) temporal, O(1) espacial
- removeFirst, getFirst, getLast: O(1) temporal, O(1) espacial
- get, contains, remove: O(n) temporal (recorren la lista), O(1) espacial
- clear, size, isEmpty: O(1) temporal, O(1) espacial
- Espacio total de la estructura: O(n), un nodo por elemento

**Uso en el proyecto:**  
Estructura base sobre la que se construyen Stack, Queue y los buckets de HashTable (RT-02). También se usa como lista de resultados, por ejemplo en rutas, componentes del mapa e incidentes generados.

---

# TAD: Stack (Pila)

**Objeto abstracto:**  
Colección lineal de elementos donde el último en entrar es el primero en salir (LIFO). Internamente representada sobre la lista enlazada propia.

**Tipo de dato:**  
Secuencia `S = <e1, ..., en>`, con n ≥ 0, de elementos de tipo genérico `T`, donde en es el tope. Es mutable y se representa con una `LinkedList<T>` interna cuyo primer nodo (`head`) es el tope.

**Invariante:**  
Solo el tope es accesible. El tope es el elemento insertado más recientemente y coincide con la cabeza de la lista interna. Si la pila está vacía, la lista interna está vacía.

## Operaciones

| Operación | Tipo | Entrada | Salida | Precondición | Poscondición | Descripción |
|---|---|---|---|---|---|---|
| Stack() | Constructora | ninguna | Stack\<T\> | Ninguna | S = < > | Crea una pila vacía |
| push(element) | Modificadora | T element | void | Ninguna | S' = <e1, ..., en, element>; el nuevo tope es element | Inserta un elemento en el tope |
| pop() | Destructora | ninguna | T | La pila no está vacía; si no, `EmptyStructureException` | Retorna en; S' = <e1, ..., en−1> | Elimina y retorna el elemento del tope |
| peek() | Analizadora | ninguna | T | La pila no está vacía; si no, `EmptyStructureException` | Retorna en; S no cambia | Retorna el tope sin eliminarlo |
| isEmpty() | Analizadora | ninguna | boolean | Ninguna | Retorna true si n = 0 | Indica si la pila está vacía |
| size() | Analizadora | ninguna | int | Ninguna | Retorna n | Retorna la cantidad de elementos |

## Complejidad

- push: O(1) temporal, O(1) espacial (un nodo)
- pop: O(1) temporal, O(1) espacial
- peek: O(1) temporal, O(1) espacial
- isEmpty, size: O(1) temporal, O(1) espacial
- Espacio total de la estructura: O(n)

**Uso en el proyecto:**  
`Stack<Movement>` en `Operator` guarda cada movimiento válido del operador para deshacerlo con la tecla U (RF21). `Stack<OperatorAction>` en `DispatchManager` guarda las acciones de gestión (asignar, iniciar atención, resolver) y `peek` muestra la última en el panel (RF22).

---

# TAD: Queue (Cola)

**Objeto abstracto:**  
Colección lineal de elementos donde el primero en entrar es el primero en salir (FIFO). Internamente representada sobre la lista enlazada propia, con el frente en `head` y el final en `tail`.

**Tipo de dato:**  
Secuencia `Q = <e1, ..., en>`, con n ≥ 0, de elementos de tipo genérico `T`, donde e1 es el frente y en es el final. Es mutable y se representa con una `LinkedList<T>` interna.

**Invariante:**  
Los elementos se insertan solo por el final (`tail`) y se retiran por el frente (`head`), de modo que conservan su orden de llegada. La única excepción es `remove(element)`, que conserva el orden de los demás. Si la cola está vacía, `head` y `tail` son `null`.

## Operaciones

| Operación | Tipo | Entrada | Salida | Precondición | Poscondición | Descripción |
|---|---|---|---|---|---|---|
| Queue() | Constructora | ninguna | Queue\<T\> | Ninguna | Q = < > | Crea una cola vacía |
| enqueue(element) | Modificadora | T element | void | Ninguna | Q' = <e1, ..., en, element> | Inserta un elemento al final |
| dequeue() | Destructora | ninguna | T | La cola no está vacía; si no, `EmptyStructureException` | Retorna e1; Q' = <e2, ..., en> | Elimina y retorna el elemento del frente |
| remove(element) | Destructora | T element | boolean | Ninguna (si no está, no es un error) | Si el elemento está, se elimina su primera ocurrencia sin cambiar el orden de los demás y retorna true; si no, retorna false | Elimina un elemento que no está al frente |
| front() | Analizadora | ninguna | T | La cola no está vacía; si no, `EmptyStructureException` | Retorna e1; Q no cambia | Retorna el frente sin eliminarlo |
| isEmpty() | Analizadora | ninguna | boolean | Ninguna | Retorna true si n = 0 | Indica si la cola está vacía |
| size() | Analizadora | ninguna | int | Ninguna | Retorna n | Retorna la cantidad de elementos |

## Complejidad

- enqueue: O(1) temporal, O(1) espacial
- dequeue: O(1) temporal, O(1) espacial
- front: O(1) temporal, O(1) espacial
- remove(element): O(n) temporal (búsqueda lineal), O(1) espacial
- Espacio total de la estructura: O(n)

**Uso en el proyecto:**  
`Queue<Incident>` en `IncidentManager` es la cola de despacho: guarda los incidentes que aún no tienen vehículo, en orden de llegada (RF23). Cuando un incidente recibe vehículo sin estar al frente se usa `remove(element)`. `Queue<SimulationEvent>` en `SimulationEventQueue` lleva los eventos de la simulación (incidente creado, vehículo asignado, cambio de estado, incidente resuelto) a la interfaz, que los procesa en orden (RF24). También se usa en el recorrido en anchura (BFS) de `RouteManager` y `RoadNetworkAnalyzer`.

---

# TAD: HashTable (Tabla Hash)

**Objeto abstracto:**  
Colección de pares clave-valor donde el acceso es casi instantáneo usando una función hash. Implementada con un arreglo de listas enlazadas propias para manejar las colisiones por encadenamiento.

**Tipo de dato:**  
Conjunto finito de pares `H = {(k1, v1), ..., (kn, vn)}` con claves de tipo genérico `K` y valores de tipo genérico `V`. Es mutable y se representa con un arreglo de m buckets (`LinkedList<Entry<K,V>>[]`) y un contador `size`. La clave debe implementar `hashCode` y `equals` de forma coherente.

**Invariante:**  
- Cada clave es única y no nula.
- Cada par (k, v) está en el bucket `((k.hashCode() XOR (k.hashCode() >>> 16)) AND 0x7FFFFFFF) mod m`, que siempre es un índice válido entre 0 y m − 1.
- La capacidad m es un número primo y el factor de carga α = n/m es menor o igual a 0.75.
- Las colisiones se resuelven con encadenamiento en listas enlazadas.

## Operaciones

| Operación | Tipo | Entrada | Salida | Precondición | Poscondición | Descripción |
|---|---|---|---|---|---|---|
| HashTable() | Constructora | ninguna | HashTable\<K,V\> | Ninguna | H = { }; m = 11 | Crea una tabla vacía con capacidad 11 |
| HashTable(initialCapacity) | Constructora | int initialCapacity | HashTable\<K,V\> | Ninguna (valores menores que 2 se tratan como 2) | H = { }; m = primer primo ≥ máx(initialCapacity, 2) | Crea una tabla vacía con la capacidad indicada |
| put(key, value) | Modificadora | K key, V value | void | key ≠ null; si no, `NullPointerException` | Si la clave existía, su valor pasa a ser value y n no cambia; si no, H' = H ∪ {(key, value)} y n' = n + 1. Si α supera 0.75, se hace rehash al siguiente primo ≥ 2m sin perder pares | Inserta o actualiza un par clave-valor |
| remove(key) | Destructora | K key | V | key ≠ null; si no, `NullPointerException` | Si la clave existía, H' = H − {(key, v)}, n' = n − 1 y retorna v; si no, retorna null y H no cambia | Elimina un par y retorna su valor |
| get(key) | Analizadora | K key | V | key ≠ null; si no, `NullPointerException` | Retorna el valor asociado, o null si la clave no existe; H no cambia | Retorna el valor asociado a la clave |
| containsKey(key) | Analizadora | K key | boolean | key ≠ null; si no, `NullPointerException` | Retorna true si la clave existe; H no cambia | Indica si la clave existe |
| size() | Analizadora | ninguna | int | Ninguna | Retorna n | Retorna la cantidad de pares |
| isEmpty() | Analizadora | ninguna | boolean | Ninguna | Retorna true si n = 0 | Indica si la tabla está vacía |

## Complejidad

- put: O(1) promedio y amortizado, O(n) peor caso (todas las claves en un bucket); O(1) espacial, u O(n + m) durante el rehash
- get: O(1) promedio, O(n) peor caso; O(1) espacial
- remove: O(1) promedio, O(n) peor caso; O(1) espacial
- containsKey: O(1) promedio, O(n) peor caso; O(1) espacial
- size, isEmpty: O(1) temporal, O(1) espacial
- Espacio total de la estructura: O(n + m)

**Uso en el proyecto:**  
`HashTable<String, Vehicle>` en `VehicleManager` guarda los vehículos por ID (RF25). `HashTable<String, Incident>` en `IncidentManager` guarda los incidentes por ID (RF26) y conserva los resueltos como historial. Cuando `get` retorna null, los managers lanzan `VehicleNotFoundException` o `IncidentNotFoundException`.

---

# TAD: PriorityQueue (Cola de Prioridad)

**Objeto abstracto:**  
Colección de elementos donde cada uno tiene una prioridad. El elemento de mayor prioridad siempre sale primero. Implementada como un max-heap binario sobre un arreglo.

**Tipo de dato:**  
Multiconjunto finito `P = {e1, ..., en}` de elementos de tipo genérico `T`, ordenados por un `Comparator<T>` que se entrega al construir la cola, donde `compare(a, b) > 0` significa que a tiene más prioridad que b. Es mutable y se representa con un arreglo `heap[0..n−1]` que se interpreta como un árbol binario completo y que duplica su capacidad al llenarse.

**Invariante:**  
Para toda posición i > 0, el elemento en el padre (i − 1)/2 tiene prioridad mayor o igual que el de i (propiedad de heap). Por eso `heap[0]` siempre es el elemento de mayor prioridad. Los hijos de i están en 2i + 1 y 2i + 2.

## Operaciones

| Operación | Tipo | Entrada | Salida | Precondición | Poscondición | Descripción |
|---|---|---|---|---|---|---|
| PriorityQueue(comparator) | Constructora | Comparator\<T\> comparator | PriorityQueue\<T\> | comparator ≠ null; si no, `NullPointerException` | P = { } | Crea una cola vacía con el criterio de prioridad indicado |
| insert(element) | Modificadora | T element | void | element ≠ null; si no, `NullPointerException` | P' = P ∪ {element}; se mantiene la propiedad de heap | Inserta un elemento |
| extractMax() | Destructora | ninguna | T | La cola no está vacía; si no, `EmptyStructureException` | Retorna el de mayor prioridad y lo elimina; se mantiene la propiedad de heap | Elimina y retorna el elemento de mayor prioridad |
| remove(element) | Destructora | T element | boolean | Ninguna (si no está, no es un error) | Si el elemento está, se elimina, se mantiene la propiedad de heap y retorna true; si no, retorna false | Elimina un elemento específico, aunque no sea el máximo |
| peekMax() | Analizadora | ninguna | T | La cola no está vacía; si no, `EmptyStructureException` | Retorna el de mayor prioridad; P no cambia | Retorna el máximo sin eliminarlo |
| isEmpty() | Analizadora | ninguna | boolean | Ninguna | Retorna true si n = 0 | Indica si la cola está vacía |
| size() | Analizadora | ninguna | int | Ninguna | Retorna n | Retorna la cantidad de elementos |

## Complejidad

- insert: O(log n) temporal (sube por *siftUp*), O(1) amortizado si el arreglo debe crecer; O(1) espacial
- extractMax: O(log n) temporal (baja por *siftDown*), O(1) espacial
- peekMax: O(1) temporal, O(1) espacial
- remove(element): O(n) temporal (búsqueda lineal + reacomodo en O(log n)), O(1) espacial
- isEmpty, size: O(1) temporal, O(1) espacial
- Espacio total de la estructura: O(n)

**Uso en el proyecto:**  
`PriorityQueue<Incident>` en `IncidentManager` entrega en O(1) el incidente más urgente (RF27). Usa `IncidentPriorityOrder`: primero la gravedad (alta, media, baja), luego el más antiguo y por último el ID. `PriorityQueue<Vehicle>` en `DispatchManager.suggestVehicle` propone el vehículo candidato para un incidente (RF28) con `VehicleCandidateOrder`. También se usa como cola del algoritmo de Dijkstra en `RoadNetworkAnalyzer`.

---

# TAD: BinarySearchTree (Árbol Binario de Búsqueda)

**Objeto abstracto:**  
Estructura jerárquica de nodos donde cada nodo tiene máximo dos hijos. Para todo nodo, los elementos del subárbol izquierdo son menores y los del derecho son mayores según un criterio de orden.

**Tipo de dato:**  
Conjunto finito de elementos de tipo genérico `T`, sin repetidos, ordenados por un `Comparator<T>` que se entrega al construir el árbol. Es mutable y se representa con nodos que guardan `value`, `left` y `right`, una referencia `root` y un contador `size`.

**Invariante:**  
Para todo nodo N, todos los elementos del subárbol izquierdo son menores que N y todos los del subárbol derecho son mayores, según el comparador. No hay dos elementos iguales. El máximo es el nodo más a la derecha.

## Operaciones

| Operación | Tipo | Entrada | Salida | Precondición | Poscondición | Descripción |
|---|---|---|---|---|---|---|
| BinarySearchTree(comparator) | Constructora | Comparator\<T\> comparator | BinarySearchTree\<T\> | comparator ≠ null; si no, `NullPointerException` | Árbol vacío; root = null | Crea un árbol vacío con el criterio de orden indicado |
| insert(value) | Modificadora | T value | boolean | value ≠ null; si no, `NullPointerException` | Si no había un elemento igual, se inserta conservando el orden y retorna true; si ya existía, retorna false y el árbol no cambia | Inserta un elemento manteniendo el orden |
| remove(value) | Destructora | T value | boolean | value ≠ null (el comparador del proyecto no admite null) | Si existía, se elimina conservando el orden (hoja, un hijo o dos hijos) y retorna true; si no, retorna false | Elimina un elemento |
| contains(value) | Analizadora | T value | boolean | value ≠ null | Retorna true si el elemento existe; el árbol no cambia | Indica si el elemento existe |
| max() | Analizadora | ninguna | T | Ninguna (si está vacío retorna null) | Retorna el elemento mayor; el árbol no cambia | Retorna el elemento de mayor prioridad |
| toListDescending() | Analizadora | ninguna | LinkedList\<T\> | Ninguna | Retorna una lista con todos los elementos de mayor a menor; el árbol no cambia | Lista los elementos en orden descendente |
| size() | Analizadora | ninguna | int | Ninguna | Retorna n | Retorna la cantidad de elementos |
| isEmpty() | Analizadora | ninguna | boolean | Ninguna | Retorna true si n = 0 | Indica si el árbol está vacío |

## Complejidad

- insert, contains, max: O(log n) promedio, O(n) peor caso (árbol degenerado); O(1) espacial (iterativos)
- remove: O(log n) promedio, O(n) peor caso; O(h) espacial por la recursión
- toListDescending: O(n) temporal, O(n) espacial para la lista resultante
- size, isEmpty: O(1) temporal, O(1) espacial
- Espacio total de la estructura: O(n)

**Uso en el proyecto:**  
`BinarySearchTree<Incident>` en `IncidentManager` guarda los incidentes activos ordenados con `IncidentPriorityOrder`, el mismo criterio del heap, y `toListDescending` entrega el listado ordenado para el panel (RF1).
