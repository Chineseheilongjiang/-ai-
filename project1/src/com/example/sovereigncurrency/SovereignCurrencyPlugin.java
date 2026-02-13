package com.example.sovereigncurrency;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.objects.Town;
import org.bukkit.plugin.java.JavaPlugin;

public class SovereignCurrencyPlugin extends JavaPlugin {
    private CurrencyManager currencyManager;

    @Override
    public void onEnable() {
        this.currencyManager = new CurrencyManager();
        getServer().getPluginManager().registerEvents(new CurrencyListener(this), this);
        getCommand("currency").setExecutor(new CurrencyCommand(this));
    }

    public CurrencyManager getCurrencyManager() {
        return currencyManager;
    }

    public Town getPlayerTown(String playerName) {
        return TownyAPI.getInstance().getResident(playerName).getTown();
    }
}
