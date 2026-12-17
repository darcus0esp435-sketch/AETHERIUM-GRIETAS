# Grietas 0.3.4 — rangos autoritativos de Characters

- Se incorpora un adaptador de reflexión para consultar el servicio Bukkit `AdventurerRankProvider` publicado por AETHERIUM-CHARACTERS.
- Se añade `/grieta join <id>` para que el propio jugador solicite entrar.
- Grietas obtiene el rango por UUID desde el servidor; no acepta rango proporcionado por el cliente ni por argumentos del comando.
- La participación se registra y persiste solo después de superar el requisito de rango y completar el teletransporte.
- Si AETHERIUM-CHARACTERS o su servicio no está disponible, la entrada se rechaza de forma segura.

**Límite de esta entrega:** el registro actual de Portales almacena mundo de origen/destino, pero todavía no guarda coordenadas ni volumen de bloques de la puerta. Por eso esta versión habilita entrada validada mediante comando; el cruce físico queda pendiente de ampliar el contrato de ubicación del portal, sin permitir atajos de viaje.
