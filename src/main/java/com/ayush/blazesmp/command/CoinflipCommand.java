package com.ayush.blazesmp.command;

import com.ayush.blazesmp.BLAZESMP;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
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
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CoinflipCommand implements CommandExecutor, Listener {

    private static final String MAIN_GUI_TITLE = "§8Coinflip Lobby";
    private static final String MATCH_GUI_PREFIX = "§8Coinflip vs §e";

    private final BLAZELANDS plugin;
    private final Map<UUID, Double> activeBets = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public CoinflipCommand(BLAZELANDS plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cYe command sirf player use kar sakta hai.");
            return true;
        }

        Economy econ = plugin.getEconomy();
        if (econ == null) {
            player.sendMessage("§cVault economy provider available nahi hai.");
            return true;
        }

        if (args.length == 0) {
            openLobbyGui(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("add")) {
            if (args.length < 2) {
                player.sendMessage("§cUsage: /coinflip add <amount>");
                return true;
            }
            if (activeBets.containsKey(player.getUniqueId())) {
                player.sendMessage("§cTumhara coinflip pehle se active hai! Pehle /cf refund karo.");
                return true;
            }
            double amount;
            try {
                amount = Double.parseDouble(args[1]);
            } catch (NumberFormatException e) {
                player.sendMessage("§cSahi amount likho.");
                return true;
            }
            if (amount <= 0) {
                player.sendMessage("§cBet 0 se bada hona chahiye.");
                return true;
            }
            if (!econ.has(player, amount)) {
                player.sendMessage("§cTumhare paas itna balance nahi hai!");
                return true;
            }
            econ.withdrawPlayer(player, amount);
            activeBets.put(player.getUniqueId(), amount);
            player.sendMessage("§a$" + amount + " ka coinflip lag gaya! Ab §e/cf §ase list dekho.");
            return true;
        }

        if (sub.equals("refund")) {
            Double bet = activeBets.remove(player.getUniqueId());
            if (bet == null) {
                player.sendMessage("§cTumhara koi active coinflip nahi hai.");
                return true;
            }
            econ.depositPlayer(player, bet);
            player.sendMessage("§aTumhara $" + bet + " coinflip refund ho gaya!");
            return true;
        }

        openLobbyGui(player);
        return true;
    }

    private void openLobbyGui(Player viewer) {
        Inventory gui = Bukkit.createInventory(null, 54, MAIN_GUI_TITLE);
        int slot = 0;

        for (Map.Entry<UUID, Double> entry : activeBets.entrySet()) {
            if (slot >= 54) break;
            if (entry.getKey().equals(viewer.getUniqueId())) continue;

            OfflinePlayer creator = Bukkit.getOfflinePlayer(entry.getKey());
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(creator);
                String name = creator.getName() != null ? creator.getName() : "Player";
                meta.setDisplayName("§e" + name);
                meta.setLore(List.of(
                        "§7Bet: §a$" + entry.getValue(),
                        "§eClick karke Accept/Decline option kholo"
                ));
                head.setItemMeta(meta);
            }
            gui.setItem(slot++, head);
        }

        viewer.openInventory(gui);
    }

    private void openMatchPrompt(Player challenger, UUID hostId, double bet) {
        OfflinePlayer host = Bukkit.getOfflinePlayer(hostId);
        String hostName = host.getName() != null ? host.getName() : "Player";

        Inventory gui = Bukkit.createInventory(null, 27, MATCH_GUI_PREFIX + hostName);

        ItemStack info = new ItemStack(Material.PAPER);
        ItemMeta iMeta = info.getItemMeta();
        if (iMeta != null) {
            iMeta.setDisplayName("§6Playername: §e" + hostName);
            iMeta.setLore(List.of("§7Bet: §a$" + bet, "§7Win Chance: §e50%"));
            info.setItemMeta(iMeta);
        }

        ItemStack accept = new ItemStack(Material.LIME_WOOL);
        ItemMeta aMeta = accept.getItemMeta();
        if (aMeta != null) {
            aMeta.setDisplayName("§a§lAccept");
            accept.setItemMeta(aMeta);
        }

        ItemStack decline = new ItemStack(Material.RED_WOOL);
        ItemMeta dMeta = decline.getItemMeta();
        if (dMeta != null) {
            dMeta.setDisplayName("§c§lDecline");
            decline.setItemMeta(dMeta);
        }

        gui.setItem(11, accept);
        gui.setItem(13, info);
        gui.setItem(15, decline);
        challenger.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();

        if (title.equals(MAIN_GUI_TITLE)) {
            event.setCancelled(true);
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType() != Material.PLAYER_HEAD) return;
            SkullMeta meta = (SkullMeta) clicked.getItemMeta();
            if (meta == null || meta.getOwningPlayer() == null) return;

            UUID hostId = meta.getOwningPlayer().getUniqueId();
            Double bet = activeBets.get(hostId);
            if (bet == null) {
                player.sendMessage("§cYe coinflip ab available nahi hai.");
                player.closeInventory();
                return;
            }
            openMatchPrompt(player, hostId, bet);
            return;
        }

        if (title.startsWith(MATCH_GUI_PREFIX)) {
            event.setCancelled(true);
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.getType() == Material.AIR) return;

            String hostName = title.substring(MATCH_GUI_PREFIX.length()).trim();
            player.closeInventory();

            if (clicked.getType() == Material.RED_WOOL) {
                player.sendMessage("§cCoinflip decline kar diya gaya.");
                return;
            }

            if (clicked.getType() == Material.LIME_WOOL) {
                OfflinePlayer host = Bukkit.getOfflinePlayer(hostName);
                Double bet = activeBets.remove(host.getUniqueId());
                if (bet == null) {
                    player.sendMessage("§cYe coinflip pehle hi khatam ya refund ho chuka hai.");
                    return;
                }

                Economy econ = plugin.getEconomy();
                if (!econ.has(player, bet)) {
                    activeBets.put(host.getUniqueId(), bet);
                    player.sendMessage("§cTumhare paas $" + bet + " match karne ke liye paise nahi hain!");
                    return;
                }

                econ.withdrawPlayer(player, bet);
                double totalPot = bet * 2.0;

                boolean hostWins = random.nextBoolean(); // 50/50 chance
                OfflinePlayer winner = hostWins ? host : player;
                OfflinePlayer loser = hostWins ? player : host;

                econ.depositPlayer(winner, totalPot);

                String winName = winner.getName() != null ? winner.getName() : "Player";
                String loseName = loser.getName() != null ? loser.getName() : "Player";

                Bukkit.broadcastMessage("§6§l" + winName + " has won the coinflip");
                Bukkit.broadcastMessage("§eBet: §a$" + bet);
                Bukkit.broadcastMessage("§eWinner: §a" + winName);
                Bukkit.broadcastMessage("§eLoser: §c" + loseName);
                Bukkit.broadcastMessage("§eMoney won: §a$" + totalPot);
            }
        }
    }
          }
          
