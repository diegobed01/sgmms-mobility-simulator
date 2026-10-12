# Historias de usuario SGMMS



## HU-01: Navegar entre escenarios (RF-01)

* **Título:** Navegar entre escenarios
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** cambiar entre el Centro de Monitoreo, el Mapa de Tráfico y el Panel de Incidentes
* **Para:** acceder a la información que necesito en cada momento sin reiniciar la simulación

**Criterios de aceptación:**

**Scenario:** Ir al Mapa de Tráfico desde el Centro de Monitoreo

* **Given** el operador se encuentra en el Centro de Monitoreo
* **When** hace clic en el botón "Mapa de Tráfico"
* **Then** el sistema muestra el escenario del Mapa de Tráfico

**Scenario:** Ir al Panel de Incidentes desde el Mapa de Tráfico

* **Given** el operador se encuentra en el Mapa de Tráfico
* **When** hace clic en el botón "Panel de Incidentes"
* **Then** el sistema muestra el escenario del Panel de Incidentes

**Scenario:** Conservar el estado de la simulación al cambiar de escenario

* **Given** la simulación está en ejecución con incidentes activos
* **When** el operador cambia de un escenario a otro
* **Then** los incidentes activos, los vehículos y el puntaje permanecen sin cambios



## HU-02: Mostrar indicadores del Centro de Monitoreo (RF-02)

* **Título:** Mostrar indicadores del Centro de Monitoreo
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver el nombre del sistema, el puntaje, los incidentes activos por tipo y los vehículos disponibles
* **Para:** conocer de un vistazo el estado general de la ciudad

**Criterios de aceptación:**

**Scenario:** Visualizar los indicadores al abrir el Centro de Monitoreo

* **Given** la simulación está en ejecución
* **When** el operador abre el Centro de Monitoreo
* **Then** el sistema muestra el nombre del sistema, el puntaje, el total de incidentes activos, los accidentes, los robos, los incendios y los vehículos disponibles

**Scenario:** Actualizar los indicadores cuando aparece un incidente

* **Given** el operador está en el Centro de Monitoreo y hay 2 robos activos
* **When** el sistema genera un nuevo robo
* **Then** el indicador de robos muestra 3 y el total de incidentes activos aumenta en 1

**Scenario:** Actualizar los indicadores cuando se resuelve un incidente

* **Given** hay 1 incendio activo y el puntaje es 0
* **When** el incendio de gravedad alta se resuelve
* **Then** el indicador de incendios muestra 0 y el puntaje aumenta



## HU-03: Dibujar el mapa de la ciudad (RF-03)

* **Título:** Dibujar el mapa de la ciudad
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver un mapa 2D con las zonas residenciales, comerciales, vías principales, límites y rutas
* **Para:** ubicarme en la ciudad y decidir a dónde enviar los vehículos

**Criterios de aceptación:**

**Scenario:** Dibujar el mapa a partir de la matriz cargada

* **Given** la matriz del mapa fue cargada correctamente
* **When** el operador abre el Mapa de Tráfico
* **Then** el sistema dibuja las zonas residenciales, las zonas comerciales, las vías principales, los obstáculos y los límites de la ciudad

**Scenario:** Distinguir visualmente cada tipo de zona

* **Given** el mapa está dibujado
* **When** el operador observa el mapa
* **Then** cada tipo de zona se muestra con un color o símbolo distinto

**Scenario:** Mapa no disponible por falta de configuración

* **Given** no se cargó ninguna matriz del mapa
* **When** el operador abre el Mapa de Tráfico
* **Then** el sistema muestra el mensaje "No hay un mapa cargado" y no se cierra



## HU-04: Dibujar vehículos e incidentes en el mapa (RF-04)

* **Título:** Dibujar vehículos e incidentes en el mapa
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver sobre el mapa la posición de los vehículos y de los incidentes activos
* **Para:** saber qué recursos están cerca de cada emergencia

**Criterios de aceptación:**

**Scenario:** Mostrar vehículos en su posición actual

* **Given** hay 3 vehículos registrados con posiciones definidas
* **When** el operador observa el Mapa de Tráfico
* **Then** el sistema dibuja cada vehículo en su posición actual con un símbolo según su tipo

**Scenario:** Mostrar un incidente nuevo en el mapa

* **Given** el Mapa de Tráfico está visible
* **When** el sistema genera un incidente en una posición válida
* **Then** el sistema dibuja el incidente en esa posición con un símbolo según su tipo

**Scenario:** Retirar un incidente resuelto del mapa

* **Given** hay un incidente activo dibujado en el mapa
* **When** el incidente se marca como resuelto
* **Then** el sistema deja de dibujarlo en el mapa

**Scenario:** Actualizar la posición de un vehículo en movimiento

* **Given** un vehículo se desplaza hacia un incidente
* **When** avanza un ciclo de la simulación
* **Then** el sistema dibuja el vehículo en su nueva posición



## HU-05: Mover al operador por el mapa (RF-05)

* **Título:** Mover al operador por el mapa
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** desplazarme por el mapa con las teclas W/A/S/D o las flechas
* **Para:** recorrer la ciudad e interactuar con zonas, vehículos e incidentes

**Criterios de aceptación:**

**Scenario:** Movimiento válido hacia una casilla libre

* **Given** el operador está en la posición (3, 3) y la casilla (3, 4) está libre
* **When** presiona la tecla "D" o la flecha derecha
* **Then** el operador se ubica en la posición (3, 4)

**Scenario:** Movimiento bloqueado por un obstáculo

* **Given** el operador está en la posición (3, 3) y la casilla (2, 3) es un obstáculo
* **When** presiona la tecla "W" o la flecha arriba
* **Then** el operador permanece en (3, 3) y el sistema indica que el movimiento no es permitido

**Scenario:** Movimiento bloqueado por el límite del mapa

* **Given** el operador está en el borde izquierdo del mapa
* **When** presiona la tecla "A" o la flecha izquierda
* **Then** el operador permanece en su posición y el sistema indica que no puede salir del mapa

**Scenario:** Movimiento bloqueado por una zona restringida

* **Given** la casilla de destino pertenece a una zona restringida
* **When** el operador intenta moverse hacia ella
* **Then** el operador permanece en su posición y el sistema indica que la zona está restringida



## HU-06: Registrar incidente (RF-06)

* **Título:** Registrar incidente
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** registrar un incidente con su tipo, ubicación, gravedad y descripción
* **Para:** dejar constancia de la emergencia y poder atenderla

**Criterios de aceptación:**

**Scenario:** Registro exitoso de un incidente

