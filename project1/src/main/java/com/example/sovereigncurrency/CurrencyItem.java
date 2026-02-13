package com.example.sovereigncurrency;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class CurrencyItem {
    private CurrencyItem() {
    }

    public static ItemStack createCurrencyItem(org.bukkit.Material material, int amount, NamespacedKey key, String currencyKey, String displayName, int modelData, java.util.List<String> lore) {
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        if (displayName != null) {
            meta.setDisplayName(displayName);
        }
        if (lore != null && !lore.isEmpty()) {
            meta.setLore(lore);
        }
        if (modelData > 0) {
            meta.setCustomModelData(modelData);
        }
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, currencyKey);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isCurrencyItem(ItemStack item, NamespacedKey key, org.bukkit.Material expectedMaterial, boolean strictMaterial) {
        if (item == null) {
            return false;
        }
        if (strictMaterial && expectedMaterial != null && item.getType() != expectedMaterial) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.has(key, PersistentDataType.STRING);
    }

    public static String getCurrencyKey(ItemStack item, NamespacedKey key, org.bukkit.Material expectedMaterial, boolean strictMaterial) {
        if (!isCurrencyItem(item, key, expectedMaterial, strictMaterial)) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    public static int consumeCurrencyItem(org.bukkit.inventory.Inventory inventory, NamespacedKey key, String currencyKey, org.bukkit.Material expectedMaterial, boolean strictMaterial) {
        int redeemed = 0;
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null) {
                continue;
            }
            if (!isCurrencyItem(item, key, expectedMaterial, strictMaterial)) {
                continue;
            }
            String storedKey = getCurrencyKey(item, key, expectedMaterial, strictMaterial);
            if (storedKey == null || !storedKey.equalsIgnoreCase(currencyKey)) {
                continue;
            }
            redeemed += item.getAmount();
            inventory.setItem(i, null);
        }
        return redeemed;
    }

    public static int countCurrencyItems(org.bukkit.inventory.Inventory inventory, NamespacedKey key, String currencyKey, org.bukkit.Material expectedMaterial, boolean strictMaterial) {
        int count = 0;
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null) {
                continue;
            }
            if (!isCurrencyItem(item, key, expectedMaterial, strictMaterial)) {
                continue;
            }
            String storedKey = getCurrencyKey(item, key, expectedMaterial, strictMaterial);
            if (storedKey == null || !storedKey.equalsIgnoreCase(currencyKey)) {
                continue;
            }
            count += item.getAmount();
        }
        return count;
    }

    public static int consumeCurrencyItems(org.bukkit.inventory.Inventory inventory, NamespacedKey key, String currencyKey, org.bukkit.Material expectedMaterial, boolean strictMaterial, int amount) {
        if (amount <= 0) {
            return 0;
        }
        int remaining = amount;
        int removed = 0;
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null) {
                continue;
            }
            if (!isCurrencyItem(item, key, expectedMaterial, strictMaterial)) {
                continue;
            }
            String storedKey = getCurrencyKey(item, key, expectedMaterial, strictMaterial);
            if (storedKey == null || !storedKey.equalsIgnoreCase(currencyKey)) {
                continue;
            }
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            if (item.getAmount() <= 0) {
                inventory.setItem(i, null);
            }
            remaining -= take;
            removed += take;
            if (remaining <= 0) {
                break;
            }
        }
        return removed;
    }
}
