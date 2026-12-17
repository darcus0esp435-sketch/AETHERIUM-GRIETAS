# AETHERIUM-GRIETAS 0.3.6 — Sincronización visual Fabric

## Integración cliente-servidor
- Paper registra el canal saliente `aetherium:rift_field`.
- Los mensajes contienen tres coordenadas double, radio float y estado boolean.
- Se envían al colocar/quitar el ancla, al entrar al servidor, al cambiar de mundo y al expirar/completar la Grieta.
- El cliente Fabric registra el mismo payload S2C y dibuja partículas cosméticas.
- Al cambiar de mundo, el servidor primero limpia los campos anteriores y luego envía los del mundo actual.

## Seguridad y rendimiento
El cliente solo recibe geometría cosmética. El listener Paper sigue validando cruce, rango, participación, vigencia y teletransporte. El estado visual no concede acceso.