* **Given** el operador está en el Panel de Incidentes
* **When** registra un incidente de tipo "robo" con ubicación válida, gravedad "media" y una descripción
* **Then** el sistema crea el incidente con un ID único, estado "Pendiente", la fecha y hora de generación y lo agrega a la lista de incidentes activos

**Scenario:** Registro fallido por ubicación inválida

* **Given** el operador está en el Panel de Incidentes
* **When** intenta registrar un incidente con una ubicación fuera del mapa
* **Then** el sistema rechaza el registro y muestra el mensaje "La ubicación del incidente no es válida"

**Scenario:** Registro fallido por datos incompletos

* **Given** el operador está en el Panel de Incidentes
* **When** intenta registrar un incidente sin tipo o sin gravedad
* **Then** el sistema rechaza el registro y muestra el mensaje "Faltan datos obligatorios del incidente"



## HU-07: Consultar incidentes (RF-07)

* **Título:** Consultar incidentes
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver la lista de incidentes activos con su ID, tipo, ubicación, gravedad, estado y vehículo asignado
* **Para:** decidir qué emergencia atender y hacerle seguimiento

**Criterios de aceptación:**

**Scenario:** Listar los incidentes activos

* **Given** hay 3 incidentes activos
* **When** el operador abre el Panel de Incidentes
* **Then** el sistema muestra los 3 incidentes con ID, tipo, ubicación, gravedad, estado y vehículo asignado

**Scenario:** Mostrar un incidente sin vehículo asignado

* **Given** existe un incidente en estado "Pendiente"
* **When** el operador consulta la lista
* **Then** el campo de vehículo asignado de ese incidente aparece vacío o como "Sin asignar"

**Scenario:** Consultar cuando no hay incidentes activos

* **Given** no hay incidentes activos
* **When** el operador abre el Panel de Incidentes
* **Then** el sistema muestra el mensaje "No hay incidentes activos"



## HU-08: Actualizar estado de un incidente (RF-08)

* **Título:** Actualizar estado de un incidente
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** cambiar el estado de un incidente entre Pendiente, En proceso y Resuelto
* **Para:** reflejar el avance real de la atención

**Criterios de aceptación:**

**Scenario:** Transición válida de Pendiente a En proceso

* **Given** existe un incidente en estado "Pendiente" con un vehículo asignado
* **When** el estado del incidente cambia a "En proceso"
* **Then** el sistema guarda el nuevo estado y lo muestra en el Panel de Incidentes

**Scenario:** Transición válida de En proceso a Resuelto

* **Given** existe un incidente en estado "En proceso"
* **When** el estado del incidente cambia a "Resuelto"
* **Then** el sistema guarda el nuevo estado y registra la hora de resolución

**Scenario:** Transición inválida de Pendiente a Resuelto

* **Given** existe un incidente en estado "Pendiente"
* **When** se intenta cambiar su estado a "Resuelto"
* **Then** el sistema rechaza el cambio y muestra el mensaje "Transición de estado no permitida"

**Scenario:** Incidente inexistente

* **Given** no existe un incidente con el ID indicado
* **When** se intenta actualizar su estado
* **Then** el sistema muestra el mensaje "El incidente no existe"



## HU-09: Generar robos aleatorios (RF-09)

* **Título:** Generar robos aleatorios
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema genere robos de forma aleatoria con más probabilidad en zonas comerciales
* **Para:** enfrentar situaciones realistas y no predecibles

**Criterios de aceptación:**

**Scenario:** Generación de un robo en una zona comercial

* **Given** la simulación está en ejecución
* **When** el sistema evalúa un ciclo y el resultado aleatorio cae dentro de la probabilidad de robo de una zona comercial
* **Then** el sistema crea un incidente de tipo "robo" ubicado en esa zona comercial

**Scenario:** Probabilidad menor en vías principales

* **Given** la probabilidad de robo en vías principales es menor que en zonas comerciales
* **When** se simulan muchos ciclos
* **Then** los robos generados en vías principales son menos frecuentes que en zonas comerciales

**Scenario:** Sin generación cuando el resultado aleatorio supera la probabilidad

* **Given** la simulación está en ejecución
* **When** el resultado aleatorio de un ciclo supera la probabilidad de robo
* **Then** el sistema no crea ningún robo en ese ciclo



## HU-10: Generar incendios aleatorios (RF-10)

* **Título:** Generar incendios aleatorios
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema genere incendios de forma aleatoria en zonas residenciales, comerciales o puntos definidos
* **Para:** tener emergencias variadas que exijan el uso de camiones de bomberos

**Criterios de aceptación:**

**Scenario:** Generación de un incendio en una zona permitida

* **Given** la simulación está en ejecución
* **When** el sistema evalúa un ciclo y el resultado aleatorio activa un incendio
* **Then** el sistema crea un incidente de tipo "incendio" en una zona residencial, comercial o punto definido

**Scenario:** No generar incendios en casillas no permitidas

* **Given** existen casillas de obstáculo o fuera de las zonas definidas
* **When** el sistema genera un incendio
* **Then** la ubicación del incendio nunca corresponde a un obstáculo ni a una casilla fuera del mapa

**Scenario:** Incendio generado con gravedad definida

* **Given** se genera un incendio
* **When** el sistema lo registra
* **Then** el incendio tiene una gravedad "alta", "media" o "baja" y estado "Pendiente"



## HU-11: Generar accidente por colisión (RF-11)

* **Título:** Generar accidente por colisión
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que se genere un accidente cuando dos vehículos intentan ocupar la misma posición
* **Para:** reflejar los riesgos del tráfico en la ciudad

**Criterios de aceptación:**

**Scenario:** Colisión entre dos vehículos

* **Given** dos vehículos se dirigen a la misma posición
* **When** ambos intentan ocupar esa posición en el mismo ciclo
* **Then** el sistema crea un incidente de tipo "accidente" en esa posición

**Scenario:** Sin colisión cuando los vehículos están en posiciones distintas

* **Given** dos vehículos están en posiciones diferentes
* **When** avanza un ciclo de la simulación
* **Then** el sistema no genera ningún accidente por colisión

**Scenario:** Un solo accidente por colisión

* **Given** dos vehículos colisionan en una posición
* **When** el sistema procesa el ciclo
* **Then** se genera un único incidente de accidente para esa colisión



## HU-12: Generar accidente por congestión crítica (RF-12)

* **Título:** Generar accidente por congestión crítica
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que se genere un accidente cuando una zona supera el máximo de vehículos permitido
* **Para:** reflejar el riesgo de la saturación vial

**Criterios de aceptación:**

**Scenario:** Accidente por exceso de vehículos en una zona

* **Given** una zona permite un máximo de 5 vehículos
* **When** hay 6 vehículos en esa zona durante un ciclo
* **Then** el sistema crea un incidente de tipo "accidente" en esa zona

