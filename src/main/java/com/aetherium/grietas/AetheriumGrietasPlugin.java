package com.aetherium.grietas;

import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumGrietasPlugin extends JavaPlugin {
    private RiftService rifts;

    @Override public void onEnable() {
        rifts = new RiftService(this);
        rifts.load();
        getServer().getScheduler().runTaskTimer(this, rifts::expire, 20L, 20L);
        getLogger().info("AETHERIUM-GRIETAS 0.1.0 habilitado. Duración de Grieta: 1 hora.");
    }

    @Override public void onDisable() { if (rifts != null) rifts.save(); }
    public RiftService rifts() { return rifts; }
}
