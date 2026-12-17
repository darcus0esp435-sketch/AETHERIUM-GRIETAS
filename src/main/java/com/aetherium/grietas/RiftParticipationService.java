package com.aetherium.grietas;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.*;

/** Participation API. The caller must supply a tier obtained from the trusted Characters API. */
public final class RiftParticipationService {
    public enum JoinResult { JOINED, ALREADY_JOINED, CLOSED, TIER_TOO_LOW, WORLD_UNAVAILABLE, TELEPORT_FAILED }
    private final JavaPlugin plugin;
    private final RiftService rifts;
    private final Map<String, Set<UUID>> participants = new HashMap<>();
    public RiftParticipationService(JavaPlugin plugin, RiftService rifts) { this.plugin=plugin; this.rifts=rifts; }

    public synchronized JoinResult join(Player player, String riftId, AdventurerTier authoritativeTier) {
        var found=rifts.find(riftId);
        if(found.isEmpty() || found.get().state()!=RiftService.State.OPEN) return JoinResult.CLOSED;
        if(authoritativeTier==null || !rifts.canEnter(riftId, authoritativeTier)) return JoinResult.TIER_TOO_LOW;
        Set<UUID> joined=participants.computeIfAbsent(riftId,k->new HashSet<>());
        if(joined.contains(player.getUniqueId())) return JoinResult.ALREADY_JOINED;
        var world=Bukkit.getWorld(found.get().world());
        if(world==null) return JoinResult.WORLD_UNAVAILABLE;
        if(!player.teleport(world.getSpawnLocation())) return JoinResult.TELEPORT_FAILED;
        joined.add(player.getUniqueId());
        return JoinResult.JOINED;
    }
    public synchronized boolean isParticipant(String riftId, UUID playerId) {
        return participants.getOrDefault(riftId, Set.of()).contains(playerId);
    }
    public synchronized void recordContribution(String riftId, UUID playerId, int points) {
        if(!isParticipant(riftId,playerId)) throw new IllegalStateException("El jugador no participa en esta Grieta.");
        rifts.addScore(riftId,playerId,points);
    }
    public synchronized Set<UUID> participants(String riftId) {
        return Set.copyOf(participants.getOrDefault(riftId,Set.of()));
    }
}
