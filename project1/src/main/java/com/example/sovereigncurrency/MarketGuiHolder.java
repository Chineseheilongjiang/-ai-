package com.example.sovereigncurrency;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class MarketGuiHolder implements InventoryHolder {
    private final MarketView view;
    private final int page;
    private final String currencyKey;

    public MarketGuiHolder(MarketView view, int page, String currencyKey) {
        this.view = view;
        this.page = page;
        this.currencyKey = currencyKey;
    }

    public MarketView getView() {
        return view;
    }

    public int getPage() {
        return page;
    }

    public String getCurrencyKey() {
        return currencyKey;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}