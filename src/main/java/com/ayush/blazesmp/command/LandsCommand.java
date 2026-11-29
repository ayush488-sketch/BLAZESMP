package com.ayush.blazesmp.command;

import com.ayush.blazesmp.BLAZESMP;
import com.ayush.blazesmp.manager.LandManager;
import com.ayush.blazesmp.model.LandData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class LandsCommand implements CommandExecutor, Listener {

    private final BLAZESMP plugin;
    private final LandManager landManager;
    private final Map<UUID, String> pendingDelete = new HashMap<>();

    public LandsCommand(BLAZESMP plugin, LandManager landManager) {
        this.plugin = plugin;
        this.landManager = landManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("reload")) {
            if (!sender.hasPermission("blazesmp.reload")) {
                sender.sendMessage("§cTumhare paas reload ki permission nahi hai.");
                return true;
            }
            plugin.reloadConfig();
            landManager.loadLands();
            sender.sendMessage("§aBLAZESMP config aur lands reload ho gaye!");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cYe command sirf player use kar sakta hai.");
            return true;
        }

        switch (sub) {
            case "create" -> handleCreate(player, args);
            case "claim" -> handleClaim(player);
            case "unclaim" -> handleUnclaim(player);
            case "trust" -> handleTrust(player, args, true);
            case "untrust" -> handleTrust(player, args, false);
            case "ban" -> handleBan(player, args, true);
            case "unban" -> handleBan(player, args, false);
            case "setwarp" -> handleSetWarp(player, args);
            case "warp" -> handleWarp(player, args);
            case "storage" -> handleStorage(player, args);
            case "delete" -> handleDeletePrompt(player, args);
            default -> sendHelp(player);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6§l--- BLAZESMP HELP ---");
        sender.sendMessage("§e/lands create <name> §7- Naya land banao");
        sender.sendMessage("§e/lands claim §7- Pura chunk claim karo");
        sender.sendMessage("§e/lands unclaim §7- Current chunk unclaim karo");
        sender.sendMessage("§e/lands trust <player> §7- Player ko land/bank/storage access do");
        sender.sendMessage("§e/lands untrust <player> §7- Trust hatao");
        sender.sendMessage("§e/lands ban <player> §7- Player ko land se ban aur bahar karo");
        sender.sendMessage("§e/lands unban <player> §7- Ban hatao");
        sender.sendMessage("§e/lands setwarp <name> §7- Land warp set karo");
        sender.sendMessage("§e/lands warp <name> §7- Land warp par TP ho");
        sender.sendMessage("§e/lands storage [1/2/...] §7- Double chest storage kholo");
        sender.sendMessage("§e/lands delete <name> §7- Confirm/Cancel GUI se land delete karo");
        sender.sendMessage("§e/bank add <amount> | /bank take <amount>");
        sender.sendMessage("§e/cf add <amount> | /cf refund | /duel <player>");
    }

    private void handleCreate(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /lands create <landname>");
            return;
        }
        String name = args[1];
        if (landManager.getLandByName(name) != null) {
            player.sendMessage("§cIs naam ka land pehle se maujood hai!");
            return;
        }
        landManager.createLand(name, player.getUniqueId());
        player.sendMessage("§aLand §e" + name + " §aban gaya! Ab §e/lands claim §ase chunk claim karo.");
    }

    private void handleClaim(Player player) {
        List<String> disabledWorlds = plugin.getConfig().getStringList("lands.disabled-worlds");
        if (disabledWorlds.contains(player.getWorld().getName())) {
            player.sendMessage("§cIs world mein land claim allow nahi hai.");
            return;
        }

        LandData existing = landManager.getLandAt(player.getLocation());
        if (existing != null) {
            player.sendMessage("§cYe chunk pehle se §e" + existing.getName() + " §ckey under claimed hai.");
            return;
        }

        List<LandData> owned = landManager.getLandsOwnedBy(player.getUniqueId());
        boolean requireLand = plugin.getConfig().getBoolean("lands.require-land-before-claim", true);

        if (owned.isEmpty()) {
            if (requireLand) {
                player.sendMessage("§cPehle §e/lands create <landname> §cse apna land create karo!");
                return;
            }
            landManager.createLand(player.getName() + "_land", player.getUniqueId());
            owned = landManager.getLandsOwnedBy(player.getUniqueId());
        }

        int maxClaims = landManager.getMaxClaims(player);
        int currentClaims = landManager.getTotalClaimsForPlayer(player.getUniqueId());
        if (currentClaims >= maxClaims) {
            player.sendMessage("§cTumhari max chunk claim limit (§e" + maxClaims + "§c) poori ho chuki hai!");
            return;
        }

        LandData targetLand = owned.get(0);
        if (landManager.claimChunk(targetLand, player.getLocation())) {
            int cx = player.getLocation().getBlockX() >> 4;
            int cz = player.getLocation().getBlockZ() >> 4;
            player.sendMessage("§aChunk (§e" + cx + ", " + cz + "§a) upar se neeche tak §e" + targetLand.getName() + " §ame claim ho gaya! (§7" + (currentClaims + 1) + "/" + maxClaims + "§a)");
        }
    }

    private void handleUnclaim(Player player) {
        LandData land = landManager.getLandAt(player.getLocation());
        if (land == null) {
            player.sendMessage("§cYe chunk kisi land mein claimed nahi hai.");
            return;
        }
        if (!land.getOwner().equals(player.getUniqueId())) {
            player.sendMessage("§cSirf land owner hi chunk unclaim kar sakta hai.");
            return;
        }
        if (landManager.unclaimChunk(land, player.getLocation())) {
            player.sendMessage("§aChunk unclaim ho gaya.");
        }
    }

    private void handleTrust(Player player, String[] args, boolean trust) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /lands " + (trust ? "trust" : "untrust") + " <playername>");
            return;
        }
        LandData land = getTargetLandForOwner(player);
        if (land == null) {
            player.sendMessage("§cTumhare paas koi land nahi hai.");
            return;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("§cKhud par ye command use nahi kar sakte.");
            return;
        }

        if (trust) {
            land.getBanned().remove(target.getUniqueId());
            land.getTrusted().add(target.getUniqueId());
            landManager.saveLands();
            player.sendMessage("§a" + args[1] + " ko land, bank aur storage ka shared access mil gaya!");
        } else {
            land.getTrusted().remove(target.getUniqueId());
            landManager.saveLands();
            player.sendMessage("§e" + args[1] + " ka trust access hata diya gaya.");
        }
    }

    private void handleBan(Player player, String[] args, boolean ban) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /lands " + (ban ? "ban" : "unban") + " <playername>");
            return;
        }
        LandData land = getTargetLandForOwner(player);
        if (land == null) {
            player.sendMessage("§cTumhare paas koi land nahi hai.");
            return;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("§cKhud ko ban nahi kar sakte.");
            return;
        }

        if (ban) {
            land.getTrusted().remove(target.getUniqueId());
            land.getBanned().add(target.getUniqueId());
            landManager.saveLands();
            player.sendMessage("§c" + args[1] + " ko land §e" + land.getName() + " §cse ban kar diya gaya.");

            Player onlineTarget = Bukkit.getPlayer(target.getUniqueId());
            if (onlineTarget != null && landManager.getLandAt(onlineTarget.getLocation()) == land) {
                Location spawn = onlineTarget.getWorld().getSpawnLocation();
                onlineTarget.teleport(spawn);
                onlineTarget.sendMessage("§cTumhe is land se ban kar diya gaya aur bahar teleport kar diya gaya!");
            }
        } else {
            land.getBanned().remove(target.getUniqueId());
            landManager.saveLands();
            player.sendMessage("§a" + args[1] + " ka land ban hata diya gaya.");
        }
    }

    private void handleSetWarp(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /lands setwarp <warpname>");
            return;
        }
        LandData land = landManager.getLandAt(player.getLocation());
        if (land == null || !land.hasAccess(player.getUniqueId())) {
            player.sendMessage("§cWarp set karne ke liye apne ya trusted land mein khade ho.");
            return;
        }
        String warpName = args[1].toLowerCase(Locale.ROOT);
        land.getWarps().put(warpName, player.getLocation().clone());
        landManager.saveLands();
        player.sendMessage("§aLand warp §e" + warpName + " §aset ho gaya!");
    }

    private void handleWarp(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /lands warp <warpname>");
            return;
        }
        String warpName = args[1].toLowerCase(Locale.ROOT);
        for (LandData land : landManager.getAccessibleLands(player.getUniqueId())) {
            if (land.getBanned().contains(player.getUniqueId())) continue;
            Location dest = land.getWarps().get(warpName);
            if (dest != null && dest.getWorld() != null) {
                player.teleport(dest);
                player.sendMessage("§aWarp §e" + warpName + " §apar teleport ho gaye!");
                return;
            }
        }
        player.sendMessage("§cIs naam ka accessible land warp nahi mila.");
    }

    private void handleStorage(Player player, String[] args) {
        boolean storageEnabled = plugin.getConfig().getBoolean("lands.storage-enabled", true);
        if (!storageEnabled) {
            player.sendMessage("§cLand storage abhi config mein disabled hai.");
            return;
        }

        int storageIndex = 1;
        if (args.length >= 2) {
            try {
                storageIndex = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                player.sendMessage("§cStorage number sahi likho (jaise /lands storage 1).");
                return;
            }
        }

        int maxStorages = landManager.getMaxStorages(player);
        if (storageIndex < 1 || storageIndex > maxStorages) {
            player.sendMessage("§cTumhare rank ke hisaab se sirf §e" + maxStorages + " §cstorage unlocked hai!");
            return;
        }

        LandData land = getTargetLandForAccess(player);
        if (land == null) {
            player.sendMessage("§cTumhare paas koi accessible land nahi hai.");
            return;
        }

        player.openInventory(land.getStorageInventory(storageIndex));
    }

    private void handleDeletePrompt(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cUsage: /lands delete <landname>");
            return;
        }
        LandData land = landManager.getLandByName(args[1]);
        if (land == null) {
            player.sendMessage("§cLand nahi mila.");
            return;
        }
        if (!land.getOwner().equals(player.getUniqueId()) && !player.isOp()) {
            player.sendMessage("§cSirf owner hi land delete kar sakta hai.");
            return;
        }

        pendingDelete.put(player.getUniqueId(), land.getName());
        Inventory gui = Bukkit.createInventory(null, 27, "§8Delete Land: §c" + land.getName());

        ItemStack confirm = new ItemStack(Material.LIME_WOOL);
        ItemMeta cMeta = confirm.getItemMeta();
        if (cMeta != null) {
            cMeta.setDisplayName("§a§lCONFIRM DELETE");
            cMeta.setLore(List.of("§7Click karke land permanent delete karo."));
            confirm.setItemMeta(cMeta);
        }

        ItemStack cancel = new ItemStack(Material.RED_WOOL);
        ItemMeta xMeta = cancel.getItemMeta();
        if (xMeta != null) {
            xMeta.setDisplayName("§c§lCANCEL");
            xMeta.setLore(List.of("§7Click karke delete cancel karo."));
            cancel.setItemMeta(xMeta);
        }

        gui.setItem(11, confirm);
        gui.setItem(15, cancel);
        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        if (!title.startsWith("§8Delete Land: §c")) return;

        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        String landName = pendingDelete.remove(player.getUniqueId());
        player.closeInventory();

        if (clicked.getType() == Material.LIME_WOOL && landName != null) {
            if (landManager.deleteLand(landName)) {
                player.sendMessage("§aLand §e" + landName + " §adelete ho gaya.");
            }
        } else if (clicked.getType() == Material.RED_WOOL) {
            player.sendMessage("§eLand delete cancel kar diya gaya.");
        }
    }

    private LandData getTargetLandForOwner(Player player) {
        LandData here = landManager.getLandAt(player.getLocation());
        if (here != null && here.getOwner().equals(player.getUniqueId())) return here;
        List<LandData> owned = landManager.getLandsOwnedBy(player.getUniqueId());
        return owned.isEmpty() ? null : owned.get(0);
    }

    private LandData getTargetLandForAccess(Player player) {
        LandData here = landManager.getLandAt(player.getLocation());
        if (here != null && here.hasAccess(player.getUniqueId())) return here;
        List<LandData> acc = landManager.getAccessibleLands(player.getUniqueId());
        return acc.isEmpty() ? null : acc.get(0);
    }
                  }
                                          
