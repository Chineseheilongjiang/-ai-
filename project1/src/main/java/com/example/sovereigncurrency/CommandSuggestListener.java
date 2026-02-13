package com.example.sovereigncurrency;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.TabCompleteEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CommandSuggestListener implements Listener {
    private static final List<String> ROOT_COMMANDS = Arrays.asList(
        "centralbank", "currency", "pay", "money", "scgui", "scadmin"
    );

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTabComplete(TabCompleteEvent event) {
        String buffer = event.getBuffer();
        if (buffer == null || !buffer.startsWith("/")) {
            return;
        }
        String content = buffer.substring(1);
        if (content.isEmpty()) {
            return;
        }
        boolean endsWithSpace = content.endsWith(" ");
        String[] parts = content.split("\\s+");
        if (endsWithSpace) {
            parts = Arrays.copyOf(parts, parts.length + 1);
            parts[parts.length - 1] = "";
        }
        if (parts.length == 0) {
            return;
        }
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        if (!ROOT_COMMANDS.contains(cmd)) {
            return;
        }
        List<String> completions = suggest(cmd, parts);
        if (!completions.isEmpty()) {
            event.setCompletions(completions);
        }
    }

    private List<String> suggest(String cmd, String[] parts) {
        if (parts.length == 1) {
            return prefixMatches(parts[0], ROOT_COMMANDS);
        }
        if (cmd.equals("centralbank")) {
            if (parts.length == 2) {
                return prefixMatches(parts[1], Arrays.asList("create", "points", "info"));
            }
        }
        if (cmd.equals("currency")) {
            if (parts.length == 2) {
                return prefixMatches(parts[1], Arrays.asList("create", "bind", "mint", "burn", "issue", "deposit", "order", "price", "gui", "claim", "redeem", "withdraw", "control", "replace", "swap"));
            }
            if (parts.length == 4 && parts[1].equalsIgnoreCase("withdraw")) {
                return prefixMatches(parts[3], Arrays.asList("currency", "backing", "货币", "等价物"));
            }
            if (parts.length == 3 && parts[1].equalsIgnoreCase("control")) {
                return prefixMatches(parts[2], Arrays.asList("5m", "30m", "1h", "2h", "off"));
            }
        }
        if (cmd.equals("scadmin")) {
            if (parts.length == 2) {
                return prefixMatches(parts[1], Arrays.asList("createbank", "createcurrency", "points", "help"));
            }
            if (parts.length == 3 && parts[1].equalsIgnoreCase("points")) {
                return prefixMatches(parts[2], Arrays.asList("get", "set", "add"));
            }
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
