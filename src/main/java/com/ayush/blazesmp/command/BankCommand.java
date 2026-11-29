package com.ayush.blazesmp.command;

import com.ayush.blazesmp.BLAZESMP;
import com.ayush.blazesmp.manager.LandManager;
import com.ayush.blazesmp.model.LandData;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class BankCommand implements CommandExecutor {

    private final BLAZESMP plugin;
    private final LandManager landManager;

    public BankCommand(BLAZESMP plugin, LandManager landManager) {
        this.plugin = plugin;
        this.landManager = landManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cYe command sirf player use kar sakta hai.");
            return true;
        }

        if (!plugin.getConfig().getBoolean("lands.bank-enabled", true)) {
            player.sendMessage("§cLand bank abhi config mein disabled hai.");
            return true;
        }

        Economy econ = plugin.getEconomy();
        if (econ == null) {
            player.sendMessage("§cVault economy provider available nahi hai.");
            return true;
        }

        if (args.length < 2) {
            player.sendMessage("§cUsage: /bank add <amount> ya /bank take <amount>");
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage("§cSahi number likho.");
            return true;
        }

        if (amount <= 0) {
            player.sendMessage("§cAmount 0 se bada hona chahiye.");
            return true;
        }

        LandData land = landManager.getLandAt(player.getLocation());
        if (land == null || !land.hasAccess(player.getUniqueId())) {
            List<LandData> accessible = landManager.getAccessibleLands(player.getUniqueId());
            land = accessible.isEmpty() ? null : accessible.get(0);
        }

        if (land == null) {
            player.sendMessage("§cTumhare paas koi accessible land nahi hai.");
            return true;
        }

        String action = args[0].toLowerCase(Locale.ROOT);
        if (action.equals("add")) {
            if (!econ.has(player, amount)) {
                player.sendMessage("§cTumhare paas itna balance nahi hai!");
                return true;
            }
            econ.withdrawPlayer(player, amount);
            land.setBankBalance(land.getBankBalance() + amount);
            landManager.saveLands();
            player.sendMessage("§a$" + amount + " land bank (§e" + land.getName() + "§a) mein daal diya gaya! New balance: §e$" + land.getBankBalance());
        } else if (action.equals("take")) {
            if (land.getBankBalance() < amount) {
                player.sendMessage("§cLand bank mein itna balance nahi hai! Available: §e$" + land.getBankBalance());
                return true;
            }
            land.setBankBalance(land.getBankBalance() - amount);
            econ.depositPlayer(player, amount);
            landManager.saveLands();
            player.sendMessage("§a$" + amount + " land bank se nikaal liya gaya! Remaining bank balance: §e$" + land.getBankBalance());
        } else {
            player.sendMessage("§cUsage: /bank add <amount> ya /bank take <amount>");
        }
        return true;
    }
          }
      
