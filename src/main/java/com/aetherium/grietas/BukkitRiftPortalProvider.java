package com.aetherium.grietas;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;

/** Reflection adapter keeps Grietas independently compilable from the portals plugin. */
public final class BukkitRiftPortalProvider implements RiftPortalCoordinator.PortalProvider {
    private static final String PORTALS_PLUGIN = "AETHERIUM-PORTALES-DEL-MUNDO";

    @Override public void openTemporary(String riftId, String originWorld, String riftWorld) {
        invoke("register", riftId, originWorld, riftWorld);
    }

    @Override public void closeTemporary(String riftId) {
        invoke("close", riftId);
    }

    private Object invoke(String methodName, Object... args) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(PORTALS_PLUGIN);
        if (plugin == null || !plugin.isEnabled())
            throw new IllegalStateException("AETHERIUM-PORTALES-DEL-MUNDO no está habilitado.");
        try {
            Object bridge = plugin.getClass().getMethod("riftBridge").invoke(plugin);
            Method method = bridge.getClass().getMethod(methodName,
                    methodName.equals("register") ? new Class<?>[]{String.class, String.class, String.class}
                            : new Class<?>[]{String.class});
            return method.invoke(bridge, args);
        } catch (ReflectiveOperationException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            throw new IllegalStateException("No se pudo sincronizar la Grieta con Portales: " + cause.getMessage(), cause);
        }
    }
}
