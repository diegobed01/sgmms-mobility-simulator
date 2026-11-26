# Análisis de complejidad temporal y espacial — CyED I

**Notación.** n = número de elementos de la estructura; m = número de buckets de la tabla hash; α = n/m (factor de carga); L = número de elementos de un bucket.

**Contenido.**

- La **sección 1** analiza cuatro métodos **línea por línea**: Stack, Queue y HashTable.
- La **sección 2** resume la complejidad de todas las operaciones, obtenida con el mismo procedimiento.

---

## 1. Análisis línea por línea

### Procedimiento

Se usa el modelo de conteo de instrucciones de Cormen et al. (*Introduction to Algorithms*, capítulo 2):

- **Costo.** A cada línea se le asigna un costo constante cᵢ: lo que tarda en ejecutarse una vez. Una asignación, una comparación, un acceso a un atributo o un `return` son de costo constante.
- **Llamadas a otros métodos.** Si una línea llama a otro método, su costo es el de ese método, que se analiza aparte.
- **Veces ejecutada.** Se cuenta cuántas veces se ejecuta cada línea en el **mejor caso** y en el **peor caso**.
- **Condición de un ciclo.** Se evalúa una vez más que las vueltas del ciclo: la última evaluación es la que lo termina.
- **Tiempo total.** El tiempo total T(n) es la suma de *costo × veces*. Al final se conservan solo el término que más crece y la notación O.

Para la **complejidad espacial** se cuenta, línea por línea, qué memoria **adicional** reserva el método: variables locales, objetos nuevos y llamadas recursivas. No se cuenta la memoria que la estructura ya ocupaba antes de la llamada.

Los números de línea son los de los archivos en `src/main/java/model/structures/`.

---

### Método 1. `Stack.pop()` — tiempo constante

`Stack.pop` delega en `LinkedList.removeFirst`, así que se analizan los dos.

```java
// Stack.java
40  public T pop() {
41      if (isEmpty()) {
42          throw new EmptyStructureException("La pila está vacía.");
43      }
44      return list.removeFirst();
45  }

// LinkedList.java
75  public T removeFirst() {
76      if (isEmpty()) {
77          throw new EmptyStructureException("The list is empty");
78      }
79      T value = head.value;
80      head = head.next;
81      if (head == null) {
82          tail = null;
83      }
84      size--;
85      return value;
86  }
```

**Análisis temporal** (con la precondición cumplida: la pila no está vacía).

| Línea | Instrucción | Costo | Veces (mejor) | Veces (peor) |
|---|---|---|---|---|
| 41 | `isEmpty()`: compara `size == 0` | c₁ | 1 | 1 |
| 42 | `throw` | c₂ | 0 | 0 |
| 44 | llamada a `removeFirst()` | c₃ | 1 | 1 |
| 76 | `isEmpty()` | c₄ | 1 | 1 |
| 77 | `throw` | c₅ | 0 | 0 |
| 79 | `value = head.value` | c₆ | 1 | 1 |
| 80 | `head = head.next` | c₇ | 1 | 1 |
| 81 | `head == null` | c₈ | 1 | 1 |
| 82 | `tail = null` (solo si era el único elemento) | c₉ | 0 | 1 |
| 84 | `size--` | c₁₀ | 1 | 1 |
| 85 | `return value` | c₁₁ | 1 | 1 |

- Mejor caso: T(n) = c₁ + c₃ + c₄ + c₆ + c₇ + c₈ + c₁₀ + c₁₁ = **a**, una constante.
- Peor caso: T(n) = a + c₉ = **a'**, otra constante.

Ninguna línea depende de n: no hay ciclos ni llamadas que recorran la lista. Por eso **T(n) = O(1)** en el mejor, promedio y peor caso. Si la pila está vacía, se ejecutan solo las líneas 41 y 42, también en tiempo constante.

**Análisis espacial.**

| Línea | Memoria adicional |
|---|---|
| 79 | una variable local `value` (una referencia) |
| resto | no reservan memoria nueva; solo reasignan referencias que ya existían |

