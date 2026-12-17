package com.aetherium.grietas;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class RiftService {
    public enum State { OPEN, COMPLETED, EXPIRED }
    public record Rift(String id, String world, long openedAt, long closesAt, State state) {}

    private static final long LIFETIME_MS = 3_600_000L;
    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Rift> rifts = new HashMap<>();
    private final Map<String, Map<UUID, Integer>> scores = new HashMap<>();

    public RiftService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "rifts.yml");
    }

    public synchronized void load() {
        rifts.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = y.getConfigurationSection("rifts");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            try {
                State state = State.valueOf(s.getString("state", "OPEN"));
                Rift r = new Rift(id, s.getString("world", ""), s.getLong("opened-at"),
                        s.getLong("closes-at"), state);
                rifts.put(id, r);
                ConfigurationSection ranking = s.getConfigurationSection("scores");
                if (ranking != null) {
                    Map<UUID, Integer> map = new HashMap<>();
                    for (String key : ranking.getKeys(false)) {
                        try { map.put(UUID.fromString(key), ranking.getInt(key)); } catch (IllegalArgumentException ignored) {}
                    }
                    scores.put(id, map);
                }
            } catch (RuntimeException ex) { plugin.getLogger().warning("Grieta inválida ignorada: " + id); }
        }
        expire();
    }

    public synchronized Rift open(String id, String world) {
        if (id == null || !id.matches("[a-z0-9_.:-]{2,96}") || world == null || world.isBlank())
            throw new IllegalArgumentException("ID y mundo válidos son obligatorios.");
        long now = System.currentTimeMillis();
        Rift r = new Rift(id, world, now, now + LIFETIME_MS, State.OPEN);
        rifts.put(id, r);
        scores.put(id, new HashMap<>());
        save();
        return r;
    }

    public synchronized void addScore(String riftId, UUID playerId, int points) {
        Rift r = rifts.get(riftId);
        if (r == null || r.state() != State.OPEN) throw new IllegalStateException("La Grieta no está abierta.");
        if (points <= 0) throw new IllegalArgumentException("Los puntos deben ser positivos.");
        scores.computeIfAbsent(riftId, k -> new HashMap<>()).merge(playerId, points, Integer::sum);
        save();
    }

    public synchronized List<Map.Entry<UUID, Integer>> ranking(String riftId) {
        return scores.getOrDefault(riftId, Map.of()).entrySet().stream()
                .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed()).toList();
    }

    public synchronized void complete(String id) {
        Rift r = rifts.get(id);
        if (r == null || r.state() != State.OPEN) return;
        rifts.put(id, new Rift(id, r.world(), r.openedAt(), r.closesAt(), State.COMPLETED));
        save();
    }

    public synchronized void expire() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Rift r : new ArrayList<>(rifts.values())) {
            if (r.state() == State.OPEN && now >= r.closesAt()) {
                rifts.put(r.id(), new Rift(r.id(), r.world(), r.openedAt(), r.closesAt(), State.EXPIRED));
                changed = true;
            }
        }
        if (changed) save();
    }

    public synchronized Optional<Rift> find(String id) { return Optional.ofNullable(rifts.get(id)); }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Rift r : rifts.values()) {
            String p = "rifts." + r.id();
            y.set(p + ".world", r.world());
            y.set(p + ".opened-at", r.openedAt());
            y.set(p + ".closes-at", r.closesAt());
            y.set(p + ".state", r.state().name());
            for (var e : scores.getOrDefault(r.id(), Map.of()).entrySet())
                y.set(p + ".scores." + e.getKey(), e.getValue());
        }
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) { plugin.getLogger().severe("No se pudo guardar rifts.yml: " + ex.getMessage()); }
    }
}
