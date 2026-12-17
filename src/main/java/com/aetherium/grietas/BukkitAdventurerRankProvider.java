package com.aetherium.grietas;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

/** Loads the Characters API from its owning plugin classloader to avoid a hard dependency. */
public final class BukkitAdventurerRankProvider {
    private static final String CHARACTERS_PLUGIN = "AETHERIUM-CHARACTERS";
    private static final String API_CLASS = "com.aetherium.characters.api.AdventurerRankProvider";

    public AdventurerTier rankOf(Player player) {
        Plugin characters = Bukkit.getPluginManager().getPlugin(CHARACTERS_PLUGIN);
        if (characters == null || !characters.isEnabled()) return null;
        try {
            Class<?> api = characters.getClass().getClassLoader().loadClass(API_CLASS);
            Object provider = Bukkit.getServicesManager().load(api);
            if (provider == null) return null;
            Method method = api.getMethod("rankOf", UUID.class);
            Object rank = method.invoke(provider, player.getUniqueId());
            return rank instanceof String id ? AdventurerTier.fromId(id) : null;
        } catch (ReflectiveOperationException | IllegalArgumentException ex) {
            return null;
        }
    }
}