Espacio adicional: **O(1)**.

---

### Método 2. `Queue.remove(e)` → `LinkedList.remove(e)` — tiempo lineal

`Queue.remove(e)` delega en `LinkedList.remove(e)`, que es el método que se analiza. `HashTable.remove` también lo usa para borrar un par de su bucket.

```java
// LinkedList.java
134  public boolean remove(T element) {
135      Node<T> previous = null;
136      Node<T> current = head;
137      while (current != null) {
138          if (Objects.equals(current.value, element)) {
139              if (previous == null) {
140                  head = current.next;
141              } else {
142                  previous.next = current.next;
143              }
144              if (current == tail) {
145                  tail = previous;
146              }
147              size--;
148              return true;
149          }
150          previous = current;
151          current = current.next;
152      }
153      return false;
154  }
```

- **Mejor caso:** el elemento está en la cabeza.
- **Peor caso:** el elemento no está, o está en la última posición. Con el elemento ausente se recorren los n nodos.

**Análisis temporal.**

| Línea | Instrucción | Costo | Veces (mejor) | Veces (peor: no está) |
|---|---|---|---|---|
| 135 | `previous = null` | c₁ | 1 | 1 |
| 136 | `current = head` | c₂ | 1 | 1 |
| 137 | condición `current != null` | c₃ | 1 | n + 1 |
| 138 | `Objects.equals(...)` | c₄ | 1 | n |
| 139 | `previous == null` | c₅ | 1 | 0 |
| 140 | `head = current.next` | c₆ | 1 | 0 |
| 142 | `previous.next = current.next` | c₇ | 0 | 0 |
| 144 | `current == tail` | c₈ | 1 | 0 |
| 145 | `tail = previous` (solo si n = 1) | c₉ | 0 o 1 | 0 |
| 147 | `size--` | c₁₀ | 1 | 0 |
| 148 | `return true` | c₁₁ | 1 | 0 |
| 150 | `previous = current` | c₁₂ | 0 | n |
| 151 | `current = current.next` | c₁₃ | 0 | n |
| 153 | `return false` | c₁₄ | 0 | 1 |

**Mejor caso** (el elemento está en la cabeza):

T(n) = c₁ + c₂ + c₃ + c₄ + c₅ + c₆ + c₈ + c₁₀ + c₁₁ (+ c₉) = constante → **O(1)**

**Peor caso** (el elemento no está):

T(n) = c₁ + c₂ + c₃(n + 1) + c₄·n + c₁₂·n + c₁₃·n + c₁₄
     = (c₃ + c₄ + c₁₂ + c₁₃)·n + (c₁ + c₂ + c₃ + c₁₄)
     = a·n + b → **O(n)**

Si el elemento está en la última posición, el ciclo da n vueltas y las líneas 139 a 148 se ejecutan una vez, así que el resultado también es a·n + b.

**Caso promedio:** si el elemento está, y cada una de las n posiciones es igual de probable, el ciclo da en promedio (n + 1)/2 vueltas. Entonces T(n) = a·(n + 1)/2 + b, que sigue siendo **O(n)**.

**Análisis espacial.**

| Línea | Memoria adicional |
|---|---|
| 135 | variable local `previous` (una referencia) |
| 136 | variable local `current` (una referencia) |
| 137 a 153 | ninguna: el ciclo reutiliza las mismas dos variables en cada vuelta y no crea nodos |

Espacio adicional: **O(1)**, porque el número de variables no depende de n.

---

### Método 3. `HashTable.get(k)` → `findEntry(k)` — tiempo constante esperado

```java
// HashTable.java
 50  int indexFor(K key) {
 51      int h = key.hashCode();
 52      h = h ^ (h >>> 16);
 53      return (h & 0x7FFFFFFF) % buckets.length;
 54  }

 57  private Entry<K, V> findEntry(K key) {
 58      for (Entry<K, V> e : buckets[indexFor(key)]) {
 59          if (e.key.equals(key)) {
 60              return e;
 61          }
 62      }
 63      return null;
 64  }

100  public V get(K key) {
101      Objects.requireNonNull(key, "The key cannot be null");
102      Entry<K, V> e = findEntry(key);
103      return e == null ? null : e.value;
104  }
```

