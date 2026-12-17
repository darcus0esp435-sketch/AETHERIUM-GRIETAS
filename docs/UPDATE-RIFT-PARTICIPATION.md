# Grietas — participación y contribuciones

Se agrega RiftParticipationService, expuesto por el plugin.

- join(Player, AdventurerTier) valida estado, expiración y rango, y teletransporta al punto de aparición del mundo de la Grieta.
- El rango debe venir de una integración confiable con AETHERIUM-CHARACTERS; nunca debe aceptarse desde texto libre del jugador.
- recordContribution() solo admite participantes registrados.
- participants() permite consultar los miembros de la expedición.

La participación actual vive en memoria del proceso; la clasificación de puntos sigue persistida por RiftService. Falta conectar el evento de entrada física del portal y el proveedor real de rangos de Characters.