**Scenario:** Sin accidente cuando la zona no supera el máximo

* **Given** una zona permite un máximo de 5 vehículos
* **When** hay 5 vehículos en esa zona
* **Then** el sistema no genera ningún accidente por congestión

**Scenario:** Sin accidentes repetidos por la misma congestión

* **Given** ya se generó un accidente por congestión en una zona
* **When** la zona sigue por encima del máximo en el siguiente ciclo
* **Then** el sistema no crea otro accidente mientras el anterior siga activo



## HU-13: Generar accidente por vehículo detenido (RF-13)

* **Título:** Generar accidente por vehículo detenido
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que se genere un accidente cuando un vehículo permanece detenido varios ciclos en una vía principal
* **Para:** simular el riesgo de los vehículos varados en vías de alto tráfico

**Criterios de aceptación:**

**Scenario:** Accidente por vehículo detenido en una vía principal

* **Given** un vehículo está detenido en una vía principal
* **When** permanece detenido 5 ciclos seguidos
* **Then** el sistema crea un incidente de tipo "accidente" en la posición del vehículo

**Scenario:** Sin accidente si el vehículo se mueve antes del límite

* **Given** un vehículo lleva 3 ciclos detenido en una vía principal
* **When** el vehículo se mueve en el siguiente ciclo
* **Then** el contador de ciclos detenido se reinicia y no se genera accidente

**Scenario:** Sin accidente fuera de las vías principales

* **Given** un vehículo está detenido en una zona residencial durante 5 ciclos
* **When** el sistema evalúa el ciclo
* **Then** el sistema no genera accidente por vehículo detenido



## HU-14: Insertar incidente en el árbol de prioridad (RF-14)

* **Título:** Insertar incidente en el árbol de prioridad
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que cada incidente activo se almacene en un árbol binario de búsqueda ordenado por gravedad
* **Para:** que los incidentes más graves se identifiquen y atiendan primero

**Criterios de aceptación:**

**Scenario:** Insertar un incidente en un árbol vacío

* **Given** el árbol de incidentes está vacío
* **When** se registra un incidente de gravedad "media"
* **Then** el árbol contiene ese incidente como raíz

**Scenario:** Insertar según la gravedad

* **Given** el árbol contiene un incidente de gravedad "media"
* **When** se registra un incidente de gravedad "alta"
* **Then** el nuevo incidente queda ubicado con mayor prioridad que el de gravedad "media"

**Scenario:** Insertar incidentes con la misma gravedad

* **Given** el árbol contiene un incidente de gravedad "baja"
* **When** se registra otro incidente de gravedad "baja"
* **Then** el sistema inserta ambos incidentes sin perder ninguno



## HU-15: Aplicar criterio de desempate (RF-15)

* **Título:** Aplicar criterio de desempate
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que con igual gravedad se priorice el incidente más antiguo
* **Para:** evitar que un incidente quede esperando indefinidamente

**Criterios de aceptación:**

**Scenario:** Prioridad del incidente más antiguo con igual gravedad

* **Given** hay dos incidentes de gravedad "alta", uno generado a las 10:00:00 y otro a las 10:00:20
* **When** el sistema determina cuál tiene mayor prioridad
* **Then** el incidente generado a las 10:00:00 tiene mayor prioridad

**Scenario:** La gravedad prevalece sobre la antigüedad

* **Given** hay un incidente de gravedad "baja" generado a las 10:00:00 y uno de gravedad "alta" generado a las 10:05:00
* **When** el sistema determina cuál tiene mayor prioridad
* **Then** el incidente de gravedad "alta" tiene mayor prioridad



## HU-16: Consultar el incidente de mayor prioridad (RF-16)

* **Título:** Consultar el incidente de mayor prioridad
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver cuál es el incidente activo de mayor prioridad sin retirarlo del sistema
* **Para:** decidir qué emergencia debo atender primero

**Criterios de aceptación:**

**Scenario:** Consultar el incidente prioritario

* **Given** hay incidentes activos de distintas gravedades
* **When** el operador solicita el incidente de mayor prioridad
* **Then** el sistema muestra el incidente de mayor gravedad y, en empate, el más antiguo

**Scenario:** La consulta no modifica el árbol

* **Given** el operador consultó el incidente de mayor prioridad
* **When** consulta nuevamente
* **Then** el sistema muestra el mismo incidente y la cantidad de incidentes activos no cambia

**Scenario:** Consulta sin incidentes activos

* **Given** no hay incidentes activos
* **When** el operador solicita el incidente de mayor prioridad
* **Then** el sistema muestra el mensaje "No hay incidentes pendientes"



## HU-17: Atender el incidente de mayor prioridad (RF-17)

* **Título:** Atender el incidente de mayor prioridad
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** tomar el incidente de mayor prioridad para iniciar su atención
* **Para:** resolver primero las emergencias más críticas

**Criterios de aceptación:**

**Scenario:** Extraer el incidente de mayor prioridad

* **Given** hay incidentes activos pendientes
* **When** el operador solicita atender el incidente de mayor prioridad
* **Then** el sistema extrae del árbol el incidente más prioritario y lo deja listo para asignarle un vehículo

**Scenario:** El árbol se actualiza tras la extracción

* **Given** se extrajo el incidente de mayor prioridad
* **When** el operador consulta de nuevo el incidente de mayor prioridad
* **Then** el sistema muestra el siguiente incidente en prioridad

**Scenario:** Atender sin incidentes pendientes

* **Given** no hay incidentes pendientes
* **When** el operador solicita atender el incidente de mayor prioridad
* **Then** el sistema muestra el mensaje "No hay incidentes pendientes"



## HU-18: Buscar incidentes y vehículos por ID (RF-18)

* **Título:** Buscar incidentes y vehículos por ID
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** buscar un incidente o un vehículo directamente por su ID
* **Para:** acceder rápidamente a su información sin recorrer toda la lista

**Criterios de aceptación:**

**Scenario:** Buscar un incidente existente por ID

* **Given** existe un incidente con ID "INC-001"
* **When** el operador busca "INC-001"
* **Then** el sistema muestra la información de ese incidente

**Scenario:** Buscar un vehículo existente por ID

* **Given** existe un vehículo con ID "AMB-01"
* **When** el operador busca "AMB-01"
* **Then** el sistema muestra la información de ese vehículo

**Scenario:** Buscar un ID inexistente

* **Given** no existe ningún elemento con el ID "XYZ-99"
* **When** el operador busca "XYZ-99"
* **Then** el sistema muestra el mensaje "No se encontró ningún elemento con ese ID"



## HU-19: Ordenar los despachos pendientes por prioridad (RF-19)

