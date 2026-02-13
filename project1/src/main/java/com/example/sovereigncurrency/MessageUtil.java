package com.example.sovereigncurrency;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class MessageUtil {
    private MessageUtil() {
    }

    public static void send(JavaPlugin plugin, CommandSender sender, String message) {
        String prefix = plugin.getConfig().getString("messages.prefix", "[主权货币] ");
        sender.sendMessage(prefix + message);
    }
}
