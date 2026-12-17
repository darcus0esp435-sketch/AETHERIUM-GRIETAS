package com.aetherium.grietas;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collection;

/** Sends visual-only dimensional field state to Fabric clients over a Paper plugin channel. */
public final class RiftFieldBroadcaster {
    public static final String CHANNEL = "aetherium:rift_field";
    private final JavaPlugin plugin;
    private final RiftPortalAnchorStore anchors;

    public RiftFieldBroadcaster(JavaPlugin plugin, RiftPortalAnchorStore anchors) {
        this.plugin = plugin;
        this.anchors = anchors;
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
    }

    public void broadcast(RiftPortalAnchorStore.Anchor anchor, boolean active) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getWorld().getName().equalsIgnoreCase(anchor.world()))
                send(player, anchor, active);
        }
    }

    /** Clears stale client-side fields first, then sends only anchors in the player's current world. */
    public void sync(Player player) {
        Collection<RiftPortalAnchorStore.Anchor> all = anchors.all();
        for (var anchor : all) send(player, anchor, false);
        for (var anchor : all) {
            if (player.getWorld().getName().equalsIgnoreCase(anchor.world()))
                send(player, anchor, true);
        }
    }

    private void send(Player player, RiftPortalAnchorStore.Anchor anchor, boolean active) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(29);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeDouble(anchor.x());
            out.writeDouble(anchor.y());
            out.writeDouble(anchor.z());
            out.writeFloat((float) anchor.radius());
            out.writeBoolean(active);
            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, bytes.toByteArray());
        } catch (IOException impossible) {
            plugin.getLogger().warning("No se pudo serializar el campo dimensional " + anchor.riftId());
        }
    }
}
