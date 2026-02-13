package com.example.sovereigncurrency;

import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class SovereignCurrencyPlugin extends JavaPlugin {
    private BankManager bankManager;
    private GuiManager guiManager;
    private NamespacedKey currencyKey;
    private NamespacedKey orderKey;
    private NamespacedKey actionKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        currencyKey = new NamespacedKey(this, "currency-name");
        orderKey = new NamespacedKey(this, "order-id");
        actionKey = new NamespacedKey(this, "gui-action");

        bankManager = new BankManager(this);
        bankManager.load();

        guiManager = new GuiManager(this, bankManager, currencyKey, orderKey, actionKey);

        registerCommands();
        registerListeners();

        bankManager.startPointGrowthTask();
        bankManager.startAutoSaveTask();
    }

    @Override
    public void onDisable() {
        if (bankManager != null) {
            bankManager.save();
        }
    }

    private void registerCommands() {
        registerExecutor("centralbank", new CentralBankCommand(this, bankManager));
        registerExecutor("currency", new CurrencyCommand(this, bankManager, guiManager));
        registerExecutor("pay", new PayCommand(this, bankManager));
        registerExecutor("money", new MoneyCommand(this, bankManager));
        registerExecutor("scadmin", new AdminCommand(this, bankManager));
        registerExecutor("scgui", new GuiCommand(this, bankManager, guiManager));
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new GuiListener(guiManager), this);
        getServer().getPluginManager().registerEvents(new ChatListener(guiManager), this);
        getServer().getPluginManager().registerEvents(new CommandSuggestListener(), this);
    }

    private void registerExecutor(String commandName, Object executor) {
        PluginCommand command = getCommand(commandName);
        if (command == null) {
            getLogger().warning("plugin.yml 缺少命令配置: " + commandName);
            return;
        }
        if (executor instanceof org.bukkit.command.CommandExecutor commandExecutor) {
            command.setExecutor(commandExecutor);
        }
        if (executor instanceof org.bukkit.command.TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }

    public NamespacedKey getCurrencyKey() {
        return currencyKey;
    }

    public NamespacedKey getOrderKey() {
        return orderKey;
    }

    public NamespacedKey getActionKey() {
        return actionKey;
    }
}
