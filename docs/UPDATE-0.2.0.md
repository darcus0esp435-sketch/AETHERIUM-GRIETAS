# Grietas 0.2.0 — rango mínimo de aventurero

- Rangos admitidos: F, E, D, C, B, A, S, SS, SSS, SSS+, Legendario y Mítico.
- Al abrir una Grieta se puede establecer un rango mínimo: `/grieta open <id> <mundo> [rango_minimo]`.
- El rango requerido se persiste junto al estado de la Grieta.
- `RiftService.canEnter(id, rango)` permite a otros módulos validar el acceso usando el rango autoritativo del personaje.
- Se conserva la duración exacta de una hora.
- Pruebas para conversión de rangos, progresión y valores inválidos.

**Alcance:** la API de validación está lista. La conexión automática con AETHERIUM-CHARACTERS depende de su API de rangos y no se sustituye por un rango escrito por el jugador.