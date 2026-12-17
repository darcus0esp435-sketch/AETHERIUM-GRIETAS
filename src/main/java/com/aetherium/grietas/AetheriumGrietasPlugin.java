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
    @Override public void onEnable(){
        rifts=new RiftService(this);rifts.load();participation=new RiftParticipationService(this,rifts);participation.load();
        portalCoordinator=new RiftPortalCoordinator(rifts,new BukkitRiftPortalProvider());
        rankProvider=new BukkitAdventurerRankProvider();
        try { portalCoordinator.restoreActive(); }
        catch (IllegalStateException ex) { getLogger().warning("Portales no disponible al iniciar; se reintentará: "+ex.getMessage()); }
        getServer().getScheduler().runTaskTimer(this,()->{
            rifts.expire();
            try { for(var rift:rifts.all()) portalCoordinator.synchronizeExpiration(rift.id()); }
            catch (IllegalStateException ex) { getLogger().fine("Sincronización de portales pendiente: "+ex.getMessage()); }
        },20L,20L*30L);
        getCommand("grieta").setExecutor(this::onRiftCommand);
        getLogger().info("AETHERIUM-GRIETAS 0.3.4 habilitado. Duración de Grieta: 1 hora.");
    }
    @Override public void onDisable(){if(participation!=null)participation.save();if(rifts!=null)rifts.save();}
    public RiftService rifts(){return rifts;}
    public RiftParticipationService participation(){return participation;}
    public RiftPortalCoordinator portalCoordinator(){return portalCoordinator;}

    private boolean onRiftCommand(CommandSender sender,Command command,String label,String[] args){
        if(args.length==2&&args[0].equalsIgnoreCase("join")){
            if(!(sender instanceof Player player)){sender.sendMessage("§cSolo un jugador puede entrar en una Grieta.");return true;}
            AdventurerTier tier=rankProvider.rankOf(player);
            if(tier==null){player.sendMessage("§cNo se pudo consultar tu rango autoritativo. Comprueba que AETHERIUM-CHARACTERS esté instalado.");return true;}
            RiftParticipationService.JoinResult result=participation.join(player,args[1],tier);
            switch(result){
                case JOINED -> player.sendMessage("§aHas entrado en la Grieta §e"+args[1]+"§a.");
                case ALREADY_JOINED -> player.sendMessage("§eYa figuras como participante de esta Grieta.");
                case CLOSED -> player.sendMessage("§cLa Grieta no existe, está cerrada o expiró.");
                case TIER_TOO_LOW -> player.sendMessage("§cTu rango de aventurero no alcanza el requisito de esta Grieta.");
                case WORLD_UNAVAILABLE -> player.sendMessage("§cEl mundo de la Grieta no está disponible.");
                case TELEPORT_FAILED -> player.sendMessage("§cNo se pudo completar el traslado a la Grieta.");
            }
            return true;
        }
        if(!sender.hasPermission("aetherium.rifts.admin")){sender.sendMessage("§cNo tienes permiso.");return true;}
        if(args.length>=4&&args[0].equalsIgnoreCase("open")){try{
            AdventurerTier tier=args.length>=5?AdventurerTier.fromId(args[4]):AdventurerTier.F;
            var r=portalCoordinator.open(args[1],args[2],args[3],tier);
            sender.sendMessage("§aGrieta abierta: §e"+r.id()+" §7(desde "+r.originWorld()+" hacia "+r.world()+" · 1 hora · rango "+r.requiredTier()+")");
        }catch(RuntimeException ex){sender.sendMessage("§cNo se pudo abrir la Grieta: "+ex.getMessage());}return true;}
        if(args.length==2&&args[0].equalsIgnoreCase("complete")){portalCoordinator.complete(args[1]);sender.sendMessage("§aGrieta completada y portal temporal cerrado: §e"+args[1]);return true;}
        if(args.length==2&&args[0].equalsIgnoreCase("info")){var found=rifts.find(args[1]);if(found.isEmpty())sender.sendMessage("§cGrieta no encontrada.");else{var r=found.get();long remaining=Math.max(0,(r.closesAt()-System.currentTimeMillis())/1000L);sender.sendMessage("§6Grieta §e"+r.id()+" §7Estado: "+r.state()+" §7Mundo: "+r.world()+" §7Rango mínimo: "+r.requiredTier()+" §7Restante: "+remaining+"s");}return true;}
        if(args.length==2&&args[0].equalsIgnoreCase("participants")){var members=participation.participants(args[1]);sender.sendMessage("§6Participantes de §e"+args[1]+"§6: §f"+members.size());for(var member:members)sender.sendMessage("§7- §f"+member);return true;}
        if(args.length==2&&args[0].equalsIgnoreCase("ranking")){sender.sendMessage("§6Clasificación de Grieta §e"+args[1]);int place=1;for(var score:rifts.ranking(args[1]))sender.sendMessage("§e#"+place+++ " §f"+score.getKey()+" §7· §b"+score.getValue()+" puntos");return true;}
        sender.sendMessage("§eUso: /grieta join <id> | open <id> <mundo_origen> <mundo_grieta> [rango_minimo] | complete <id> | info <id> | ranking <id> | participants <id>");return true;
    }
}
