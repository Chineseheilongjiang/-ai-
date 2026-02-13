package com.example.sovereigncurrency;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PayCommand implements CommandExecutor {
    private final SovereignCurrencyPlugin plugin;
    private final BankManager bankManager;

    public PayCommand(SovereignCurrencyPlugin plugin, BankManager bankManager) {
        this.plugin = plugin;
        this.bankManager = bankManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(plugin, sender, "该指令仅玩家可用。");
            return true;
        }
        if (args.length < 3) {
            MessageUtil.send(plugin, sender, "用法: /pay <货币> <玩家> <数量>");
            return true;
        }
        double max = plugin.getConfig().getDouble("currency.max-amount-per-command", 1000000);
        try {
            double amount = AmountUtil.parsePositive(args[2], max);
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            if (target.getUniqueId() == null) {
                MessageUtil.send(plugin, sender, "未找到该玩家。");
                return true;
            }
            OperationResult result = bankManager.pay(player, target.getUniqueId(), args[0], amount);
            MessageUtil.send(plugin, sender, result.getMessage());
            if (result.isSuccess() && target.isOnline() && target.getPlayer() != null) {
                MessageUtil.send(plugin, target.getPlayer(), "你收到了来自 " + player.getName() + " 的 " + AmountUtil.format(amount) + " " + bankManager.getCurrencyDisplayName(bankManager.getCurrencyKey(args[0])) + "。");
            }
        } catch (IllegalArgumentException ex) {
            MessageUtil.send(plugin, sender, ex.getMessage());
        }
        return true;
    }
}
