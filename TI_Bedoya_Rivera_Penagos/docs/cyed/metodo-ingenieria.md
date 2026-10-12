# Método de ingeniería — Tabla hash para el registro de vehículos e incidentes (RF25, RF26)

## 1. Identificación del problema

El Panel de Incidentes y el despacho consultan constantemente vehículos e incidentes **por su ID**: asignar el vehículo "AMB-02" al incidente "INC-7", cambiar el estado de un vehículo o resolver un incidente. Durante una simulación hay decenas o cientos de incidentes, y cada acción del operador o del hilo de simulación hace varias búsquedas.

**Necesidades:**
- Búsqueda, inserción y eliminación por clave en tiempo esperado O(1).
- Informar con una excepción propia cuando el ID no existe (`VehicleNotFoundException`, `IncidentNotFoundException`).
- No usar `HashMap` ni otras colecciones de `java.util`, y construir toda estructura lineal interna sobre la LinkedList propia (RT-01, RT-02).
- La estructura debe ser serializable para guardar la partida (RF16).

## 2. Recopilación de información

- **Tabla hash:** un arreglo de m posiciones, donde una función hash h(k) asigna cada clave a una posición. Con hashing uniforme, el costo esperado de una operación es O(1 + α), con α = n/m.
- **Colisiones:** dos estrategias clásicas.
  - *Encadenamiento:* cada posición guarda una lista con los pares que caen en ella.
  - *Direccionamiento abierto:* se sondea otra posición (lineal, cuadrática o doble hash).
- **`String.hashCode()`** en Java calcula s[0]·31^(n−1) + … + s[n−1]. IDs como "PAT-01" y "PAT-02" producen hashCodes que solo difieren en los bits bajos.
- La literatura recomienda α ≤ 0.75 con encadenamiento y una capacidad prima cuando la reducción se hace con módulo.

## 3. Búsqueda de soluciones creativas (alternativas)

| # | Alternativa | Descripción |
|---|---|---|
| A1 | Lista enlazada sin índice | Guardar todo en la LinkedList y buscar linealmente. |
| A2 | Arreglo ordenado + búsqueda binaria | Mantener los IDs ordenados. |
| A3 | BST por ID | Árbol binario de búsqueda con clave = ID. |
| A4 | Tabla hash con direccionamiento abierto | Sondeo lineal en un arreglo. |
| A5 | Tabla hash con encadenamiento sobre LinkedList propia | Arreglo de buckets, donde cada bucket es una LinkedList de pares (k, v). |

## 4. Transición de ideas a diseños preliminares

- **A1:** búsqueda O(n). Se descarta para un acceso tan frecuente.
- **A2:** búsqueda O(log n), pero insertar cuesta O(n) por el corrimiento, y se generan incidentes continuamente.
- **A3:** O(log n) en promedio, pero O(n) si se degenera. Los IDs se generan en orden ("INC-1", "INC-2"...), lo que produciría exactamente ese peor caso.
- **A4:** O(1) en promedio, pero eliminar exige marcas de "borrado" (lápidas), y con α alto se forman grupos de colisiones (*clustering*). Además no reutiliza la LinkedList, que RT-02 exige.
- **A5:** O(1) en promedio, eliminación simple (se borra el nodo de la lista), tolera bien las colisiones y reutiliza la LinkedList propia.

## 5. Evaluación y selección

Criterios (peso): **C1** complejidad de buscar, insertar y eliminar (40 %); **C2** cumplimiento de RT-02, es decir, usar la LinkedList propia (25 %); **C3** simplicidad de la eliminación (20 %); **C4** robustez ante IDs secuenciales (15 %). Escala de 1 a 5.

| Alternativa | C1 (40 %) | C2 (25 %) | C3 (20 %) | C4 (15 %) | Total |
|---|---|---|---|---|---|
| A1 Lista | 1 | 5 | 4 | 5 | 3.15 |
| A2 Arreglo ordenado | 3 | 2 | 2 | 5 | 2.85 |
| A3 BST | 3 | 3 | 3 | 1 | 2.70 |
| A4 Hash abierto | 5 | 1 | 2 | 3 | 3.10 |
| **A5 Hash encadenado** | **5** | **5** | **5** | **4** | **4.85** |

**Se selecciona A5.**

## 6. Diseño (especificaciones)

- **TAD:** ver `TADs.md`, sección HashTable\<K, V\>.
- **Representación:** `LinkedList<Entry<K,V>>[] buckets`, `int size`. Cada `Entry` guarda la clave (final) y el valor.
- **Función hash:** `h = key.hashCode(); h ^= (h >>> 16); índice = (h & 0x7FFFFFFF) % m`.
  - El XOR mezcla los bits altos en los bajos, lo que dispersa IDs parecidos.
  - La máscara elimina el signo, para que el índice nunca sea negativo.
  - m es primo, para que el módulo distribuya mejor.
- **Capacidad inicial:** 11, que es primo.
- **Factor de carga máximo:** 0.75. Al superarlo se hace *rehash* al siguiente primo ≥ 2m, y todos los pares se reinsertan.
- **Clave nula:** se rechaza con `NullPointerException`, porque es una precondición del TAD.

## 7. Implementación

- `model/structures/IHashTable.java`: el contrato del TAD.
- `model/structures/HashTable.java`: la implementación, con Javadoc de complejidad.
- Integración:
  - `VehicleManager` usa `HashTable<String, Vehicle>` (RF25).
  - `IncidentManager` usa `HashTable<String, Incident>` (RF26). Este índice conserva también los incidentes resueltos para el historial; el BST y el heap solo guardan los activos.

## 8. Pruebas

`HashTableTest` (7 casos):

| Caso | Qué verifica |
|---|---|
| putAndGet | Inserción y consulta básicas. |
| putExistingKeyReplacesValueWithoutGrowing | Reemplazo de valor sin aumentar size. |
| getMissingKeyReturnsNull | Clave inexistente. |
| removeReturnsValueAndDeletesKey | Eliminación y doble eliminación. |
| **collisionsAreResolvedByChaining** | "Aa" y "BB" tienen el mismo hashCode (2112), así que caen en el mismo bucket; ambas se recuperan y al borrar una la otra sigue. |
| rehashKeepsLoadFactorAndAllKeys | Tras 100 inserciones la capacidad crece, α ≤ 0.75 y ninguna clave se pierde. |
| nullKeyThrows | Precondición k ≠ null. |

Integración: `CyedIntegrationTest.unknownIdsThrowDomainExceptions` y `resolveKeepsHashAndTreeConsistent`.