La línea 58 tiene dos partes:

- **El cálculo del bucket.** `indexFor` se ejecuta una vez. Sus líneas 51 a 53 son operaciones aritméticas de costo constante. Para claves `String`, Java guarda el `hashCode` en caché después de calcularlo la primera vez.
- **La condición del for-each.** Se evalúa con `hasNext()` del iterador de la `LinkedList` una vez por elemento del bucket, más una vez final.

Sea **L** la longitud del bucket de la clave.

- **Mejor caso:** la clave es la primera del bucket.
- **Peor caso:** la clave no está y el bucket tiene L elementos.

**Análisis temporal.**

| Línea | Instrucción | Costo | Veces (mejor) | Veces (peor: no está) |
|---|---|---|---|---|
| 101 | `requireNonNull(key)` | c₁ | 1 | 1 |
| 102 | llamada a `findEntry` | c₂ | 1 | 1 |
| 58 | `indexFor(key)` (líneas 51 a 53) | c₃ | 1 | 1 |
| 58 | condición del for-each (`hasNext`, `next`) | c₄ | 1 | L + 1 |
| 59 | `e.key.equals(key)` | c₅ | 1 | L |
| 60 | `return e` | c₆ | 1 | 0 |
| 63 | `return null` | c₇ | 0 | 1 |
| 103 | `return ... e.value` | c₈ | 1 | 1 |

- **Mejor caso:** T = c₁ + c₂ + c₃ + c₄ + c₅ + c₆ + c₈ → **O(1)**.
- **Peor caso, en función de L:** T(L) = (c₄ + c₅)·L + (c₁ + c₂ + c₃ + c₄ + c₇ + c₈) = a·L + b.

**¿Cuánto vale L?** Hay dos situaciones:

- **Promedio.** Si la función hash reparte las claves de forma uniforme, la longitud esperada de un bucket es α = n/m. La tabla mantiene α ≤ 0.75 con el rehash, así que T = a·α + b ≤ 0.75a + b, una constante → **O(1) promedio**.
- **Peor caso absoluto.** Si todas las claves caen en el mismo bucket, L = n y T(n) = a·n + b → **O(n)**.

**Análisis espacial.**

| Línea | Memoria adicional |
|---|---|
| 51 a 53 | una variable local `h` (un `int`) |
| 58 | un objeto iterador de la `LinkedList` y la variable `e` |
| 102 | la variable local `e` |

Espacio adicional: **O(1)**. El iterador tiene tamaño fijo y no copia el bucket.

---

### Método 4. `HashTable.rehash()` — tiempo lineal en n + m

```java
// HashTable.java
182  private void rehash() {
183      LinkedList<Entry<K, V>>[] old = buckets;
184      buckets = createBuckets(nextPrime(old.length * 2));
185      for (LinkedList<Entry<K, V>> bucket : old) {
186          for (Entry<K, V> e : bucket) {
187              buckets[indexFor(e.key)].addFirst(e);
188          }
189      }
190  }
```

Sea m la capacidad anterior, m' el nuevo primo (m' ≥ 2m) y Lⱼ la longitud del bucket j, con L₀ + L₁ + … + Lₘ₋₁ = n.

La línea 184 hace dos cosas:

- **`nextPrime(2m)`.** Prueba candidatos desde 2m hasta encontrar un primo, y cada prueba con `isPrime` cuesta O(√m). La cantidad de candidatos es la distancia al siguiente primo, que es pequeña. En la práctica este costo es menor que crear el arreglo.
- **`createBuckets(m')`.** Tiene un ciclo que crea una `LinkedList` vacía por cada posición, así que cuesta c·m'.

**Análisis temporal.** Siempre se recorren todos los buckets y todos los pares, así que no hay diferencia entre el mejor y el peor caso.