* **Título:** Ordenar los despachos pendientes por prioridad
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que las solicitudes de despacho se organicen en una cola de prioridad vinculada a los incidentes
* **Para:** saber siempre cuál es el siguiente despacho a realizar

**Criterios de aceptación:**

**Scenario:** Encolar un incidente pendiente

* **Given** se registra un incidente en estado "Pendiente"
* **When** el sistema lo agrega a la cola de despacho
* **Then** la cola contiene una solicitud para ese incidente

**Scenario:** Obtener el siguiente despacho

* **Given** la cola tiene solicitudes de gravedad "baja", "alta" y "media"
* **When** el operador solicita el siguiente despacho
* **Then** el sistema entrega la solicitud de gravedad "alta"

**Scenario:** Cola vacía

* **Given** la cola de despacho está vacía
* **When** el operador solicita el siguiente despacho
* **Then** el sistema muestra el mensaje "No hay despachos pendientes"

**Scenario:** Retirar de la cola un incidente ya atendido

* **Given** un incidente fue atendido
* **When** el sistema actualiza la cola de despacho
* **Then** la solicitud de ese incidente ya no aparece en la cola



## HU-20: Registrar y consultar vehículos (RF-20)

* **Título:** Registrar y consultar vehículos
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** registrar y consultar vehículos con su ID, tipo, ubicación, estado e incidente asignado
* **Para:** conocer qué recursos tengo disponibles para atender emergencias

**Criterios de aceptación:**

**Scenario:** Registro exitoso de un vehículo

* **Given** el operador dispone de los datos de un vehículo tipo "Ambulancia"
* **When** registra el vehículo con ID único y ubicación válida
* **Then** el sistema lo guarda con estado "Disponible" y sin incidente asignado

**Scenario:** Registro fallido por ID repetido

* **Given** ya existe un vehículo con ID "AMB-01"
* **When** el operador intenta registrar otro vehículo con ID "AMB-01"
* **Then** el sistema rechaza el registro y muestra el mensaje "Ya existe un vehículo con ese ID"

**Scenario:** Consultar el estado de un vehículo

* **Given** existe un vehículo en estado "En ruta"
* **When** el operador consulta ese vehículo
* **Then** el sistema muestra su tipo, ubicación, estado "En ruta" e incidente asignado

**Scenario:** Registro fallido por tipo no permitido

* **Given** el operador registra un vehículo con un tipo que no es patrulla, ambulancia ni camión de bomberos
* **When** confirma el registro
* **Then** el sistema rechaza el registro y muestra el mensaje "Tipo de vehículo no válido"



## HU-21: Validar la asignación de un vehículo (RF-21)

* **Título:** Validar la asignación de un vehículo
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema verifique la disponibilidad y compatibilidad del vehículo antes de asignarlo
* **Para:** evitar asignaciones incorrectas que no resuelvan el incidente

**Criterios de aceptación:**

**Scenario:** Asignación válida

* **Given** una ambulancia está "Disponible" y existe un accidente en estado "Pendiente"
* **When** el operador valida la asignación
* **Then** el sistema confirma que la asignación es válida

**Scenario:** Vehículo incompatible con el incidente

* **Given** un camión de bomberos está "Disponible" y existe un robo en estado "Pendiente"
* **When** el operador valida la asignación
* **Then** el sistema lanza la excepción de asignación inválida con el mensaje "El vehículo no es compatible con el tipo de incidente"

**Scenario:** Vehículo no disponible

* **Given** una patrulla está en estado "En ruta" y existe un robo "Pendiente"
* **When** el operador valida la asignación
* **Then** el sistema lanza la excepción de asignación inválida con el mensaje "El vehículo no está disponible"

**Scenario:** Incidente ya en proceso o resuelto

* **Given** un incidente está en estado "En proceso" o "Resuelto"
* **When** el operador intenta asignarle un vehículo
* **Then** el sistema lanza la excepción de asignación inválida con el mensaje "El incidente ya no admite asignaciones"

**Scenario:** Patrulla de apoyo en un accidente

* **Given** una patrulla está "Disponible" y existe un accidente en estado "Pendiente"
* **When** el operador valida la asignación
* **Then** el sistema confirma que la asignación es válida como apoyo



## HU-22: Proponer un vehículo candidato (RF-22)

* **Título:** Proponer un vehículo candidato
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema me sugiera el vehículo compatible, disponible y más rápido para un incidente
* **Para:** decidir más rápido y atender el incidente en menos tiempo

**Criterios de aceptación:**

**Scenario:** Sugerir el vehículo de menor tiempo de respuesta

* **Given** hay dos ambulancias disponibles con tiempos estimados de 10 s y 25 s hacia un accidente
* **When** el operador solicita un vehículo candidato para ese accidente
* **Then** el sistema sugiere la ambulancia con tiempo estimado de 10 s

**Scenario:** Ignorar vehículos no disponibles o incompatibles

* **Given** la ambulancia más cercana está "En ruta" y hay un camión de bomberos disponible
* **When** el operador solicita un candidato para un accidente
* **Then** el sistema no sugiere ninguno de esos dos vehículos

**Scenario:** Sin vehículos candidatos

* **Given** no hay vehículos disponibles y compatibles con el incidente
* **When** el operador solicita un vehículo candidato
* **Then** el sistema muestra el mensaje "No hay vehículos disponibles para este incidente"



## HU-23: Asignar vehículo a un incidente (RF-23)

* **Título:** Asignar vehículo a un incidente
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** asignar un vehículo disponible y compatible a un incidente
* **Para:** enviarlo a atender la emergencia

**Criterios de aceptación:**

**Scenario:** Asignación exitosa

* **Given** una patrulla está "Disponible" y existe un robo en estado "Pendiente"
* **When** el operador asigna la patrulla al robo
* **Then** el vehículo pasa a estado "En ruta", el incidente queda con ese vehículo asignado y el sistema calcula la ruta hacia el incidente

**Scenario:** Asignación rechazada por vehículo incompatible

* **Given** un camión de bomberos está "Disponible" y existe un robo "Pendiente"
* **When** el operador intenta asignarlo
* **Then** el sistema rechaza la asignación, no cambia ningún estado y no otorga puntos

**Scenario:** Un vehículo no puede atender dos incidentes a la vez

* **Given** una ambulancia ya está asignada a un accidente
* **When** el operador intenta asignarla a otro incidente
* **Then** el sistema rechaza la asignación y muestra el mensaje "El vehículo no está disponible"



## HU-24: Iniciar la atención de un incidente (RF-24)

* **Título:** Iniciar la atención de un incidente
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que al llegar el vehículo al lugar comience la atención del incidente
* **Para:** reflejar que la emergencia ya está siendo atendida

**Criterios de aceptación:**

**Scenario:** Inicio de atención al llegar al destino

