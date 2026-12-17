# Grietas 0.3.3 — coordinación de portales

Apertura administrativa:
`/grieta open <id> <mundo_origen> <mundo_grieta> [rango_minimo]`

La Grieta registra origen y destino, duración de una hora y rango mínimo. El coordinador registra un portal temporal `rift:<id>` en AETHERIUM-PORTALES-DEL-MUNDO.

- `/grieta complete <id>` cierra el portal temporal.
- El mantenimiento revisa expiración y sincroniza el cierre.
- Al reiniciar, las Grietas activas con mundo de origen persistido reconstruyen su portal.
- El viaje genérico `/aeportal travel` no admite portales temporales: la entrada requiere el control de rango de Grietas.

La API de participación ya valida el rango recibido por servidor; queda conectar el proveedor real de rango de AETHERIUM-CHARACTERS y el evento físico de cruce del portal.
