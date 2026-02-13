package com.example.sovereigncurrency;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public class MoneyCommand implements CommandExecutor {
    private final SovereignCurrencyPlugin plugin;
    private final BankManager bankManager;

    public MoneyCommand(SovereignCurrencyPlugin plugin, BankManager bankManager) {
        this.plugin = plugin;
        this.bankManager = bankManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(plugin, sender, "该指令仅玩家可用。");
            return true;
        }
        Map<String, Double> balances = bankManager.getBalances(player.getUniqueId());
        if (balances.isEmpty()) {
            MessageUtil.send(plugin, sender, "你目前没有任何货币余额。");
            return true;
        }
        MessageUtil.send(plugin, sender, "你的货币余额:");
        for (Map.Entry<String, Double> entry : balances.entrySet()) {
            if (entry.getValue() <= 0) {
                continue;
            }
            String display = bankManager.getCurrencyDisplayName(entry.getKey());
            MessageUtil.send(plugin, sender, "- " + display + ": " + AmountUtil.format(entry.getValue()));
        }
        return true;
    }
}