| Línea | Instrucción | Costo | Veces |
|---|---|---|---|
| 183 | `old = buckets` | c₁ | 1 |
| 184 | `nextPrime` + `createBuckets(m')` | c₂·m' + (costo de `nextPrime`) | 1 |
| 185 | condición del for externo | c₃ | m + 1 |
| 186 | condición del for interno | c₄ | Σ (Lⱼ + 1) = n + m |
| 187 | `indexFor` + `addFirst`, ambos O(1) | c₅ | n |

T(n, m) = c₁ + c₂·m' + c₃(m + 1) + c₄(n + m) + c₅·n

Como m' ≤ 2m + (distancia al siguiente primo), m' es proporcional a m. Entonces:

T(n, m) = a·n + b·m + c → **O(n + m)**

El rehash solo ocurre cuando n > 0.75m, es decir, cuando m < n/0.75 ≈ 1.33n. Como m es proporcional a n, el costo es **O(n)**.

**Costo amortizado.**

- La capacidad se duplica en cada rehash, así que entre dos rehash consecutivos hay que hacer cerca de n inserciones nuevas.
- Repartir el costo O(n) del rehash entre esas n inserciones da **O(1) amortizado** por cada `put`.

**Análisis espacial.**

| Línea | Memoria adicional |
|---|---|
| 183 | una referencia `old` al arreglo viejo |
| 184 | un arreglo nuevo de m' posiciones y m' listas vacías: O(m') |
| 185 y 186 | dos iteradores y las variables `bucket` y `e` |
| 187 | ninguna: `addFirst` crea un nodo de lista por par, pero el par (`Entry`) se reutiliza, no se copia |

- **Memoria nueva:** el arreglo de m' listas, que es O(m'), más los n nodos de las listas nuevas.
- **Memoria liberada:** al terminar se liberan el arreglo viejo y sus n nodos.
- **Pico durante el rehash:** conviven las dos tablas, así que el espacio adicional es **O(n + m)**. Fuera del rehash, la tabla ocupa O(n + m).

---

## 2. Resumen de complejidad por operación

Las tablas siguientes resumen el resultado del mismo procedimiento para todas las operaciones.

- **Columnas Mejor, Promedio y Peor:** son complejidad **temporal**.
- **Columna Espacio extra:** es complejidad **espacial** de la operación.
- **Línea "Espacio total":** es la memoria que ocupa toda la estructura.

### LinkedList\<T\> (simplemente enlazada con `head` y `tail`)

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

### Stack\<T\> (tope = cabeza de la lista)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| push | O(1) | O(1) | O(1) | O(1) | Delega en `addFirst`, que es O(1). |
| pop | O(1) | O(1) | O(1) | O(1) | Valida `isEmpty()` en O(1) y delega en `removeFirst`, que es O(1). |
| peek | O(1) | O(1) | O(1) | O(1) | Delega en `getFirst`. |
| isEmpty / size | O(1) | O(1) | O(1) | O(1) | Leen `size` de la lista. |

**Decisión de diseño:** si el tope fuera la cola (`tail`), `push` seguiría siendo O(1) con `addLast`, pero `pop` necesitaría el penúltimo nodo. En una lista simple eso obliga a recorrerla, así que costaría O(n).

### Queue\<T\> (frente = head, final = tail)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| enqueue | O(1) | O(1) | O(1) | O(1) | `addLast`, que es O(1) gracias a `tail`. |
| dequeue | O(1) | O(1) | O(1) | O(1) | `removeFirst`. |
| front | O(1) | O(1) | O(1) | O(1) | `getFirst`. |
| remove(e) | O(1) | O(n) | O(n) | O(1) | `LinkedList.remove`: búsqueda lineal. Se usa cuando un incidente recibe vehículo sin estar al frente. |

