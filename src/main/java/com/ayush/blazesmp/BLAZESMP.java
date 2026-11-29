package com.ayush.blazesmp;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class BLAZESMP extends JavaPlugin {

    private static BLAZESMP instance;
    private Economy economy;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().warning("Vault Economy provider (EssentialsX/Vault) nahi mila!");
        }

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            getLogger().info("PlaceholderAPI hook detected!");
        }

        getLogger().info("BLAZESMP enabled on Paper 26.1.2!");
    }

    @Override
    public void onDisable() {
        getLogger().info("BLAZESMP disabled cleanly.");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public static BLAZESMP getInstance() {
        return instance;
    }

    public Economy getEconomy() {
        return economy;
    }
          }
