package com.aetherium.grietas;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class RiftService {
    public enum State { OPEN, COMPLETED, EXPIRED }
    public record Rift(String id, String world, String originWorld, long openedAt, long closesAt, State state, AdventurerTier requiredTier) {}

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
                AdventurerTier tier = AdventurerTier.fromId(s.getString("required-tier", "F"));
                Rift r = new Rift(id, s.getString("world", ""), s.getString("origin-world", s.getString("world", "")), s.getLong("opened-at"),
                        s.getLong("closes-at"), state, tier);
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

    public synchronized Rift open(String id, String world) { return open(id, world, world, AdventurerTier.F); }

    public synchronized Rift open(String id, String world, AdventurerTier requiredTier) { return open(id, world, world, requiredTier); }

    public synchronized Rift open(String id, String originWorld, String world, AdventurerTier requiredTier) {
        if (id == null || !id.matches("[a-z0-9_.:-]{2,96}") || world == null || world.isBlank() || originWorld == null || originWorld.isBlank())
            throw new IllegalArgumentException("ID y mundo válidos son obligatorios.");
        long now = System.currentTimeMillis();
        Rift r = new Rift(id, world, originWorld, now, now + LIFETIME_MS, State.OPEN, Objects.requireNonNull(requiredTier));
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
        rifts.put(id, new Rift(id, r.world(), r.originWorld(), r.openedAt(), r.closesAt(), State.COMPLETED, r.requiredTier()));
        save();
    }

    public synchronized void expire() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Rift r : new ArrayList<>(rifts.values())) {
            if (r.state() == State.OPEN && now >= r.closesAt()) {
                rifts.put(r.id(), new Rift(r.id(), r.world(), r.originWorld(), r.openedAt(), r.closesAt(), State.EXPIRED, r.requiredTier()));
                changed = true;
            }
        }
        if (changed) save();
    }

    public synchronized boolean canEnter(String riftId, AdventurerTier playerTier) {
        Rift r = rifts.get(riftId);
        return r != null && r.state() == State.OPEN && System.currentTimeMillis() < r.closesAt()
                && playerTier != null && playerTier.isAtLeast(r.requiredTier());
    }

    public synchronized Optional<Rift> find(String id) { return Optional.ofNullable(rifts.get(id)); }
    public synchronized Collection<Rift> all() { return List.copyOf(rifts.values()); }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Rift r : rifts.values()) {
            String p = "rifts." + r.id();
            y.set(p + ".world", r.world());
            y.set(p + ".origin-world", r.originWorld());
            y.set(p + ".opened-at", r.openedAt());
            y.set(p + ".closes-at", r.closesAt());
            y.set(p + ".state", r.state().name()); y.set(p + ".required-tier", r.requiredTier().name());
            for (var e : scores.getOrDefault(r.id(), Map.of()).entrySet())
                y.set(p + ".scores." + e.getKey(), e.getValue());
        }
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) { plugin.getLogger().severe("No se pudo guardar rifts.yml: " + ex.getMessage()); }
    }
}
