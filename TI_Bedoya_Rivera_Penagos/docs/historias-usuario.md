# Historias de Usuario

## HU-1

Título: Navegación entre los escenarios del sistema

Yo, como operador del centro de monitoreo, quiero navegar entre el Centro de Monitoreo, el Mapa de Tráfico y el Panel de Incidentes, para acceder rápidamente a la información que necesito para monitorear la ciudad y gestionar los incidentes.

Criterios de aceptación:

Scenario: Inicio de la aplicación en el Centro de Monitoreo  
Given la aplicación está cerrada  
When el operador ejecuta la aplicación  
Then el sistema muestra el Centro de Monitoreo con el nombre del sistema, el puntaje, los incidentes activos, los vehículos disponibles y los accesos al Mapa de Tráfico y al Panel de Incidentes

Scenario: Navegación exitosa al Mapa de Tráfico  
Given el operador se encuentra en el Centro de Monitoreo  
When selecciona el acceso al Mapa de Tráfico  
Then el sistema muestra el Mapa de Tráfico como escenario actual

Scenario: Regreso al Centro de Monitoreo desde el Panel de Incidentes  
Given el operador se encuentra en el Panel de Incidentes  
When selecciona la opción para volver al Centro de Monitoreo  
Then el sistema muestra el Centro de Monitoreo con los indicadores actualizados

Scenario: Navegación fallida por error al cargar el escenario  
Given el operador se encuentra en el Centro de Monitoreo  
And el escenario destino no puede cargarse  
When selecciona el acceso a ese escenario  
Then el sistema muestra un mensaje de error claro  
And el operador permanece en el escenario actual sin que la aplicación se cierre

## HU-2

Título: Visualización del mapa y desplazamiento del operador

Yo, como operador del centro de monitoreo, quiero ver el mapa de la ciudad con sus zonas, vehículos e incidentes y desplazarme por él con las teclas W, A, S, D o las flechas, para identificar dónde ocurren los incidentes y dónde están mis vehículos de atención.

Criterios de aceptación:

Scenario: Visualización del mapa con todos sus elementos  
Given el operador se encuentra en el Mapa de Tráfico  
When el mapa termina de cargarse  
Then el sistema muestra las zonas residenciales, las zonas comerciales, las vías principales, los bordes, los vehículos de atención y los incidentes activos en su posición

Scenario: Movimiento válido del operador  
Given el operador está en una celda transitable del mapa  
And la celda de la derecha es transitable  
When presiona la tecla D o la flecha derecha  
Then el sistema mueve al operador a la celda de la derecha y redibuja el mapa

Scenario: Movimiento fallido por obstáculo  
Given el operador está junto a una celda que es un obstáculo  
When intenta moverse hacia esa celda  
Then el sistema rechaza el movimiento y mantiene la posición del operador  
And muestra un mensaje indicando que el movimiento no es permitido

Scenario: Movimiento fallido por límite del mapa  
Given el operador está en el borde superior del mapa  
When presiona la tecla W o la flecha arriba  
Then el sistema no permite salir del mapa y mantiene la posición del operador

## HU-3

Título: Registro de un incidente

Yo, como operador del centro de monitoreo, quiero registrar un incidente indicando su tipo, ubicación, gravedad y descripción, para dejar constancia del evento y poder gestionar su atención.

Criterios de aceptación:

Scenario: Registro exitoso de un incidente  
Given el operador se encuentra en el Panel de Incidentes  
When ingresa el tipo ROBO, una ubicación dentro del mapa, la gravedad MEDIA y una descripción  
Then el sistema crea el incidente con un ID único, la fecha y hora de generación, el estado PENDIENTE y el vehículo asignado en nulo  
And lo inserta en el árbol binario de búsqueda de incidentes

Scenario: Registro fallido por descripción vacía  
Given el operador se encuentra en el Panel de Incidentes  
When intenta registrar un incidente con la descripción vacía  
Then el sistema rechaza el registro y muestra un mensaje indicando que la descripción es obligatoria  
And no agrega ningún incidente

Scenario: Registro fallido por ubicación fuera del mapa  
Given el operador se encuentra en el Panel de Incidentes  
When ingresa una ubicación fuera de los límites del mapa  
Then el sistema rechaza el registro y muestra un mensaje de ubicación inválida

Scenario: Consulta de un incidente por ID inexistente  
Given no existe un incidente con el ID "INC-999"  
When el operador busca el incidente "INC-999"  
Then el sistema muestra un mensaje indicando que el incidente no fue encontrado

## 

