package com.aetherium.grietas;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** Persistent physical activation areas for one-hour rift portals. */
public final class RiftPortalAnchorStore {
    public record Anchor(String riftId, String world, double x, double y, double z, double radius) {
        public boolean contains(String candidateWorld, double px, double py, double pz) {
            if (candidateWorld == null || !world.equalsIgnoreCase(candidateWorld)) return false;
            double dx = px - x, dz = pz - z;
            return Math.abs(py - y) <= 2.5 && dx * dx + dz * dz <= radius * radius;
        }
    }

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Anchor> anchors = new HashMap<>();

    public RiftPortalAnchorStore(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
        this.file = new File(plugin.getDataFolder(), "rift-portal-anchors.yml");
    }

    public synchronized void load() {
        anchors.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("anchors");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            try {
                Anchor anchor = new Anchor(id, s.getString("world", ""),
                        s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                        s.getDouble("radius", 2.5));
                if (!anchor.world().isBlank() && isValidRadius(anchor.radius())) anchors.put(id, anchor);
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Ancla de portal inválida ignorada: " + id);
            }
        }
    }

    public static boolean isValidRadius(double radius) {
        return Double.isFinite(radius) && radius >= 1.0 && radius <= 6.0;
    }

    public synchronized Anchor set(String riftId, String world, double x, double y, double z, double radius) {
        if (riftId == null || !riftId.matches("[a-z0-9_.:-]{2,96}"))
            throw new IllegalArgumentException("ID de Grieta inválido.");
        if (world == null || world.isBlank()) throw new IllegalArgumentException("Mundo inválido.");
        if (!isValidRadius(radius)) throw new IllegalArgumentException("El radio debe estar entre 1 y 6 bloques.");
        Anchor anchor = new Anchor(riftId, world, x, y, z, radius);
        anchors.put(riftId, anchor);
        save();
        return anchor;
    }

    public synchronized boolean remove(String riftId) {
        if (anchors.remove(riftId) == null) return false;
        save();
        return true;
    }

    public synchronized Optional<Anchor> find(String riftId) {
        return Optional.ofNullable(anchors.get(riftId));
    }

    public synchronized Collection<Anchor> all() {
        return List.copyOf(anchors.values());
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Anchor a : anchors.values()) {
            String p = "anchors." + a.riftId();
            yaml.set(p + ".world", a.world());
            yaml.set(p + ".x", a.x());
            yaml.set(p + ".y", a.y());
            yaml.set(p + ".z", a.z());
            yaml.set(p + ".radius", a.radius());
        }
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs())
                throw new IOException("No se pudo crear el directorio de Grietas.");
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("No se pudieron guardar las anclas de Grietas: " + ex.getMessage());
        }
    }
}
