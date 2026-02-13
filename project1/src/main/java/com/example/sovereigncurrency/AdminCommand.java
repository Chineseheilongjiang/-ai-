package com.example.sovereigncurrency;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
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

public class AdminCommand implements CommandExecutor, TabCompleter {
    private final SovereignCurrencyPlugin plugin;
    private final BankManager bankManager;

    public AdminCommand(SovereignCurrencyPlugin plugin, BankManager bankManager) {
        this.plugin = plugin;
        this.bankManager = bankManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!isAdmin(sender)) {
            MessageUtil.send(plugin, sender, "权限不足，仅 OP/管理员可用。");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "createbank" -> handleCreateBank(sender, args);
            case "createcurrency" -> handleCreateCurrency(sender, args);
            case "points" -> handlePoints(sender, args);
            default -> {
                MessageUtil.send(plugin, sender, "未知子命令。请输入 /scadmin help 查看用法。");
            }
        }
        return true;
    }

    private void handleCreateBank(CommandSender sender, String[] args) {
        if (args.length < 2) {
            MessageUtil.send(plugin, sender, "用法: /scadmin createbank <国家名> [货币名]");
            return;
        }
        String nationName = args[1];
        if (!ensureNationExists(sender, nationName)) {
            return;
        }
        String currencyName = args.length >= 3 ? args[2] : null;
        OperationResult result = bankManager.adminCreateBank(nationName, currencyName);
        MessageUtil.send(plugin, sender, result.getMessage());
    }

    private void handleCreateCurrency(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(plugin, sender, "用法: /scadmin createcurrency <国家名> <货币名>");
            return;
        }
        String nationName = args[1];
        if (!ensureNationExists(sender, nationName)) {
            return;
        }
        String currencyName = args[2];
        OperationResult result = bankManager.adminCreateCurrency(nationName, currencyName);
        MessageUtil.send(plugin, sender, result.getMessage());
    }

    private void handlePoints(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(plugin, sender, "用法: /scadmin points <get|set|add> <国家名> [数值]");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        String nationName = args[2];
        if (!ensureNationExists(sender, nationName)) {
            return;
        }
        switch (action) {
            case "get" -> {
                BankData bank = bankManager.getBank(nationName);
                if (bank == null) {
                    MessageUtil.send(plugin, sender, "该国家没有中央银行。");
                    return;
                }
                MessageUtil.send(plugin, sender, nationName + " 的央行点数: " + bank.getPoints());
            }
            case "set", "add" -> {
                if (args.length < 4) {
                    MessageUtil.send(plugin, sender, "用法: /scadmin points " + action + " <国家名> <数值>");
                    return;
                }
                int value;
                try {
                    value = Integer.parseInt(args[3]);
                } catch (NumberFormatException ex) {
                    MessageUtil.send(plugin, sender, "点数必须为整数。");
                    return;
                }
                OperationResult result = action.equals("set")
                    ? bankManager.adminSetBankPoints(nationName, value)
                    : bankManager.adminAddBankPoints(nationName, value);
                MessageUtil.send(plugin, sender, result.getMessage());
            }
            default -> MessageUtil.send(plugin, sender, "未知 points 子命令。");
        }
    }

    private boolean ensureNationExists(CommandSender sender, String nationName) {
        Nation nation = TownyAPI.getInstance().getNation(nationName);
        if (nation == null) {
            MessageUtil.send(plugin, sender, "未找到该国家: " + nationName);
            return false;
        }
        return true;
    }

    private boolean isAdmin(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        return player.hasPermission("sovereigncurrency.admin");
    }

    private void sendHelp(CommandSender sender) {
        MessageUtil.send(plugin, sender, "管理员指令列表:");
        MessageUtil.send(plugin, sender, "/scadmin createbank <国家名> [货币名]  - 创建中央银行");
        MessageUtil.send(plugin, sender, "/scadmin createcurrency <国家名> <货币名> - 直接创建货币");
        MessageUtil.send(plugin, sender, "/scadmin points get <国家名>       - 查看点数");
        MessageUtil.send(plugin, sender, "/scadmin points set <国家名> <数值> - 设置点数");
        MessageUtil.send(plugin, sender, "/scadmin points add <国家名> <数值> - 增加点数");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return prefixMatches(args[0], Arrays.asList("createbank", "createcurrency", "points", "help"));
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("points")) {
            return prefixMatches(args[1], Arrays.asList("get", "set", "add"));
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