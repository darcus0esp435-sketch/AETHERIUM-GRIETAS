package com.aetherium.grietas;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Detects a real boundary crossing into a configured rift portal area. */
public final class RiftPortalEntryListener implements Listener {
    private static final long MESSAGE_COOLDOWN_MS = 2_000L;
    private final RiftService rifts;
    private final RiftParticipationService participation;
    private final RiftPortalAnchorStore anchors;
    private final BukkitAdventurerRankProvider ranks;
    private final Map<UUID, Long> lastAttempt = new ConcurrentHashMap<>();

    public RiftPortalEntryListener(RiftService rifts, RiftParticipationService participation,
                                   RiftPortalAnchorStore anchors, BukkitAdventurerRankProvider ranks) {
        this.rifts = rifts;
        this.participation = participation;
        this.anchors = anchors;
        this.ranks = ranks;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null || (from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY() && from.getBlockZ() == to.getBlockZ())) return;
        Player player = event.getPlayer();
        String world = to.getWorld().getName();

        for (RiftPortalAnchorStore.Anchor anchor : anchors.all()) {
            if (!anchor.contains(world, to.getX(), to.getY(), to.getZ())
                    || anchor.contains(from.getWorld().getName(), from.getX(), from.getY(), from.getZ())) continue;
            RiftService.Rift rift = rifts.find(anchor.riftId()).orElse(null);
            if (rift == null || rift.state() != RiftService.State.OPEN
                    || !rift.originWorld().equalsIgnoreCase(world)
                    || System.currentTimeMillis() >= rift.closesAt()) continue;

            long now = System.currentTimeMillis();
            long previous = lastAttempt.getOrDefault(player.getUniqueId(), 0L);
            if (now - previous < MESSAGE_COOLDOWN_MS) return;
            lastAttempt.put(player.getUniqueId(), now);

            AdventurerTier tier = ranks.rankOf(player);
            if (tier == null) {
                player.sendMessage("§cNo se pudo verificar tu rango. AETHERIUM-CHARACTERS debe estar activo.");
                return;
            }
            RiftParticipationService.JoinResult result = participation.join(player, anchor.riftId(), tier);
            switch (result) {
                case JOINED -> player.sendMessage("§aEl campo dimensional te ha admitido en la Grieta §e" + anchor.riftId() + "§a.");
                case ALREADY_JOINED -> player.sendMessage("§aRegresas a la Grieta §e" + anchor.riftId() + "§a.");
                case CLOSED -> player.sendMessage("§cEsta Grieta ya no está disponible.");
                case TIER_TOO_LOW -> player.sendMessage("§cTu rango de aventurero no alcanza el requisito de esta Grieta.");
                case WORLD_UNAVAILABLE -> player.sendMessage("§cEl mundo de destino no está disponible.");
                case TELEPORT_FAILED -> player.sendMessage("§cNo se pudo completar el cruce dimensional.");
            }
            return;
        }
    }
}
