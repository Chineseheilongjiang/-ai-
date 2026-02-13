package com.example.sovereigncurrency;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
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

public class CurrencyCommand implements CommandExecutor, TabCompleter {
    private final SovereignCurrencyPlugin plugin;
    private final BankManager bankManager;
    private final GuiManager guiManager;

    public CurrencyCommand(SovereignCurrencyPlugin plugin, BankManager bankManager, GuiManager guiManager) {
        this.plugin = plugin;
        this.bankManager = bankManager;
        this.guiManager = guiManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(plugin, sender, "该指令仅玩家可用。");
            return true;
        }
        if (args.length == 0) {
            MessageUtil.send(plugin, sender, "用法: /currency <create|bind|mint|burn|issue|deposit|order|price|gui|claim|redeem|withdraw|control|replace|swap>");
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        double max = plugin.getConfig().getDouble("currency.max-amount-per-command", 1000000);
        switch (sub) {
            case "create" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 2) {
                    MessageUtil.send(plugin, sender, "用法: /currency create <名称>");
                    return true;
                }
                OperationResult result = bankManager.createCurrency(player, args[1]);
                MessageUtil.send(plugin, sender, result.getMessage());
            }
            case "bind" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 4) {
                    MessageUtil.send(plugin, sender, "用法: /currency bind <名称> <物品> <比例>");
                    return true;
                }
                Material material = Material.matchMaterial(args[2]);
                if (material == null) {
                    MessageUtil.send(plugin, sender, "无效的物品名称。");
                    return true;
                }
                try {
                    double ratio = AmountUtil.parsePositive(args[3], max);
                    OperationResult result = bankManager.bindCurrency(player, args[1], material, ratio);
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "mint" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency mint <名称> <数量>");
                    return true;
                }
                try {
                    double amount = AmountUtil.parsePositive(args[2], max);
                    OperationResult result = bankManager.mintCurrency(player, args[1], amount);
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "burn" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency burn <名称> <数量>");
                    return true;
                }
                try {
                    double amount = AmountUtil.parsePositive(args[2], max);
                    OperationResult result = bankManager.burnCurrency(player, args[1], amount);
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "issue" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 4) {
                    MessageUtil.send(plugin, sender, "用法: /currency issue <名称> <玩家> <数量>");
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
                if (target.getUniqueId() == null) {
                    MessageUtil.send(plugin, sender, "未找到该玩家。");
                    return true;
                }
                try {
                    double amount = AmountUtil.parsePositive(args[3], max);
                    OperationResult result = bankManager.issueCurrency(player, args[1], target.getUniqueId(), amount);
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "deposit" -> {
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency deposit <名称> <数量>");
                    return true;
                }
                try {
                    double amount = AmountUtil.parsePositive(args[2], max);
                    OperationResult result = bankManager.depositBacking(player, args[1], amount);
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "order" -> {
                if (args.length < 4) {
                    MessageUtil.send(plugin, sender, "用法: /currency order <名称> <数量> <价格>");
                    return true;
                }
                try {
                    double amount = AmountUtil.parsePositive(args[2], max);
                    double price = AmountUtil.parsePositive(args[3], max);
                    OperationResult result = bankManager.createOrder(player, args[1], amount, price);
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "price" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency price <名称> <价格>");
                    return true;
                }
                try {
                    double price = AmountUtil.parsePositive(args[2], max);
                    OperationResult result = bankManager.setOfficialPrice(player, args[1], price);
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "gui" -> {
                guiManager.openMarketHome(player);
            }
            case "claim" -> {
                OperationResult result = bankManager.claimPendingItems(player);
                MessageUtil.send(plugin, sender, result.getMessage());
            }
            case "redeem" -> {
                if (args.length < 2) {
                    MessageUtil.send(plugin, sender, "用法: /currency redeem <名称>");
                    return true;
                }
                OperationResult result = bankManager.redeemCurrencyItem(player, args[1], plugin.getCurrencyKey());
                MessageUtil.send(plugin, sender, result.getMessage());
                guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
            }
            case "withdraw" -> {
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency withdraw <名称> <数量> [currency|backing]");
                    return true;
                }
                try {
                    double amount = AmountUtil.parsePositive(args[2], max);
                    String type = args.length >= 4 ? args[3].toLowerCase(Locale.ROOT) : "currency";
                    OperationResult result;
                    if (type.equals("currency") || type.equals("token") || type.equals("货币")) {
                        result = bankManager.withdrawCurrencyItem(player, args[1], amount, plugin.getCurrencyKey());
                    } else if (type.equals("backing") || type.equals("equivalent") || type.equals("等价物")) {
                        result = bankManager.exchangeToBacking(player, args[1], amount);
                    } else {
                        MessageUtil.send(plugin, sender, "无效类型，请使用 货币 或 等价物（或 currency/backing）。");
                        return true;
                    }
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
            }
            case "control" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency control <名称> <5m|30m|1h|2h|off>");
                    return true;
                }
                String duration = args[2].toLowerCase(Locale.ROOT);
                OperationResult result;
                switch (duration) {
                    case "5m", "5min", "5分钟" -> result = bankManager.setFxControl(args[1], 5 * 60 * 1000L);
                    case "30m", "30min", "30分钟" -> result = bankManager.setFxControl(args[1], 30 * 60 * 1000L);
                    case "1h", "1小时" -> result = bankManager.setFxControl(args[1], 60 * 60 * 1000L);
                    case "2h", "2小时" -> result = bankManager.setFxControl(args[1], 2 * 60 * 60 * 1000L);
                    case "off", "取消" -> result = bankManager.clearFxControl(args[1]);
                    default -> {
                        MessageUtil.send(plugin, sender, "无效时间，请使用 5m/30m/1h/2h/off。");
                        return true;
                    }
                }
                MessageUtil.send(plugin, sender, result.getMessage());
                guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
            }
            case "replace" -> {
                if (!requireLeader(player)) {
                    return true;
                }
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency replace <旧币> <新币> [比例]");
                    return true;
                }
                double rate = 1.0;
                if (args.length >= 4) {
                    try {
                        rate = AmountUtil.parsePositive(args[3], max);
                    } catch (IllegalArgumentException ex) {
                        MessageUtil.send(plugin, sender, ex.getMessage());
                        return true;
                    }
                }
                OperationResult result = bankManager.replaceCurrency(player, args[1], args[2], rate);
                MessageUtil.send(plugin, sender, result.getMessage());
                guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[2]));
            }
            case "swap" -> {
                if (args.length < 3) {
                    MessageUtil.send(plugin, sender, "用法: /currency swap <旧币> <数量>");
                    return true;
                }
                try {
                    double amount = AmountUtil.parsePositive(args[2], max);
                    OperationResult result = bankManager.exchangeOldToNew(player, args[1], amount, plugin.getCurrencyKey());
                    MessageUtil.send(plugin, sender, result.getMessage());
                    guiManager.refreshOpenCurrencyGuis(bankManager.getCurrencyKey(args[1]));
                } catch (IllegalArgumentException ex) {
                    MessageUtil.send(plugin, sender, ex.getMessage());
                }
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
            return prefixMatches(args[0], Arrays.asList("create", "bind", "mint", "burn", "issue", "deposit", "order", "price", "gui", "claim", "redeem", "withdraw", "control", "replace", "swap"));
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("withdraw")) {
            return prefixMatches(args[3], Arrays.asList("currency", "backing", "货币", "等价物"));
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("control")) {
            return prefixMatches(args[2], Arrays.asList("5m", "30m", "1h", "2h", "off"));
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
