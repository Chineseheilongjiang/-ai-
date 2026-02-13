package com.example.sovereigncurrency;

import org.bukkit.Material;

public class CurrencyData {
    private final String name;
    private Material backingMaterial;
    private double backingRatio;
    private double officialPrice;
    private double lastTradePrice;
    private long reserveItems;
    private int itemModelData;
    private boolean deprecated;
    private String replacementKey;
    private double replacementRate;

    public CurrencyData(String name) {
        this.name = name;
        this.backingRatio = 1.0;
        this.officialPrice = 0.0;
        this.lastTradePrice = 0.0;
        this.reserveItems = 0L;
        this.itemModelData = 0;
        this.deprecated = false;
        this.replacementKey = null;
        this.replacementRate = 1.0;
    }

    public String getName() {
        return name;
    }

    public Material getBackingMaterial() {
        return backingMaterial;
    }

    public void setBackingMaterial(Material backingMaterial) {
        this.backingMaterial = backingMaterial;
    }

    public double getBackingRatio() {
        return backingRatio;
    }

    public void setBackingRatio(double backingRatio) {
        this.backingRatio = backingRatio;
    }

    public double getOfficialPrice() {
        return officialPrice;
    }

    public void setOfficialPrice(double officialPrice) {
        this.officialPrice = officialPrice;
    }

    public double getLastTradePrice() {
        return lastTradePrice;
    }

    public void setLastTradePrice(double lastTradePrice) {
        this.lastTradePrice = lastTradePrice;
    }

    public long getReserveItems() {
        return reserveItems;
    }

    public void addReserveItems(long amount) {
        this.reserveItems += amount;
    }

    public void setReserveItems(long reserveItems) {
        this.reserveItems = reserveItems;
    }

    public int getItemModelData() {
        return itemModelData;
    }

    public void setItemModelData(int itemModelData) {
        this.itemModelData = itemModelData;
    }

    public boolean isDeprecated() {
        return deprecated;
    }

    public void setDeprecated(boolean deprecated) {
        this.deprecated = deprecated;
    }

    public String getReplacementKey() {
        return replacementKey;
    }

    public void setReplacementKey(String replacementKey) {
        this.replacementKey = replacementKey;
    }

    public double getReplacementRate() {
        return replacementRate;
    }

    public void setReplacementRate(double replacementRate) {
        this.replacementRate = replacementRate;
    }
}
