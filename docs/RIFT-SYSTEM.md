# Sistema de Grietas

## Regla temporal
Cada Grieta está abierta durante 3.600 segundos desde su creación. Al expirar, el acceso se cierra y el estado queda registrado; el historial y las recompensas ya obtenidas no se eliminan.

## Ciclo previsto
Apertura → entrada/expedición → encuentros y objetivos → jefe/encuentro final → clasificación → cierre por finalización o expiración → liquidación de recompensas.

## Datos persistentes
ID, mundo/instancia, tiempos de apertura y cierre, estado, participantes, contribuciones, puntuación, resultado y recompensas entregadas. La clasificación incluye a todos los participantes elegibles.

## Integración
Portales controla la conexión temporal; Economy AC entrega/valida recompensas económicas; Characters valida progreso; NPC-LIFE controla NPC/jefes materializados; Visuals/3D presentan campo, telegráficos y efectos.

## Rendimiento y seguridad
La autoridad de objetivos, daño, puntuación y botín permanece en Paper. No aceptar puntuación ni recompensas declaradas por el cliente. La Grieta expirada no debe reabrirse con el mismo estado persistido.