* **Given** un vehículo "En ruta" llega a la posición del incidente asignado
* **When** el sistema detecta la llegada
* **Then** el vehículo pasa a estado "Atendiendo" y el incidente pasa a estado "En proceso"

**Scenario:** Sin inicio de atención antes de llegar

* **Given** un vehículo "En ruta" aún no llega a la posición del incidente
* **When** avanza un ciclo de la simulación
* **Then** el incidente permanece "Pendiente" y el vehículo permanece "En ruta"



## HU-25: Finalizar la atención y liberar el vehículo (RF-25)

* **Título:** Finalizar la atención y liberar el vehículo
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** cerrar un incidente como resuelto y dejar libre el vehículo que lo atendió
* **Para:** reutilizar el vehículo y ganar puntos por la resolución

**Criterios de aceptación:**

**Scenario:** Finalización exitosa de la atención

* **Given** existe un incidente "En proceso" atendido por un vehículo "Atendiendo"
* **When** el operador finaliza la atención
* **Then** el incidente pasa a "Resuelto", el sistema registra su tiempo de resolución y el vehículo vuelve a "Disponible"

**Scenario:** Finalizar un incidente que no está en proceso

* **Given** un incidente está en estado "Pendiente"
* **When** el operador intenta finalizar su atención
* **Then** el sistema rechaza la operación y muestra el mensaje "El incidente no está en proceso"

**Scenario:** Resolución que activa el cálculo de puntaje

* **Given** se finaliza la atención de un incidente
* **When** el incidente queda "Resuelto"
* **Then** el sistema calcula y suma el puntaje correspondiente



## HU-26: Ordenar vehículos y buscar con búsqueda binaria (RF-26)

* **Título:** Ordenar vehículos y buscar con búsqueda binaria
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver los vehículos ordenados por distancia o tiempo hacia un incidente y buscar uno dentro de esa lista
* **Para:** encontrar rápidamente el vehículo más conveniente

**Criterios de aceptación:**

**Scenario:** Ordenar vehículos por distancia

* **Given** hay vehículos ubicados a distintas distancias de un incidente
* **When** el operador solicita ordenarlos por distancia
* **Then** el sistema muestra los vehículos de menor a mayor distancia

**Scenario:** Ordenar vehículos por tiempo estimado

* **Given** hay vehículos con distintos tiempos estimados hacia un incidente
* **When** el operador solicita ordenarlos por tiempo
* **Then** el sistema muestra los vehículos de menor a mayor tiempo

**Scenario:** Encontrar un vehículo con búsqueda binaria

* **Given** la lista de vehículos está ordenada por distancia
* **When** el operador busca un vehículo por su distancia
* **Then** el sistema devuelve el vehículo correspondiente

**Scenario:** Búsqueda sin resultado

* **Given** la lista de vehículos está ordenada
* **When** el operador busca una distancia que ningún vehículo tiene
* **Then** el sistema muestra el mensaje "No se encontró un vehículo con ese valor"



## HU-27: Representar la ciudad como un grafo (RF-27)

* **Título:** Representar la ciudad como un grafo
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema modele las zonas y caminos como un grafo ponderado
* **Para:** poder calcular rutas y analizar la red vial

**Criterios de aceptación:**

**Scenario:** Construcción del grafo desde la configuración

* **Given** la configuración del mapa y las rutas fue cargada
* **When** el sistema construye el grafo
* **Then** cada zona es un nodo y cada camino una arista con su peso

**Scenario:** Rutas con sentido y peso definidos

* **Given** una ruta conecta dos zonas con un costo de 4
* **When** el sistema la agrega al grafo
* **Then** las dos zonas quedan conectadas con peso 4

**Scenario:** Ruta con una zona inexistente

* **Given** una ruta referencia una zona que no existe
* **When** el sistema construye el grafo
* **Then** el sistema rechaza esa ruta y muestra el mensaje "La ruta referencia una zona inexistente"



## HU-28: Verificar la conectividad del mapa (RF-28)

* **Título:** Verificar la conectividad del mapa
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** saber si todas las zonas de la ciudad son alcanzables entre sí
* **Para:** asegurar que los vehículos pueden llegar a cualquier incidente

**Criterios de aceptación:**

**Scenario:** Mapa totalmente conectado

* **Given** todas las zonas están enlazadas por al menos un camino
* **When** el operador verifica la conectividad
* **Then** el sistema informa que el mapa está conectado

**Scenario:** Mapa con zonas aisladas

* **Given** una zona no tiene ningún camino hacia las demás
* **When** el operador verifica la conectividad
* **Then** el sistema informa que el mapa no está conectado

**Scenario:** Mapa de una sola zona

* **Given** el mapa tiene una única zona
* **When** el operador verifica la conectividad
* **Then** el sistema informa que el mapa está conectado



## HU-29: Identificar componentes desconectados (RF-29)

* **Título:** Identificar componentes desconectados
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver qué zonas o grupos de zonas quedan aislados del resto
* **Para:** saber dónde no puedo enviar vehículos y corregir la red

**Criterios de aceptación:**

**Scenario:** Listar los componentes aislados

* **Given** el mapa tiene dos grupos de zonas sin caminos entre ellos
* **When** el operador solicita los componentes desconectados
* **Then** el sistema muestra cada grupo con las zonas que lo conforman

**Scenario:** Sin componentes desconectados

* **Given** el mapa está conectado
* **When** el operador solicita los componentes desconectados
* **Then** el sistema muestra un único componente con todas las zonas

**Scenario:** Advertencia de un incidente en una zona aislada

* **Given** existe un incidente en una zona aislada de todos los vehículos
* **When** el operador intenta asignarle un vehículo
* **Then** el sistema informa que no existe ruta hacia ese incidente



## HU-30: Calcular la ruta de menor costo (RF-30)

* **Título:** Calcular la ruta de menor costo
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema calcule la ruta de menor costo entre un vehículo y un incidente
* **Para:** que el vehículo llegue lo más rápido posible

**Criterios de aceptación:**

**Scenario:** Ruta de menor costo entre dos puntos

* **Given** existen dos rutas entre un vehículo y un incidente, una de costo 8 y otra de costo 5
* **When** el sistema calcula la ruta
* **Then** el sistema devuelve la ruta de costo 5 con la secuencia de zonas a recorrer

**Scenario:** Sin ruta disponible

* **Given** el vehículo y el incidente están en componentes desconectados
* **When** el sistema calcula la ruta
* **Then** el sistema informa que no existe ruta y no asigna el vehículo

**Scenario:** Origen igual al destino

* **Given** el vehículo ya está en la posición del incidente
* **When** el sistema calcula la ruta
* **Then** el sistema devuelve una ruta de costo 0



