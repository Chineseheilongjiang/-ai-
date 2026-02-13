package com.example.sovereigncurrency;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class CurrencyGuiHolder implements InventoryHolder {
    private final String currencyKey;

    public CurrencyGuiHolder(String currencyKey) {
        this.currencyKey = currencyKey;
    }

    public String getCurrencyKey() {
        return currencyKey;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
