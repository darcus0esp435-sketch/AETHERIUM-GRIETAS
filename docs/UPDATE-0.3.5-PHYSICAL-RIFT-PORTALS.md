# AETHERIUM-GRIETAS 0.3.5 — Portales físicos

## Novedad
Las Grietas pueden activarse atravesando físicamente un campo dimensional colocado en el mundo de origen. El ancla se guarda por ID, mundo y coordenadas; el radio horizontal es configurable de 1 a 6 bloques y la banda vertical es de 2,5 bloques.

## Configuración
1. Abrir la Grieta: `/grieta open <id> <mundo_origen> <mundo_grieta> [rango]`.
2. Situarse en el centro del campo dimensional del mundo de origen.
3. Ejecutar `/grieta anchor <id> [radio]` (por defecto 2,5 bloques).
4. Para mover el campo, volver a ejecutar el comando en la nueva ubicación.
5. Para quitarlo: `/grieta unanchor <id>`.

## Seguridad
- El servidor detecta el cruce de fuera hacia dentro; permanecer dentro no dispara entradas repetidas.
- Cada cruce consulta de nuevo el servicio autoritativo de AETHERIUM-CHARACTERS.
- Si Characters no está disponible, se deniega el acceso.
- La participación y el teletransporte siguen siendo validados por RiftParticipationService.
- Los portales temporales siguen durando una hora y no pueden usarse con el viaje genérico de Portales.
- Las anclas no sustituyen el registro temporal de AETHERIUM-PORTALES-DEL-MUNDO; ambos módulos deben estar activos.

## Rendimiento
El listener solo evalúa al jugador cuando cambia de bloque y utiliza una lista pequeña de anclas persistentes. No ejecuta IA ni tareas por tick para cada Grieta.
