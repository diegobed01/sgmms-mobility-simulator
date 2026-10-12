# Problema: "obtener el incidente más prioritario"

El operador necesita saber en todo momento cuál es el incidente activo más urgente. El orden es gravedad ALTA > MEDIA > BAJA; con la misma gravedad va primero el más antiguo (menor `generationTime`), y si persiste el empate, el de menor ID.
Las dos estructuras que se comparan usan el mismo comparador, `IncidentPriorityOrder`, así que siempre coinciden en cuál es el máximo.

## Comparación de complejidades

| Operación | BST (balanceado) | BST (degenerado) | Heap binario |
|---|---|---|---|
| Insertar un incidente | O(log n) | O(n) | O(log n) |
| Consultar el máximo | O(log n), bajando por la derecha | O(n) | **O(1)**, `heap[0]` |
| Extraer el máximo | O(log n) | O(n) | O(log n) |
| Eliminar un incidente cualquiera | O(log n) | O(n) | O(n), por la búsqueda lineal |
| Buscar por prioridad | O(log n) | O(n) | O(n) |
| Recorrer todos en orden | **O(n)**, inorden inverso | O(n) | O(n log n): habría que extraer todos y reinsertarlos |
| Espacio | O(n) nodos con 2 punteros | O(n) | O(n) en un arreglo contiguo, sin punteros |

## ¿Por qué el sistema mantiene ambas estructuras?

1. **Cada una es la mejor para una pregunta distinta.** El Panel de Incidentes necesita:
   - el **incidente de mayor prioridad**, y el heap lo da en **O(1)** siempre, sin depender de cómo se insertaron los datos;
   - la **lista completa ordenada** para mostrarla, y el BST la da con un recorrido inorden en **O(n)**, mientras que el heap tendría que vaciarse (O(n log n)).
2. **El heap no se degenera.** Es un árbol completo por construcción, así que su altura es siempre ⌊log₂ n⌋. El BST no se balancea solo: si los incidentes llegan ya ordenados por gravedad, se vuelve una lista y consultar el máximo cuesta O(n). El heap garantiza el acceso rápido al máximo en cualquier escenario.
3. **El BST permite buscar y borrar por prioridad en O(log n) en promedio.** En el heap, eliminar un incidente que no es el máximo cuesta O(n).
4. **Repartición entre cursos:** APO II exige el BST para almacenar los incidentes y CyED I exige el heap para el acceso al máximo. Al compartir `IncidentPriorityOrder`, ambas estructuras quedan alineadas.

**Costo de mantener ambas:** cada registro paga una inserción adicional de O(log n) y cada resolución paga una eliminación del heap. Esa eliminación es O(log n) cuando se resuelve el incidente más urgente, que es el caso típico, porque el código usa `extractMax` si el incidente está en el tope, y O(n) en el caso contrario. A cambio, la consulta más frecuente de la interfaz, "¿cuál es el más urgente?", cuesta O(1).

**Consistencia:** `IncidentManager` inserta y elimina en el BST, el heap, la cola de despacho y el hash dentro del mismo método `synchronized`, y siempre después de validar. Así las estructuras nunca quedan en un estado intermedio. `isConsistent()` lo verifica en las pruebas.
