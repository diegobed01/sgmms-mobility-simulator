# Especificación de Tipos Abstractos de Datos — CyED I, Entrega 1

Notación: `<e1, e2, ..., en>` es una secuencia de n elementos; `n = 0` es la secuencia vacía `< >`.
Todas las estructuras son genéricas e independientes del dominio. Están en el paquete `model.structures`.

---

## TAD LinkedList\<T\>

**Conjunto de valores:** secuencias finitas `L = <e1, e2, ..., en>`, con n ≥ 0 y cada ei de tipo T.

**Invariante:** `size = n`; `n = 0 ⇔ head = null ⇔ tail = null`; si `n > 0`, `head` apunta a e1, `tail` apunta a en y `tail.next = null`.

| Operación | Tipo | Precondición | Poscondición |
|---|---|---|---|
| `addFirst(e)` | LinkedList × T → LinkedList | — | L' = <e, e1, ..., en>, size' = n + 1 |
| `addLast(e)` | LinkedList × T → LinkedList | — | L' = <e1, ..., en, e>, size' = n + 1 |
| `removeFirst()` | LinkedList → T × LinkedList | n > 0 (si no, `EmptyStructureException`) | retorna e1; L' = <e2, ..., en> |
| `getFirst()` | LinkedList → T | n > 0 | retorna e1; L sin cambios |
| `getLast()` | LinkedList → T | n > 0 | retorna en; L sin cambios |
| `get(i)` | LinkedList × int → T | 0 ≤ i < n (si no, `IndexOutOfBoundsException`) | retorna e(i+1); L sin cambios |
| `remove(e)` | LinkedList × T → boolean | — | si existe k con ek = e (primera ocurrencia), L' = L sin ek y retorna true; si no, retorna false y L no cambia |
| `contains(e)` | LinkedList × T → boolean | — | retorna true ⇔ ∃ k: ek = e |
| `size()` | LinkedList → int | — | retorna n |
| `isEmpty()` | LinkedList → boolean | — | retorna n = 0 |
| `clear()` | LinkedList → LinkedList | — | L' = < > |

---

## TAD Stack\<T\>

**Conjunto de valores:** secuencias `S = <e1, ..., en>`, con n ≥ 0, donde **en es el tope**. Política LIFO.

**Invariante:** solo el tope es accesible. En la implementación, el tope es la cabeza de la LinkedList.

| Operación | Tipo | Precondición | Poscondición |
|---|---|---|---|
| `push(e)` | Stack × T → Stack | — | S' = <e1, ..., en, e>; el nuevo tope es e |
| `pop()` | Stack → T × Stack | n > 0 (si no, `EmptyStructureException`) | retorna en; S' = <e1, ..., en-1> |
| `peek()` | Stack → T | n > 0 (si no, `EmptyStructureException`) | retorna en; S sin cambios |
| `isEmpty()` | Stack → boolean | — | retorna n = 0 |
| `size()` | Stack → int | — | retorna n |

**Uso en el SGMMS:** `Stack<Movement>` guarda los movimientos del operador (RF21), con deshacer con U. `Stack<OperatorAction>` guarda las acciones de gestión (RF22) y permite consultar la última con peek.

---

## TAD Queue\<T\>

**Conjunto de valores:** secuencias `Q = <e1, ..., en>`, con n ≥ 0, donde **e1 es el frente** y en es el final. Política FIFO.

**Invariante:** se inserta solo por el final y se retira solo por el frente. En la implementación, el frente es head y el final es tail de la LinkedList.

| Operación | Tipo | Precondición | Poscondición |
|---|---|---|---|
| `enqueue(e)` | Queue × T → Queue | — | Q' = <e1, ..., en, e> |
| `dequeue()` | Queue → T × Queue | n > 0 (si no, `EmptyStructureException`) | retorna e1; Q' = <e2, ..., en> |
| `front()` | Queue → T | n > 0 (si no, `EmptyStructureException`) | retorna e1; Q sin cambios |
| `remove(e)` | Queue × T → boolean | — | elimina la primera ocurrencia de e conservando el orden de los demás; retorna si existía |
| `isEmpty()` | Queue → boolean | — | retorna n = 0 |
| `size()` | Queue → int | — | retorna n |

