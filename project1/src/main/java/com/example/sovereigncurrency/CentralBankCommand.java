package com.example.sovereigncurrency;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CentralBankCommand implements CommandExecutor, TabCompleter {
    private final SovereignCurrencyPlugin plugin;
    private final BankManager bankManager;

    public CentralBankCommand(SovereignCurrencyPlugin plugin, BankManager bankManager) {
        this.plugin = plugin;
        this.bankManager = bankManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(plugin, sender, "该指令仅玩家可用。");
            return true;
        }
        if (args.length == 0) {
            MessageUtil.send(plugin, sender, "用法: /centralbank <create|points|info>");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "create" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                String currencyName = args.length >= 2 ? args[1] : null;
                OperationResult result = bankManager.createBank(player, currencyName);
                MessageUtil.send(plugin, sender, result.getMessage());
            }
            case "points" -> {
                BankData bank = bankManager.getPlayerBank(player);
                if (bank == null) {
                    MessageUtil.send(plugin, sender, "你的国家还没有中央银行。");
                    return true;
                }
                MessageUtil.send(plugin, sender, "央行点数: " + bank.getPoints());
            }
            case "info" -> {
                BankData bank = bankManager.getPlayerBank(player);
                if (bank == null) {
                    MessageUtil.send(plugin, sender, "你的国家还没有中央银行。");
                    return true;
                }
                MessageUtil.send(plugin, sender, "国家: " + bank.getNationName() + " 点数: " + bank.getPoints());
                if (bank.getCurrencies().isEmpty()) {
                    MessageUtil.send(plugin, sender, "尚未创建任何货币。");
                    return true;
                }
                StringBuilder builder = new StringBuilder("货币列表: ");
                for (CurrencyData currency : bank.getCurrencies().values()) {
                    builder.append(currency.getName()).append(" ");
                }
                MessageUtil.send(plugin, sender, builder.toString().trim());
            }
            default -> MessageUtil.send(plugin, sender, "未知子命令。");
        }
        return true;
    }

    private boolean requireLeader(Player player) {
        if (bankManager.isAdmin(player)) {
            return true;
        }
        if (!TownyUtil.isLeaderOrAssistant(player)) {
            MessageUtil.send(plugin, player, "你必须是国家领袖或助理。");
            return false;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return prefixMatches(args[0], Arrays.asList("create", "points", "info"));
        }
        return Collections.emptyList();
    }

    private List<String> prefixMatches(String input, List<String> options) {
        if (input == null || input.isEmpty()) {
            return options;
        }
        List<String> matches = new ArrayList<>();
        String lower = input.toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.startsWith(lower)) {
                matches.add(option);
            }
        }
        return matches;
    }
}