## HU-31: Calcular distancias entre todos los puntos (RF-31)

* **Título:** Calcular distancias entre todos los puntos
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** conocer la distancia mínima entre cualquier par de puntos del mapa
* **Para:** comparar rápidamente qué tan lejos está cada vehículo de cada incidente

**Criterios de aceptación:**

**Scenario:** Distancias mínimas entre todos los pares

* **Given** el grafo de la ciudad está construido
* **When** el sistema calcula las distancias entre todos los pares de puntos
* **Then** el sistema genera una matriz con la distancia mínima de cada punto a cada otro

**Scenario:** Distancia de un punto a sí mismo

* **Given** la matriz de distancias fue calculada
* **When** el operador consulta la distancia de un punto a sí mismo
* **Then** el sistema devuelve 0

**Scenario:** Puntos sin conexión

* **Given** dos puntos pertenecen a componentes desconectados
* **When** el operador consulta la distancia entre ellos
* **Then** el sistema indica que la distancia es infinita o no alcanzable



## HU-32: Estimar el tiempo de respuesta (RF-32)

* **Título:** Estimar el tiempo de respuesta
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver el tiempo estimado que tardaría un vehículo en llegar a un incidente
* **Para:** elegir el vehículo y cumplir el tiempo máximo de atención

**Criterios de aceptación:**

**Scenario:** Estimar el tiempo de llegada

* **Given** un vehículo está a una distancia mínima de 10 del incidente
* **When** el operador consulta el tiempo estimado
* **Then** el sistema muestra el tiempo calculado a partir de esa distancia

**Scenario:** Tiempo de un vehículo sin ruta

* **Given** no existe ruta entre el vehículo y el incidente
* **When** el operador consulta el tiempo estimado
* **Then** el sistema muestra el mensaje "No hay ruta disponible"

**Scenario:** Tiempo cero en el mismo lugar

* **Given** el vehículo está en la posición del incidente
* **When** el operador consulta el tiempo estimado
* **Then** el sistema muestra un tiempo de 0



## HU-33: Desplazar el vehículo por la ruta (RF-33)

* **Título:** Desplazar el vehículo por la ruta
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver cómo el vehículo asignado avanza paso a paso por la ruta calculada
* **Para:** seguir en tiempo real el avance hacia el incidente

**Criterios de aceptación:**

**Scenario:** Avance de un paso por ciclo

* **Given** un vehículo "En ruta" tiene una ruta calculada
* **When** avanza un ciclo de la simulación
* **Then** el vehículo se mueve a la siguiente posición de la ruta

**Scenario:** Llegada al destino

* **Given** el vehículo está en la penúltima posición de su ruta
* **When** avanza un ciclo de la simulación
* **Then** el vehículo llega a la posición del incidente

**Scenario:** Vehículo sin ruta no se mueve

* **Given** un vehículo "Disponible" no tiene ruta asignada
* **When** avanza un ciclo de la simulación
* **Then** el vehículo permanece en su posición



## HU-34: Calcular los corredores de emergencia (RF-34)

* **Título:** Calcular los corredores de emergencia
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** obtener la red mínima de vías que mantiene conectadas todas las zonas
* **Para:** identificar los corredores esenciales para la atención de emergencias

**Criterios de aceptación:**

**Scenario:** Calcular la red mínima en un mapa conectado

* **Given** el grafo de la ciudad está conectado
* **When** el operador solicita los corredores de emergencia
* **Then** el sistema devuelve un conjunto de vías que conecta todas las zonas con el menor costo total

**Scenario:** Mismo resultado con ambos algoritmos

* **Given** el grafo es conectado
* **When** el sistema calcula la red mínima con Prim y con Kruskal
* **Then** ambos resultados tienen el mismo costo total

**Scenario:** Mapa desconectado

* **Given** el grafo tiene componentes desconectados
* **When** el operador solicita los corredores de emergencia
* **Then** el sistema informa que el mapa no está conectado y calcula la red mínima de cada componente



## HU-35: Visualizar los corredores de emergencia (RF-35)

* **Título:** Visualizar los corredores de emergencia
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver resaltados en el mapa los corredores de emergencia calculados
* **Para:** reconocer de un vistazo las vías más importantes de la red

**Criterios de aceptación:**

**Scenario:** Resaltar los corredores en el mapa

* **Given** los corredores de emergencia fueron calculados
* **When** el operador activa su visualización en el Mapa de Tráfico
* **Then** el sistema resalta las vías que forman la red mínima

**Scenario:** Ocultar los corredores

* **Given** los corredores están resaltados
* **When** el operador desactiva su visualización
* **Then** el mapa vuelve a mostrarse sin resaltado

**Scenario:** Visualizar sin corredores calculados

* **Given** no se han calculado los corredores de emergencia
* **When** el operador intenta visualizarlos
* **Then** el sistema muestra el mensaje "Primero debe calcular los corredores de emergencia"



## HU-36: Calcular el puntaje base (RF-36)

* **Título:** Calcular el puntaje base
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** recibir puntos según la gravedad del incidente que resuelvo
* **Para:** medir mi desempeño en la atención de emergencias

**Criterios de aceptación:**

**Scenario:** Puntaje por incidente de gravedad alta

* **Given** se resuelve un incidente de gravedad "alta"
* **When** el sistema calcula el puntaje base
* **Then** el sistema suma 100 puntos

**Scenario:** Puntaje por incidente de gravedad media

* **Given** se resuelve un incidente de gravedad "media"
* **When** el sistema calcula el puntaje base
* **Then** el sistema suma 70 puntos

**Scenario:** Puntaje por incidente de gravedad baja

* **Given** se resuelve un incidente de gravedad "baja"
* **When** el sistema calcula el puntaje base
* **Then** el sistema suma 40 puntos

**Scenario:** Asignación inválida no genera puntos

* **Given** el operador intentó asignar un vehículo incompatible o no disponible
* **When** la asignación es rechazada
* **Then** el puntaje no cambia



## HU-37: Aplicar la bonificación por tiempo (RF-37)

* **Título:** Aplicar la bonificación por tiempo
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** recibir 20 puntos adicionales si resuelvo un incidente dentro de su tiempo máximo
* **Para:** ser recompensado por atender las emergencias con rapidez

**Criterios de aceptación:**

**Scenario:** Bonificación por resolver a tiempo

* **Given** un incidente de gravedad "alta" tiene un tiempo máximo de 30 s
* **When** se resuelve en 25 s
* **Then** el sistema suma 100 puntos base y 20 de bonificación, para un total de 120

**Scenario:** Sin bonificación por resolver fuera de tiempo

