package com.example.sovereigncurrency;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class GuiCommand implements CommandExecutor, TabCompleter {
    private final SovereignCurrencyPlugin plugin;
    private final BankManager bankManager;
    private final GuiManager guiManager;

    public GuiCommand(SovereignCurrencyPlugin plugin, BankManager bankManager, GuiManager guiManager) {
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
        if (args.length < 1) {
            MessageUtil.send(plugin, sender, "用法: /scgui <货币名>");
            return true;
        }
        guiManager.openCurrencyGui(player, args[0]);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player)) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            BankData bank = bankManager.getPlayerBank(player);
            if (bank == null || bank.getCurrencies().isEmpty()) {
                return Collections.emptyList();
            }
            String input = args[0] == null ? "" : args[0].toLowerCase(Locale.ROOT);
            List<String> matches = new ArrayList<>();
            for (CurrencyData currency : bank.getCurrencies().values()) {
                String name = currency.getName();
                if (name.toLowerCase(Locale.ROOT).startsWith(input)) {
                    matches.add(name);
                }
            }
            return matches;
        }
        return Collections.emptyList();
    }
}