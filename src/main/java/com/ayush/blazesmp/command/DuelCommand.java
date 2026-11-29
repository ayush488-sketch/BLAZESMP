package com.ayush.blazesmp.command;

import com.ayush.blazesmp.BLAZESMP;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class DuelCommand implements CommandExecutor {

    private final BLAZELANDS plugin;
    // targetUUID -> requesterUUID
    private final Map<UUID, UUID> pendingRequests = new ConcurrentHashMap<>();

    public DuelCommand(BLAZESMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cYe command sirf player use kar sakta hai.");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage("§cUsage: /duel <playername> ya /duel accept <playername>");
            return true;
        }

        String first = args[0].toLowerCase(Locale.ROOT);
        if (first.equals("accept")) {
            UUID requesterId = pendingRequests.remove(player.getUniqueId());
            if (requesterId == null) {
                player.sendMessage("§cTumhare paas koi pending duel request nahi hai.");
                return true;
            }
            Player requester = Bukkit.getPlayer(requesterId);
            if (requester == null || !requester.isOnline()) {
                player.sendMessage("§cJis player ne duel bheja tha wo ab online nahi hai.");
                return true;
            }
            if (args.length >= 2 && !requester.getName().equalsIgnoreCase(args[1])) {
                pendingRequests.put(player.getUniqueId(), requesterId);
                player.sendMessage("§cIs player ki koi pending duel request nahi hai.");
                return true;
            }
            startDuelTeleport(requester, player);
            return true;
        }

        if (first.equals("decline")) {
            UUID requesterId = pendingRequests.remove(player.getUniqueId());
            if (requesterId == null) {
                player.sendMessage("§cKoi pending duel request nahi hai.");
                return true;
            }
            Player requester = Bukkit.getPlayer(requesterId);
            if (requester != null) {
                requester.sendMessage("§c" + player.getName() + " ne tumhari duel request decline kar di.");
            }
            player.sendMessage("§eDuel request decline kar di gayi.");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null || !target.isOnline()) {
            player.sendMessage("§cPlayer online nahi mila.");
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("§cKhud ke saath duel nahi kar sakte.");
            return true;
        }

        pendingRequests.put(target.getUniqueId(), player.getUniqueId());
        player.sendMessage("§a" + target.getName() + " ko duel request bhej di gayi!");

        target.sendMessage("§6" + player.getName() + " wants to duel you");
        TextComponent acceptBtn = new TextComponent("§a§l[Accept] ");
        acceptBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duel accept " + player.getName()));

        TextComponent declineBtn = new TextComponent("§c§l[Decline]");
        declineBtn.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/duel decline"));

        target.spigot().sendMessage(acceptBtn, declineBtn);
        target.sendMessage("§7Ya type karo: §e/duel accept " + player.getName());
        return true;
    }

    private void startDuelTeleport(Player p1, Player p2) {
        World world = p1.getWorld();
        Location spawn = world.getSpawnLocation();

        int minDist = Math.max(100, plugin.getConfig().getInt("settings.duel-min-distance", 1000));
        int maxDist = Math.max(minDist + 100, plugin.getConfig().getInt("settings.duel-max-distance", 10000));

        Location arenaCenter = findSafeSpotAwayFromSpawn(world, spawn, minDist, maxDist);
        Location loc1 = arenaCenter.clone().add(2, 0, 0);
        Location loc2 = arenaCenter.clone().add(-2, 0, 0);

        p1.teleport(loc1);
        p2.teleport(loc2);

        p1.sendMessage("§aDuel start! Spawn se door random spot par teleport ho gaye!");
        p2.sendMessage("§aDuel start! Spawn se door random spot par teleport ho gaye!");
    }

    private Location findSafeSpotAwayFromSpawn(World world, Location spawn, int minDist, int maxDist) {
        for (int attempt = 0; attempt < 25; attempt++) {
            double angle = Math.random() * 2 * Math.PI;
            double dist = minDist + Math.random() * (maxDist - minDist);
            int x = spawn.getBlockX() + (int) Math.round(Math.cos(angle) * dist);
            int z = spawn.getBlockZ() + (int) Math.round(Math.sin(angle) * dist);

            if (spawn.distance(new Location(world, x, spawn.getY(), z)) < minDist) continue;

            int y = world.getHighestBlockYAt(x, z);
            if (y < world.getMinHeight() + 2) continue;

            return new Location(world, x + 0.5, y + 1.0, z + 0.5);
        }
        return new Location(world, spawn.getX() + minDist, world.getHighestBlockYAt(spawn.getBlockX() + minDist, spawn.getBlockZ()) + 1.0, spawn.getZ());
    }
              }
              