### HashTable\<K, V\> (encadenamiento, m primo, α ≤ 0.75)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| put | O(1) | O(1) amortizado | O(n) | O(1), u O(n + m) durante el rehash | `indexFor` es O(1) (aritmética de bits y módulo). `findEntry` recorre un bucket cuya longitud esperada es α ≤ 0.75 bajo hashing uniforme. En el peor caso todas las claves colisionan en un mismo bucket (lista de n). El rehash cuesta O(n + m), pero ocurre cada vez que n se duplica, así que su costo repartido entre las inserciones es O(1) amortizado. |
| get | O(1) | O(1) | O(n) | O(1) | `indexFor` + recorrido del bucket. El mejor caso es que la clave sea el primer nodo del bucket. |
| remove | O(1) | O(1) | O(n) | O(1) | `findEntry` + `LinkedList.remove` en el mismo bucket, de longitud esperada α. |
| containsKey | O(1) | O(1) | O(n) | O(1) | Igual que get. |
| keys / values | O(n + m) | O(n + m) | O(n + m) | O(n) | Recorre los m buckets y los n pares. |

**Espacio total:** O(n + m).

**Por qué m es primo:** con un módulo primo, las claves con patrones (consecutivas o múltiplos) se distribuyen mejor que con potencias de 2. El `XOR` con los 16 bits altos mezcla esos bits en los bajos, lo que importa porque nuestros IDs ("PAT-01", "PAT-02"...) tienen hashCodes muy parecidos.

### PriorityQueue\<T\> (heap binario sobre arreglo)

| Operación | Mejor | Promedio | Peor | Espacio extra | Justificación |
|---|---|---|---|---|---|
| insert | O(1) | O(log n) | O(log n) | O(1), u O(n) si crece | Coloca el elemento en `heap[size]` y hace `siftUp`, que sube a lo sumo la altura del árbol completo, ⌊log₂ n⌋. El mejor caso es que el nuevo elemento no supere a su padre. Cuando el arreglo se llena se duplica en O(n), lo que da O(1) amortizado. |
| extractMax | O(1) | O(log n) | O(log n) | O(1) | Mueve el último elemento a la raíz y hace `siftDown`, que baja a lo sumo ⌊log₂ n⌋ niveles comparando con dos hijos por nivel. |
| peekMax | O(1) | O(1) | O(1) | O(1) | El máximo siempre está en `heap[0]`. |
| remove(e) | O(1) | O(n) | O(n) | O(1) | `indexOf` es una búsqueda lineal, porque el heap no está ordenado para buscar. Después hay un `siftDown`/`siftUp` en O(log n). En total, O(n). |

### BinarySearchTree\<T\> (APO II, usado en la integración)

| Operación | Mejor | Promedio | Peor | Espacio extra |
|---|---|---|---|---|
| insert / contains | O(1) | O(log n) | O(n) | O(1) (iterativo) |
| remove | O(1) | O(log n) | O(n) | O(h) (recursivo) |
| max | O(1) | O(log n) | O(n) | O(1) |
| toListDescending | O(n) | O(n) | O(n) | O(n) + O(h) de pila |

El peor caso O(n) ocurre cuando el árbol degenera en lista, por ejemplo si los incidentes se insertan ya ordenados por prioridad.

### Operaciones integradas del modelo

| Método | Complejidad | Por qué |
|---|---|---|
| `IncidentManager.registerIncident` | O(h) + O(log n) | Hace cuatro cosas: inserta en el BST (O(h)), inserta en el heap (O(log n)), encola (O(1)) e inserta en el hash (O(1) amortizado). |
| `IncidentManager.getHighestPriorityIncident` | O(1) | Hace `peekMax` sobre el heap. |
| `IncidentManager.findIncidentById` | O(1) promedio | Consulta el hash. |
| `IncidentManager.updateIncident` (resolver) | O(log n) si es el más urgente; O(n) si no | Saca el incidente del BST (O(h)) y del heap: `extractMax` (O(log n)) si está en el tope, o `remove` (O(n)) si no. |
| `DispatchManager.suggestVehicle` | O(v log v) | Inserta en un heap los v vehículos compatibles y disponibles, y luego hace `peekMax`. |
| `Operator.move` / `Operator.undo` | O(1) | Hacen push o pop sobre la pila. |
| `DispatchManager.getLastAction` | O(1) | Hace `peek` sobre la pila. |