* **Given** un incidente de gravedad "alta" tiene un tiempo máximo de 30 s
* **When** se resuelve en 45 s
* **Then** el sistema suma solo los 100 puntos base

**Scenario:** Bonificación en el límite exacto del tiempo

* **Given** un incidente de gravedad "media" tiene un tiempo máximo de 60 s
* **When** se resuelve exactamente en 60 s
* **Then** el sistema suma 70 puntos base y 20 de bonificación

**Scenario:** Actualización del puntaje total

* **Given** el puntaje actual es 100
* **When** se resuelve a tiempo un incidente de gravedad "baja"
* **Then** el puntaje total pasa a 160



## HU-38: Cargar el mapa y las rutas desde JSON (RF-38)

* **Título:** Cargar el mapa y las rutas desde JSON
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema lea la configuración del mapa y las rutas desde un archivo JSON
* **Para:** iniciar la simulación con la ciudad correcta sin modificar el código

**Criterios de aceptación:**

**Scenario:** Carga exitosa del mapa y las rutas

* **Given** existe un archivo JSON válido con la matriz del mapa y las rutas
* **When** el sistema inicia la simulación
* **Then** el mapa y las rutas quedan cargados y listos para dibujarse

**Scenario:** Archivo inexistente

* **Given** el archivo JSON del mapa no existe en la ruta esperada
* **When** el sistema intenta cargarlo
* **Then** el sistema muestra el mensaje "No se encontró el archivo de configuración del mapa" y no se cierra

**Scenario:** Cambio de ciudad sin cambiar código

* **Given** se reemplaza el JSON por otro mapa válido
* **When** el sistema inicia la simulación
* **Then** la ciudad mostrada corresponde al nuevo JSON



## HU-39: Cargar los vehículos desde JSON (RF-39)

* **Título:** Cargar los vehículos desde JSON
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema lea los vehículos iniciales desde un archivo JSON
* **Para:** comenzar con la flota correcta sin modificar el código

**Criterios de aceptación:**

**Scenario:** Carga exitosa de los vehículos

* **Given** existe un archivo JSON válido con vehículos de los tres tipos
* **When** el sistema inicia la simulación
* **Then** los vehículos quedan registrados con estado "Disponible" y su posición inicial

**Scenario:** Archivo de vehículos inexistente

* **Given** el archivo JSON de vehículos no existe
* **When** el sistema intenta cargarlo
* **Then** el sistema muestra el mensaje "No se encontró el archivo de vehículos" y no se cierra

**Scenario:** Vehículos con ID repetido

* **Given** el JSON contiene dos vehículos con el mismo ID
* **When** el sistema los carga
* **Then** el sistema rechaza el duplicado y reporta el error



## HU-40: Validar los archivos JSON (RF-40)

* **Título:** Validar los archivos JSON
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el sistema verifique la estructura y la consistencia de los JSON antes de usarlos
* **Para:** evitar que datos incorrectos dañen la simulación

**Criterios de aceptación:**

**Scenario:** Archivo con estructura correcta

* **Given** un JSON tiene todos los campos obligatorios con el tipo de dato correcto
* **When** el sistema lo valida
* **Then** el sistema lo acepta y continúa con la carga

**Scenario:** Archivo con campos faltantes

* **Given** un JSON no tiene el campo obligatorio "tipo" en un vehículo
* **When** el sistema lo valida
* **Then** el sistema lanza la excepción de JSON inválido indicando el campo faltante

**Scenario:** Archivo con datos inconsistentes

* **Given** un vehículo está ubicado en una posición fuera de la matriz del mapa
* **When** el sistema valida la consistencia
* **Then** el sistema lanza la excepción de JSON inválido indicando la posición incorrecta

**Scenario:** Archivo con formato corrupto

* **Given** el archivo no es un JSON bien formado
* **When** el sistema intenta leerlo
* **Then** el sistema muestra el mensaje "El archivo no tiene un formato JSON válido" y no se cierra



## HU-41: Guardar el estado de la simulación (RF-41)

* **Título:** Guardar el estado de la simulación
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** guardar el estado actual de la simulación en un archivo
* **Para:** poder continuar más tarde sin perder mi progreso

**Criterios de aceptación:**

**Scenario:** Guardado exitoso

* **Given** la simulación tiene incidentes activos, vehículos y puntaje
* **When** el operador solicita guardar el estado
* **Then** el sistema genera un archivo serializado con los incidentes, vehículos, estados, posiciones, puntaje y datos necesarios para reconstruir la simulación

**Scenario:** Error al escribir el archivo

* **Given** la ruta de guardado no permite escritura
* **When** el operador solicita guardar el estado
* **Then** el sistema lanza la excepción de error de serialización, muestra un mensaje claro y la simulación continúa

**Scenario:** Sobrescribir un guardado anterior

* **Given** ya existe un archivo de estado guardado
* **When** el operador guarda de nuevo
* **Then** el archivo contiene el estado más reciente



## HU-42: Recuperar el estado de la simulación (RF-42)

* **Título:** Recuperar el estado de la simulación
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** cargar un estado guardado de la simulación
* **Para:** continuar exactamente donde lo dejé

**Criterios de aceptación:**

**Scenario:** Recuperación exitosa

* **Given** existe un archivo de estado guardado válido
* **When** el operador solicita recuperar el estado
* **Then** el sistema restaura los incidentes, vehículos, posiciones, estados y puntaje tal como estaban

**Scenario:** Archivo de estado inexistente

* **Given** no existe ningún archivo de estado guardado
* **When** el operador solicita recuperar el estado
* **Then** el sistema muestra el mensaje "No hay un estado guardado" y mantiene la simulación actual

**Scenario:** Archivo de estado dañado

* **Given** el archivo de estado está corrupto
* **When** el operador intenta recuperarlo
* **Then** el sistema lanza la excepción de error de serialización, muestra un mensaje claro y no se cierra



## HU-43: Registrar acciones en el historial (RF-43)

* **Título:** Registrar acciones en el historial
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que cada movimiento o acción relevante que realice quede registrada en un historial
* **Para:** tener trazabilidad de lo que hice durante la simulación

**Criterios de aceptación:**

**Scenario:** Registrar una asignación de vehículo

* **Given** el operador asigna una ambulancia a un accidente
* **When** la asignación se completa
* **Then** el historial agrega la acción como la más reciente

**Scenario:** Registrar un movimiento del operador

* **Given** el operador se mueve por el mapa
* **When** el movimiento es válido
* **Then** el historial agrega la acción de movimiento

**Scenario:** No registrar acciones rechazadas

* **Given** el operador intenta un movimiento no permitido
* **When** el sistema lo rechaza
* **Then** el historial no agrega ninguna acción



## HU-44: Consultar la última acción (RF-44)

