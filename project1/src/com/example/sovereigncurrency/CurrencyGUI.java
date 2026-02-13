package com.example.sovereigncurrency;

import com.palmergames.bukkit.towny.objects.Town;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class CurrencyGUI {
    public static Inventory getCurrencyGUI(Town town, CurrencyManager currencyManager) {
        Inventory inv = Bukkit.createInventory(null, 9, "Currency Information");

        Currency currency = currencyManager.getCurrency(town);
        if (currency != null) {
            ItemStack currencyItem = new ItemStack(Material.GOLD_INGOT); // 你可以使用其他物品
            ItemMeta meta = currencyItem.getItemMeta();
            meta.setDisplayName(currency.getName() + " - " + currency.getExchangeRate() + " per unit");
            currencyItem.setItemMeta(meta);

            inv.addItem(currencyItem);
        }

        return inv;
    }
}
