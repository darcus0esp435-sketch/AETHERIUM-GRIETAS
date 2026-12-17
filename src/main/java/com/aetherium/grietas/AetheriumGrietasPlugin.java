package com.aetherium.grietas;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class AetheriumGrietasPlugin extends JavaPlugin {
    private RiftService rifts;
    private RiftParticipationService participation;
    private RiftPortalCoordinator portalCoordinator;
    private BukkitAdventurerRankProvider rankProvider;
    private RiftPortalAnchorStore anchors;
    private RiftFieldBroadcaster fieldBroadcaster;

    @Override public void onEnable() {
        rifts = new RiftService(this);
        rifts.load();
        participation = new RiftParticipationService(this, rifts);
        participation.load();
        portalCoordinator = new RiftPortalCoordinator(rifts, new BukkitRiftPortalProvider());
        rankProvider = new BukkitAdventurerRankProvider();
        anchors = new RiftPortalAnchorStore(this);
        anchors.load();
        fieldBroadcaster = new RiftFieldBroadcaster(this, anchors);
        getServer().getPluginManager().registerEvents(
                new RiftPortalEntryListener(rifts, participation, anchors, rankProvider), this);
        getServer().getPluginManager().registerEvents(
                new RiftFieldSyncListener(this, fieldBroadcaster), this);
        try {
            portalCoordinator.restoreActive();
        } catch (IllegalStateException ex) {
            getLogger().warning("Portales no disponible al iniciar; se reintentará: " + ex.getMessage());
        }
        getServer().getScheduler().runTask(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) fieldBroadcaster.sync(player);
        });
        getServer().getScheduler().runTaskTimer(this, () -> {
            rifts.expire();
            for (var rift : rifts.all()) {
                try {
                    portalCoordinator.synchronizeExpiration(rift.id());
                } catch (IllegalStateException ex) {
                    getLogger().fine("Sincronización de portales pendiente: " + ex.getMessage());
                }
                if (rift.state() != RiftService.State.OPEN) {
                    anchors.find(rift.id()).ifPresent(anchor -> fieldBroadcaster.broadcast(anchor, false));
                    anchors.remove(rift.id());
                }
            }
        }, 20L, 20L * 30L);
        getCommand("grieta").setExecutor(this::onRiftCommand);
        getLogger().info("AETHERIUM-GRIETAS 0.3.6 habilitado. Campos físicos sincronizados con VISUALS.");
    }

    @Override public void onDisable() {
        if (anchors != null) anchors.save();
        if (participation != null) participation.save();
        if (rifts != null) rifts.save();
    }

    public RiftService rifts() { return rifts; }
    public RiftParticipationService participation() { return participation; }
    public RiftPortalCoordinator portalCoordinator() { return portalCoordinator; }

    private boolean onRiftCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("join")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("§cSolo un jugador puede entrar en una Grieta.");
                return true;
            }
            AdventurerTier tier = rankProvider.rankOf(player);
            if (tier == null) {
                player.sendMessage("§cNo se pudo consultar tu rango autoritativo. Comprueba que AETHERIUM-CHARACTERS esté instalado.");
                return true;
            }
            sendJoinResult(player, args[1], participation.join(player, args[1], tier));
            return true;
        }

        if (!sender.hasPermission("aetherium.rifts.admin")) {
            sender.sendMessage("§cNo tienes permiso.");
            return true;
        }

        if (args.length >= 2 && args[0].equalsIgnoreCase("anchor")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("§cDebes ejecutar este comando dentro del juego.");
                return true;
            }
            var rift = rifts.find(args[1]);
            if (rift.isEmpty() || rift.get().state() != RiftService.State.OPEN) {
                sender.sendMessage("§cLa Grieta debe estar abierta antes de colocar su ancla.");
                return true;
            }
            if (!player.getWorld().getName().equalsIgnoreCase(rift.get().originWorld())) {
                sender.sendMessage("§cDebes colocar el ancla en el mundo de origen: §e" + rift.get().originWorld());
                return true;
            }
            double radius = 2.5;
            if (args.length >= 3) {
                try { radius = Double.parseDouble(args[2]); }
                catch (NumberFormatException ex) { sender.sendMessage("§cRadio inválido. Usa un número entre 1 y 6."); return true; }
            }
            try {
                var a = anchors.set(args[1], player.getWorld().getName(),
                        player.getLocation().getX(), player.getLocation().getY(),
                        player.getLocation().getZ(), radius);
                fieldBroadcaster.broadcast(a, true);
                sender.sendMessage("§aCampo dimensional anclado para §e" + a.riftId()
                        + " §aen §e" + a.world() + " §7(radio " + a.radius() + ").");
            } catch (IllegalArgumentException ex) {
                sender.sendMessage("§c" + ex.getMessage());
            }
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("unanchor")) {
            var old = anchors.find(args[1]);
            old.ifPresent(anchor -> fieldBroadcaster.broadcast(anchor, false));
            boolean removed = anchors.remove(args[1]);
            sender.sendMessage(removed ? "§aAncla eliminada para §e" + args[1] + "§a."
                    : "§eEsa Grieta no tiene un ancla registrada.");
            return true;
        }

        if (args.length >= 4 && args[0].equalsIgnoreCase("open")) {
            try {
                AdventurerTier tier = args.length >= 5 ? AdventurerTier.fromId(args[4]) : AdventurerTier.F;
                var r = portalCoordinator.open(args[1], args[2], args[3], tier);
                sender.sendMessage("§aGrieta abierta: §e" + r.id() + " §7(desde " + r.originWorld()
                        + " hacia " + r.world() + " · 1 hora · rango " + r.requiredTier() + ")");
            } catch (RuntimeException ex) {
                sender.sendMessage("§cNo se pudo abrir la Grieta: " + ex.getMessage());
            }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("complete")) {
            portalCoordinator.complete(args[1]);
            anchors.find(args[1]).ifPresent(anchor -> fieldBroadcaster.broadcast(anchor, false));
            anchors.remove(args[1]);
            sender.sendMessage("§aGrieta completada y portal temporal cerrado: §e" + args[1]);
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("info")) {
            var found = rifts.find(args[1]);
            if (found.isEmpty()) sender.sendMessage("§cGrieta no encontrada.");
            else {
                var r = found.get();
                long remaining = Math.max(0, (r.closesAt() - System.currentTimeMillis()) / 1000L);
                sender.sendMessage("§6Grieta §e" + r.id() + " §7Estado: " + r.state()
                        + " §7Mundo: " + r.world() + " §7Rango mínimo: " + r.requiredTier()
                        + " §7Restante: " + remaining + "s");
                sender.sendMessage(anchors.find(r.id()).isPresent()
                        ? "§aCampo físico: configurado" : "§eCampo físico: sin ancla");
            }
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("participants")) {
            var members = participation.participants(args[1]);
            sender.sendMessage("§6Participantes de §e" + args[1] + "§6: §f" + members.size());
            for (var member : members) sender.sendMessage("§7- §f" + member);
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("ranking")) {
            sender.sendMessage("§6Clasificación de Grieta §e" + args[1]);
            int place = 1;
            for (var score : rifts.ranking(args[1]))
                sender.sendMessage("§e#" + place++ + " §f" + score.getKey() + " §7· §b" + score.getValue() + " puntos");
            return true;
        }
        sender.sendMessage("§eUso: /grieta join <id> | open <id> <mundo_origen> <mundo_grieta> [rango_minimo]"
                + " | anchor <id> [radio_1-6] | unanchor <id> | complete <id> | info <id> | ranking <id> | participants <id>");
        return true;
    }

    private void sendJoinResult(Player player, String id, RiftParticipationService.JoinResult result) {
        switch (result) {
            case JOINED -> player.sendMessage("§aHas entrado en la Grieta §e" + id + "§a.");
            case ALREADY_JOINED -> player.sendMessage("§eYa figuras como participante de esta Grieta.");
            case CLOSED -> player.sendMessage("§cLa Grieta no existe, está cerrada o expiró.");
            case TIER_TOO_LOW -> player.sendMessage("§cTu rango de aventurero no alcanza el requisito de esta Grieta.");
            case WORLD_UNAVAILABLE -> player.sendMessage("§cEl mundo de la Grieta no está disponible.");
            case TELEPORT_FAILED -> player.sendMessage("§cNo se pudo completar el traslado a la Grieta.");
        }
    }
}
