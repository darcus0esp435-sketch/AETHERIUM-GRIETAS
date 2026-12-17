# Grietas — coordinación con Portales

`RiftPortalCoordinator` define la frontera de integración con AETHERIUM-PORTALES-DEL-MUNDO sin crear una dependencia de compilación entre plugins.

- Abrir una Grieta solicita un portal temporal al proveedor.
- Completar una Grieta cierra el portal correspondiente.
- La sincronización de expiración cierra el portal cuando la Grieta deja de estar abierta.
- El proveedor se inyecta por interfaz, por lo que puede implementarse con Bukkit ServicesManager o un adaptador del CORE.

La duración de la Grieta continúa siendo de una hora y los rangos siguen siendo validados por el servidor. El proveedor debe conectarse en el despliegue; esta clase por sí sola no registra automáticamente el servicio del plugin de Portales.