**Uso en el SGMMS:** la cola de despacho `Queue<Incident>` (RF23) contiene los incidentes sin vehículo, por orden de llegada. La cola de eventos `Queue<SimulationEvent>` (RF24) la consume la interfaz.

> `remove(e)` es una operación adicional, no estándar en una cola. Se necesita porque un incidente puede recibir vehículo sin estar al frente, por ejemplo cuando el operador elige otro desde el panel.

---

## TAD HashTable\<K, V\>

**Conjunto de valores:** conjuntos finitos de pares `H = {(k1, v1), ..., (kn, vn)}` con claves distintas (ki ≠ kj si i ≠ j) y ki ≠ null.

**Invariante:**
- Cada par (k, v) está en el bucket `h(k) = ((k.hashCode() XOR (k.hashCode() >>> 16)) AND 0x7FFFFFFF) mod m`, donde m es la capacidad, siempre un número primo.
- Factor de carga α = n / m ≤ 0.75.
- Cada bucket es una LinkedList propia (encadenamiento).

| Operación | Tipo | Precondición | Poscondición |
|---|---|---|---|
| `put(k, v)` | HashTable × K × V → HashTable | k ≠ null | si k ya estaba, su valor pasa a ser v (n no cambia); si no, H' = H ∪ {(k, v)}, n' = n + 1, y si α > 0.75 se hace rehash a m' = primo ≥ 2m |
| `get(k)` | HashTable × K → V | k ≠ null | retorna v si (k, v) ∈ H; si no, null |
| `remove(k)` | HashTable × K → V | k ≠ null | si (k, v) ∈ H: H' = H − {(k, v)} y retorna v; si no, retorna null |
| `containsKey(k)` | HashTable × K → boolean | k ≠ null | retorna ∃ v: (k, v) ∈ H |
| `size()` | HashTable → int | — | retorna n |
| `isEmpty()` | HashTable → boolean | — | retorna n = 0 |

**Uso en el SGMMS:** `HashTable<String, Vehicle>` guarda los vehículos por ID (RF25) y `HashTable<String, Incident>` guarda los incidentes por ID (RF26). Si el ID no existe, los managers lanzan `VehicleNotFoundException` o `IncidentNotFoundException`.

---

## TAD PriorityQueue\<T\> (max-heap)

**Conjunto de valores:** multiconjuntos finitos `P = {e1, ..., en}` de elementos de T, junto con un orden total `≻` definido por un Comparator, donde `compare(a, b) > 0 ⇔ a ≻ b` (a tiene más prioridad).

**Invariante (propiedad de heap):** el arreglo `heap[0..n-1]` representa un árbol binario completo en orden por niveles, con `padre(i) = (i − 1) / 2`, `izq(i) = 2i + 1` y `der(i) = 2i + 2`. Para todo i > 0 se cumple `heap[padre(i)] ⪰ heap[i]`. Por eso `heap[0]` siempre es el máximo.

| Operación | Tipo | Precondición | Poscondición |
|---|---|---|---|
| `insert(e)` | PQ × T → PQ | e ≠ null | P' = P ∪ {e}; se mantiene la propiedad de heap |
| `extractMax()` | PQ → T × PQ | n > 0 (si no, `EmptyStructureException`) | retorna m = máx≻(P); P' = P − {m}; se mantiene la propiedad de heap |
| `peekMax()` | PQ → T | n > 0 (si no, `EmptyStructureException`) | retorna máx≻(P); P sin cambios |
| `remove(e)` | PQ × T → boolean | — | si e ∈ P: P' = P − {e} y retorna true; si no, retorna false |
| `isEmpty()` | PQ → boolean | — | retorna n = 0 |
| `size()` | PQ → int | — | retorna n |

**Uso en el SGMMS:**
- `PriorityQueue<Incident>` (RF27) usa `IncidentPriorityOrder`: gravedad ALTA > MEDIA > BAJA, luego menor `generationTime` y luego menor ID. Es el mismo orden del BST.
- `PriorityQueue<Vehicle>` (RF28) usa `VehicleCandidateOrder` para proponer el vehículo candidato.