* **Título:** Consultar la última acción
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** ver la última acción que realicé sin borrarla del historial
* **Para:** recordar qué hice por último

**Criterios de aceptación:**

**Scenario:** Consultar la última acción

* **Given** el historial tiene varias acciones registradas
* **When** el operador consulta la última acción
* **Then** el sistema muestra la acción más reciente

**Scenario:** La consulta no elimina la acción

* **Given** el operador consultó la última acción
* **When** consulta de nuevo
* **Then** el sistema muestra la misma acción y el historial conserva el mismo número de acciones

**Scenario:** Historial vacío

* **Given** el operador aún no ha realizado ninguna acción
* **When** consulta la última acción
* **Then** el sistema muestra el mensaje "No hay acciones registradas"



## HU-45: Registrar eventos de la simulación (RF-45)

* **Título:** Registrar eventos de la simulación
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que se registren en orden los eventos de generación y resolución de incidentes y los cambios de estado de los vehículos
* **Para:** que el sistema pueda procesarlos y reflejarlos sin perder ninguno

**Criterios de aceptación:**

**Scenario:** Registrar la generación de un incidente

* **Given** el sistema genera un nuevo incidente
* **When** el evento se registra
* **Then** la cola de eventos contiene el evento de generación al final

**Scenario:** Registrar un cambio de estado de un vehículo

* **Given** un vehículo cambia de "Disponible" a "En ruta"
* **When** el evento se registra
* **Then** la cola de eventos contiene el evento de cambio de estado al final

**Scenario:** Conservar el orden de llegada

* **Given** se registran un evento A y luego un evento B
* **When** se consulta la cola
* **Then** el evento A aparece antes que el evento B



## HU-46: Procesar eventos y actualizar la interfaz (RF-46)

* **Título:** Procesar eventos y actualizar la interfaz
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que los eventos registrados se procesen en orden y actualicen indicadores y vistas
* **Para:** ver siempre información actualizada de la ciudad

**Criterios de aceptación:**

**Scenario:** Procesar eventos en orden

* **Given** la cola tiene un evento de generación y uno de resolución
* **When** el sistema procesa la cola
* **Then** los eventos se procesan en el mismo orden en que fueron registrados y salen de la cola

**Scenario:** Refrescar los indicadores tras un evento

* **Given** se procesa el evento de generación de un robo
* **When** termina el procesamiento
* **Then** el indicador de robos y el de incidentes activos reflejan el nuevo incidente

**Scenario:** Cola de eventos vacía

* **Given** la cola de eventos está vacía
* **When** el sistema ejecuta el procesamiento
* **Then** el sistema no realiza ningún cambio en la interfaz



## HU-47: Simular el paso del tiempo (RF-47)

* **Título:** Simular el paso del tiempo
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que la simulación avance por ciclos de tiempo
* **Para:** ver la ciudad evolucionar sin intervención manual

**Criterios de aceptación:**

**Scenario:** Avance de un ciclo

* **Given** la simulación está en ejecución
* **When** transcurre el intervalo de un ciclo
* **Then** el contador de ciclos aumenta en 1 y se actualizan los movimientos, la generación de incidentes y los indicadores

**Scenario:** Ciclos continuos mientras la simulación está activa

* **Given** la simulación está en ejecución
* **When** transcurren varios intervalos
* **Then** el reloj sigue avanzando sin que el operador intervenga

**Scenario:** Detener el avance del tiempo

* **Given** la simulación está pausada o finalizada
* **When** transcurre el intervalo de un ciclo
* **Then** el contador de ciclos no cambia



## HU-48: Generar incidentes en un hilo independiente (RF-48)

* **Título:** Generar incidentes en un hilo independiente
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que los incidentes se generen en segundo plano
* **Para:** usar la interfaz con fluidez mientras aparecen nuevas emergencias

**Criterios de aceptación:**

**Scenario:** Generación sin bloquear la interfaz

* **Given** la simulación está en ejecución
* **When** el hilo generador crea un incidente
* **Then** el operador puede seguir moviéndose y usando la interfaz sin congelamientos

**Scenario:** Generación de los tres tipos de incidente

* **Given** el hilo generador está activo
* **When** transcurren suficientes ciclos
* **Then** se generan robos, incendios y accidentes según sus reglas

**Scenario:** Detener el hilo al cerrar la simulación

* **Given** el hilo generador está activo
* **When** el operador cierra o finaliza la simulación
* **Then** el hilo se detiene y no se generan más incidentes



## HU-49: Sincronizar los recursos compartidos (RF-49)

* **Título:** Sincronizar los recursos compartidos
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** que el acceso al árbol de incidentes sea seguro cuando varios hilos lo usan
* **Para:** evitar datos corruptos o incidentes perdidos

**Criterios de aceptación:**

**Scenario:** Inserción y atención simultáneas

* **Given** el hilo generador inserta un incidente mientras otro hilo atiende uno
* **When** ambos acceden al árbol al mismo tiempo
* **Then** el árbol permanece consistente y no se pierde ni duplica ningún incidente

**Scenario:** Múltiples inserciones concurrentes

* **Given** dos hilos insertan incidentes a la vez
* **When** ambos terminan
* **Then** el árbol contiene los dos incidentes

**Scenario:** Sin bloqueos permanentes

* **Given** varios hilos acceden al recurso compartido
* **When** la simulación se ejecuta durante un tiempo prolongado
* **Then** ningún hilo queda bloqueado indefinidamente



## HU-50: Gestionar errores con excepciones (RF-50)

* **Título:** Gestionar errores con excepciones
* **Yo, como:** operador del Centro de Monitoreo
* **Quiero:** recibir mensajes claros cuando ocurra un error, sin que la aplicación se cierre
* **Para:** entender qué pasó y poder continuar la simulación

**Criterios de aceptación:**

**Scenario:** Error por asignación inválida

* **Given** el operador intenta asignar un vehículo incompatible o no disponible
* **When** el sistema detecta el error
* **Then** el sistema lanza la excepción de asignación inválida, muestra el motivo y la simulación continúa

**Scenario:** Error por movimiento inválido

* **Given** el operador intenta atravesar un obstáculo
* **When** el sistema detecta el error
* **Then** el sistema lanza la excepción de movimiento inválido, muestra el motivo y la simulación continúa

**Scenario:** Error por JSON inválido

* **Given** el sistema carga un JSON con estructura incorrecta
* **When** el sistema detecta el error
* **Then** el sistema lanza la excepción de JSON inválido, muestra el motivo y la aplicación no se cierra

**Scenario:** Error de serialización

* **Given** falla el guardado o la recuperación del estado
* **When** el sistema detecta el error
* **Then** el sistema lanza la excepción de error de serialización, muestra el motivo y la simulación continúa

