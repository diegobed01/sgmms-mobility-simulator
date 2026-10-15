# Análisis de complejidad temporal y espacial — CyED I, Entrega 1

n = número de elementos de la estructura; m = número de buckets de la tabla hash; α = n/m (factor de carga); h = altura del BST.
La justificación de cada operación sigue lo que el código ejecuta línea por línea, no solo cuántos ciclos tiene.

## LinkedList\<T\> (simplemente enlazada con `head` y `tail`)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación (trazado) |
|---|---|---|---|---|---|
| addFirst | O(1) | O(1) | O(1) | O(1) | Crea un nodo, `node.next = head`, `head = node` y, si la lista estaba vacía, `tail = node`. Siempre son las mismas ~4 asignaciones, sin importar n. |
| addLast | O(1) | O(1) | O(1) | O(1) | Gracias a `tail` no recorre la lista: `tail.next = node; tail = node`. Sin `tail` sería O(n). |
| removeFirst | O(1) | O(1) | O(1) | O(1) | `head = head.next` y, si quedó vacía, `tail = null`. |
| getFirst / getLast | O(1) | O(1) | O(1) | O(1) | Lee directamente `head.value` o `tail.value`. |
| get(i) | O(1) | O(n) | O(n) | O(1) | El `for` avanza i nodos desde `head`. El mejor caso es i = 0; el peor, i = n − 1. En promedio recorre ~n/2 nodos, que es O(n). |
| remove(e) | O(1) | O(n) | O(n) | O(1) | El `while` compara con `equals` hasta encontrar e, guardando `previous` para desenlazar. El mejor caso es que e esté en la cabeza; el peor, que esté al final o no exista (recorre los n nodos). |
| contains(e) | O(1) | O(n) | O(n) | O(1) | Búsqueda lineal, igual que remove. |
| size / isEmpty / clear | O(1) | O(1) | O(1) | O(1) | `size` es un atributo; `clear` solo anula `head` y `tail`. |

**Espacio total:** O(n), un nodo por elemento.

## Stack\<T\> (tope = cabeza de la lista)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| push | O(1) | O(1) | O(1) | O(1) | Delega en `addFirst`, que es O(1). |
| pop | O(1) | O(1) | O(1) | O(1) | Valida `isEmpty()` en O(1) y delega en `removeFirst`, que es O(1). |
| peek | O(1) | O(1) | O(1) | O(1) | Delega en `getFirst`. |
| isEmpty / size | O(1) | O(1) | O(1) | O(1) | Leen `size` de la lista. |

**Decisión de diseño:** si el tope fuera la cola (`tail`), `push` seguiría siendo O(1) con `addLast`, pero `pop` necesitaría el penúltimo nodo. En una lista simple eso obliga a recorrerla, así que costaría O(n).

## Queue\<T\> (frente = head, final = tail)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| enqueue | O(1) | O(1) | O(1) | O(1) | `addLast`, que es O(1) gracias a `tail`. |
| dequeue | O(1) | O(1) | O(1) | O(1) | `removeFirst`. |
| front | O(1) | O(1) | O(1) | O(1) | `getFirst`. |
| remove(e) | O(1) | O(n) | O(n) | O(1) | `LinkedList.remove`: búsqueda lineal. Se usa cuando un incidente recibe vehículo sin estar al frente. |

## HashTable\<K, V\> (encadenamiento, m primo, α ≤ 0.75)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| put | O(1) | O(1) amortizado | O(n) | O(1), u O(n + m) durante el rehash | `indexFor` es O(1) (aritmética de bits y módulo). `findEntry` recorre un bucket cuya longitud esperada es α ≤ 0.75 bajo hashing uniforme. En el peor caso todas las claves colisionan en un mismo bucket (lista de n). El rehash cuesta O(n + m), pero ocurre cada vez que n se duplica, así que su costo repartido entre las inserciones es O(1) amortizado. |
| get | O(1) | O(1) | O(n) | O(1) | `indexFor` + recorrido del bucket. El mejor caso es que la clave sea el primer nodo del bucket. |
| remove | O(1) | O(1) | O(n) | O(1) | `findEntry` + `LinkedList.remove` en el mismo bucket, de longitud esperada α. |
| containsKey | O(1) | O(1) | O(n) | O(1) | Igual que get. |
| keys / values | O(n + m) | O(n + m) | O(n + m) | O(n) | Recorre los m buckets y los n pares. |

**Espacio total:** O(n + m).

**Por qué m es primo:** con un módulo primo, las claves con patrones (consecutivas o múltiplos) se distribuyen mejor que con potencias de 2. El `XOR` con los 16 bits altos mezcla esos bits en los bajos, lo que importa porque nuestros IDs ("PAT-01", "PAT-02"...) tienen hashCodes muy parecidos.

## PriorityQueue\<T\> (heap binario sobre arreglo)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| insert | O(1) | O(log n) | O(log n) | O(1), u O(n) si crece | Coloca el elemento en `heap[size]` y hace `siftUp`, que sube a lo sumo la altura del árbol completo, ⌊log₂ n⌋. El mejor caso es que el nuevo elemento no supere a su padre. Cuando el arreglo se llena se duplica en O(n), lo que da O(1) amortizado. |
| extractMax | O(1) | O(log n) | O(log n) | O(1) | Mueve el último elemento a la raíz y hace `siftDown`, que baja a lo sumo ⌊log₂ n⌋ niveles comparando con dos hijos por nivel. |
| peekMax | O(1) | O(1) | O(1) | O(1) | El máximo siempre está en `heap[0]`. |
| remove(e) | O(1) | O(n) | O(n) | O(1) | `indexOf` es una búsqueda lineal, porque el heap no está ordenado para buscar. Después hay un `siftDown`/`siftUp` en O(log n). En total, O(n). |

## BinarySearchTree\<T\> (APO II, usado en la integración)

| Operación | Mejor | Promedio | Peor | Espacio extra |
|---|---|---|---|---|
| insert / contains | O(1) | O(log n) | O(n) | O(1) (iterativo) |
| remove | O(1) | O(log n) | O(n) | O(h) (recursivo) |
| max | O(1) | O(log n) | O(n) | O(1) |
| toListDescending | O(n) | O(n) | O(n) | O(n) + O(h) de pila |

El peor caso O(n) ocurre cuando el árbol degenera en lista, por ejemplo si los incidentes se insertan ya ordenados por prioridad.

## Operaciones integradas del modelo

| Método | Complejidad | Por qué |
|---|---|---|
| `IncidentManager.registerIncident` | O(h) + O(log n) | Hace cuatro cosas: inserta en el BST (O(h)), inserta en el heap (O(log n)), encola (O(1)) e inserta en el hash (O(1) amortizado). |
| `IncidentManager.getHighestPriorityIncident` | O(1) | Hace `peekMax` sobre el heap. |
| `IncidentManager.findIncidentById` | O(1) promedio | Consulta el hash. |
| `IncidentManager.updateIncident` (resolver) | O(log n) si es el más urgente; O(n) si no | Saca el incidente del BST (O(h)) y del heap: `extractMax` (O(log n)) si está en el tope, o `remove` (O(n)) si no. |
| `DispatchManager.suggestVehicle` | O(v log v) | Inserta en un heap los v vehículos compatibles y disponibles, y luego hace `peekMax`. |
| `Operator.move` / `Operator.undo` | O(1) | Hacen push o pop sobre la pila. |
| `DispatchManager.getLastAction` | O(1) | Hace `peek` sobre la pila. |
