package com.aetherium.grietas;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;

/** Keeps the Fabric client's cosmetic field list synchronized with the player's current world. */
public final class RiftFieldSyncListener implements Listener {
    private final AetheriumGrietasPlugin plugin;
    private final RiftFieldBroadcaster broadcaster;

    public RiftFieldSyncListener(AetheriumGrietasPlugin plugin, RiftFieldBroadcaster broadcaster) {
        this.plugin = plugin;
        this.broadcaster = broadcaster;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTask(plugin, () -> broadcaster.sync(event.getPlayer()));
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.getServer().getScheduler().runTask(plugin, () -> broadcaster.sync(event.getPlayer()));
    }
}
