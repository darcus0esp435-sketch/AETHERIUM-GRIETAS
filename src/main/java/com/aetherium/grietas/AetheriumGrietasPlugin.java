package com.aetherium.grietas;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumGrietasPlugin extends JavaPlugin {
    private RiftService rifts;

    @Override public void onEnable() {
        rifts = new RiftService(this);
        rifts.load();
        getServer().getScheduler().runTaskTimer(this, rifts::expire, 20L, 20L);
        getCommand("grieta").setExecutor(this::onRiftCommand);
        getLogger().info("AETHERIUM-GRIETAS 0.1.0 habilitado. Duración de Grieta: 1 hora.");
    }

    @Override public void onDisable() { if (rifts != null) rifts.save(); }
    public RiftService rifts() { return rifts; }

    private boolean onRiftCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("aetherium.rifts.admin")) { sender.sendMessage("§cNo tienes permiso."); return true; }
        if (args.length >= 3 && args[0].equalsIgnoreCase("open")) {
            try {
                AdventurerTier tier = args.length >= 4 ? AdventurerTier.fromId(args[3]) : AdventurerTier.F;
                RiftService.Rift r = rifts.open(args[1], args[2], tier);
                sender.sendMessage("§aGrieta abierta: §e" + r.id() + " §7(duración: 1 hora · rango mínimo: " + r.requiredTier() + ")");
            } catch (IllegalArgumentException ex) { sender.sendMessage("§c" + ex.getMessage()); }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("complete")) {
            rifts.complete(args[1]);
            sender.sendMessage("§aGrieta completada: §e" + args[1]);
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("info")) {
            var found = rifts.find(args[1]);
            if (found.isEmpty()) sender.sendMessage("§cGrieta no encontrada.");
            else {
                var r = found.get();
                long remaining = Math.max(0, (r.closesAt() - System.currentTimeMillis()) / 1000L);
                sender.sendMessage("§6Grieta §e" + r.id() + " §7Estado: " + r.state() + " §7Mundo: " + r.world() + " §7Rango mínimo: " + r.requiredTier() + " §7Restante: " + remaining + "s");
            }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("ranking")) {
            sender.sendMessage("§6Clasificación de Grieta §e" + args[1]);
            int place = 1;
            for (var score : rifts.ranking(args[1])) sender.sendMessage("§e#" + place++ + " §f" + score.getKey() + " §7· §b" + score.getValue() + " puntos");
            return true;
        }
        sender.sendMessage("§eUso: /grieta open <id> <mundo> [rango_minimo] | complete <id> | info <id> | ranking <id>");
        return true;
    }
}
