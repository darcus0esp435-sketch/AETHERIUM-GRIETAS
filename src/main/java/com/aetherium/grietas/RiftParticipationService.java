package com.aetherium.grietas;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class RiftParticipationService {
    public enum JoinResult { JOINED, ALREADY_JOINED, CLOSED, TIER_TOO_LOW, WORLD_UNAVAILABLE, TELEPORT_FAILED }
    private final JavaPlugin plugin;
    private final RiftService rifts;
    private final File file;
    private final Map<String, Set<UUID>> participants = new HashMap<>();

    public RiftParticipationService(JavaPlugin plugin, RiftService rifts) {
        this.plugin = plugin; this.rifts = rifts;
        this.file = new File(plugin.getDataFolder(), "rift-participants.yml");
    }

    /** Restore active expedition members after restart; expired/completed rifts are discarded. */
    public synchronized void load() {
        participants.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("participants");
        if (root == null) return;
        for (String riftId : root.getKeys(false)) {
            var rift = rifts.find(riftId);
            if (rift.isEmpty() || rift.get().state() != RiftService.State.OPEN
                    || System.currentTimeMillis() >= rift.get().closesAt()) continue;
            List<String> ids = yaml.getStringList("participants." + riftId);
            Set<UUID> restored = new HashSet<>();
            for (String id : ids) try { restored.add(UUID.fromString(id)); }
            catch (IllegalArgumentException ex) { plugin.getLogger().warning("UUID de participante inválido en " + riftId); }
            if (!restored.isEmpty()) participants.put(riftId, restored);
        }
        save();
    }

    public synchronized JoinResult join(Player player, String riftId, AdventurerTier authoritativeTier) {
        var found = rifts.find(riftId);
        if (found.isEmpty() || found.get().state() != RiftService.State.OPEN
                || System.currentTimeMillis() >= found.get().closesAt()) return JoinResult.CLOSED;
        if (authoritativeTier == null || !rifts.canEnter(riftId, authoritativeTier)) return JoinResult.TIER_TOO_LOW;
        var world = Bukkit.getWorld(found.get().world());
        if (world == null) return JoinResult.WORLD_UNAVAILABLE;
        Set<UUID> joined = participants.computeIfAbsent(riftId, k -> new HashSet<>());
        boolean alreadyJoined = joined.contains(player.getUniqueId());
        if (!player.teleport(world.getSpawnLocation())) return JoinResult.TELEPORT_FAILED;
        if (alreadyJoined) return JoinResult.ALREADY_JOINED;
        joined.add(player.getUniqueId());
        save();
        return JoinResult.JOINED;
    }

    public synchronized boolean leave(String riftId, UUID playerId) {
        Set<UUID> joined = participants.get(riftId);
        if (joined == null || !joined.remove(playerId)) return false;
        if (joined.isEmpty()) participants.remove(riftId);
        save();
        return true;
    }

    public synchronized boolean isParticipant(String riftId, UUID playerId) {
        return participants.getOrDefault(riftId, Set.of()).contains(playerId);
    }

    public synchronized void recordContribution(String riftId, UUID playerId, int points) {
        if (!isParticipant(riftId, playerId))
            throw new IllegalStateException("El jugador no participa en esta Grieta.");
        rifts.addScore(riftId, playerId, points);
    }

    public synchronized Set<UUID> participants(String riftId) {
        return Set.copyOf(participants.getOrDefault(riftId, Set.of()));
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (var entry : participants.entrySet()) {
            List<String> ids = entry.getValue().stream().map(UUID::toString).sorted().toList();
            yaml.set("participants." + entry.getKey(), ids);
        }
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs())
                throw new IOException("No se pudo crear el directorio de Grietas.");
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("No se pudieron guardar participantes de Grietas: " + ex.getMessage());
        }
    }
}
