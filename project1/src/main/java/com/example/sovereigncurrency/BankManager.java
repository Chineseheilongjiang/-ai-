
package com.example.sovereigncurrency;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.object.Nation;
import com.palmergames.bukkit.towny.object.Town;
import com.palmergames.bukkit.towny.object.TownBlock;
import com.palmergames.bukkit.towny.object.TownBlockType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class BankManager {
    private final SovereignCurrencyPlugin plugin;
    private final Map<String, BankData> banks = new HashMap<>();
    private final Map<String, String> currencyIndex = new HashMap<>();
    private final Map<Long, OrderData> ordersById = new HashMap<>();
    private final Map<UUID, Map<String, Double>> balances = new HashMap<>();
    private final Map<UUID, Map<Material, Integer>> pendingItems = new HashMap<>();
    private final Map<String, Long> fxControls = new HashMap<>();
    private long nextOrderId = 1L;
    private int nextItemModelData = 0;
    private final File dataFile;

    public BankManager(SovereignCurrencyPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "data.yml");
    }

    public Material getCurrencyItemMaterial() {
        String materialName = plugin.getConfig().getString("currency.item-material", "AMETHYST_SHARD");
        Material material = Material.matchMaterial(materialName);
        return material == null ? Material.AMETHYST_SHARD : material;
    }

    private boolean isStrictItemMaterial() {
        return plugin.getConfig().getBoolean("currency.item-strict-material", true);
    }

    private int allocateItemModelData() {
        if (nextItemModelData <= 0) {
            int startModelData = plugin.getConfig().getInt("currency.item-custom-model-start", 1000);
            nextItemModelData = Math.max(1, startModelData);
        }
        return nextItemModelData++;
    }

    public void load() {
        banks.clear();
        currencyIndex.clear();
        ordersById.clear();
        balances.clear();
        pendingItems.clear();
        fxControls.clear();

        if (!dataFile.exists()) {
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
        nextOrderId = Math.max(1L, config.getLong("next-order-id", 1L));
        int startModelData = plugin.getConfig().getInt("currency.item-custom-model-start", 1000);
        nextItemModelData = Math.max(startModelData, config.getInt("next-item-model-data", startModelData));

        ConfigurationSection banksSection = config.getConfigurationSection("banks");
        if (banksSection != null) {
            for (String nationName : banksSection.getKeys(false)) {
                ConfigurationSection bankSection = banksSection.getConfigurationSection(nationName);
                if (bankSection == null) {
                    continue;
                }
                BankData bank = new BankData(nationName);
                bank.setPoints(bankSection.getInt("points", 0));

                ConfigurationSection currenciesSection = bankSection.getConfigurationSection("currencies");
                if (currenciesSection != null) {
                    for (String currencyName : currenciesSection.getKeys(false)) {
                        ConfigurationSection currencySection = currenciesSection.getConfigurationSection(currencyName);
                        if (currencySection == null) {
                            continue;
                        }
                        CurrencyData currency = new CurrencyData(currencyName);
                        String backingName = currencySection.getString("backing-material");
                        if (backingName != null) {
                            currency.setBackingMaterial(Material.matchMaterial(backingName));
                        }
                        currency.setBackingRatio(currencySection.getDouble("backing-ratio", 1.0));
                        currency.setOfficialPrice(currencySection.getDouble("official-price", 0.0));
                        currency.setLastTradePrice(currencySection.getDouble("last-trade-price", 0.0));
                        currency.setReserveItems(currencySection.getLong("reserve-items", 0L));
                        int modelData = currencySection.getInt("item-model-data", 0);
                        if (modelData <= 0) {
                            modelData = nextItemModelData++;
                        }
                        currency.setItemModelData(modelData);
                        nextItemModelData = Math.max(nextItemModelData, modelData + 1);
                        currency.setDeprecated(currencySection.getBoolean("deprecated", false));
                        String replacementKey = currencySection.getString("replacement-key");
                        if (replacementKey != null && !replacementKey.isBlank()) {
                            currency.setReplacementKey(normalizeCurrencyName(replacementKey));
                        }
                        currency.setReplacementRate(currencySection.getDouble("replacement-rate", 1.0));

                        String currencyKey = normalizeCurrencyName(currencyName);
                        bank.addCurrency(currencyKey, currency);
                        currencyIndex.put(currencyKey, nationName);
                        bank.setBankBalance(currencyKey, currencySection.getDouble("bank-balance", 0.0));
                    }
                }

                ConfigurationSection ordersSection = bankSection.getConfigurationSection("orders");
                if (ordersSection != null) {
                    for (String orderKey : ordersSection.getKeys(false)) {
                        ConfigurationSection orderSection = ordersSection.getConfigurationSection(orderKey);
                        if (orderSection == null) {
                            continue;
                        }
                        long id = orderSection.getLong("id");
                        String currencyKey = normalizeCurrencyName(orderSection.getString("currency", ""));
                        String sellerId = orderSection.getString("seller");
                        if (currencyKey.isEmpty() || sellerId == null) {
                            continue;
                        }
                        UUID seller = UUID.fromString(sellerId);
                        double amount = orderSection.getDouble("amount", 0.0);
                        double price = orderSection.getDouble("price", 0.0);
                        long createdAt = orderSection.getLong("created-at", System.currentTimeMillis());
                        OrderData order = new OrderData(id, currencyKey, seller, amount, price, createdAt);
                        bank.getOrders(currencyKey).add(order);
                        ordersById.put(id, order);
                        nextOrderId = Math.max(nextOrderId, id + 1);
                    }
                }

                banks.put(nationName, bank);
            }
        }

        ConfigurationSection playersSection = config.getConfigurationSection("players");
        if (playersSection != null) {
            for (String uuidString : playersSection.getKeys(false)) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(uuidString);
                } catch (IllegalArgumentException ex) {
                    continue;
                }
                ConfigurationSection playerSection = playersSection.getConfigurationSection(uuidString);
                if (playerSection == null) {
                    continue;
                }
                ConfigurationSection balanceSection = playerSection.getConfigurationSection("balances");
                if (balanceSection != null) {
                    Map<String, Double> playerBalances = new HashMap<>();
                    for (String currencyKey : balanceSection.getKeys(false)) {
                        playerBalances.put(normalizeCurrencyName(currencyKey), balanceSection.getDouble(currencyKey, 0.0));
                    }
                    balances.put(uuid, playerBalances);
                }
                ConfigurationSection pendingSection = playerSection.getConfigurationSection("pending-items");
                if (pendingSection != null) {
                    Map<Material, Integer> items = new HashMap<>();
                    for (String materialName : pendingSection.getKeys(false)) {
                        Material material = Material.matchMaterial(materialName);
                        if (material == null) {
                            continue;
                        }
                        items.put(material, pendingSection.getInt(materialName, 0));
                    }
                    pendingItems.put(uuid, items);
                }
            }
        }

        ConfigurationSection fxSection = config.getConfigurationSection("fx-controls");
        if (fxSection != null) {
            long now = System.currentTimeMillis();
            for (String currencyKey : fxSection.getKeys(false)) {
                long until = fxSection.getLong(currencyKey, 0L);
                if (until > now) {
                    fxControls.put(normalizeCurrencyName(currencyKey), until);
                }
            }
        }
    }

    public void save() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        YamlConfiguration config = new YamlConfiguration();
        config.set("next-order-id", nextOrderId);
        config.set("next-item-model-data", nextItemModelData);

        ConfigurationSection banksSection = config.createSection("banks");
        for (BankData bank : banks.values()) {
            ConfigurationSection bankSection = banksSection.createSection(bank.getNationName());
            bankSection.set("points", bank.getPoints());

            ConfigurationSection currenciesSection = bankSection.createSection("currencies");
            for (Map.Entry<String, CurrencyData> entry : bank.getCurrencies().entrySet()) {
                CurrencyData currency = entry.getValue();
                ConfigurationSection currencySection = currenciesSection.createSection(currency.getName());
                if (currency.getBackingMaterial() != null) {
                    currencySection.set("backing-material", currency.getBackingMaterial().name());
                }
                currencySection.set("backing-ratio", currency.getBackingRatio());
                currencySection.set("official-price", currency.getOfficialPrice());
                currencySection.set("last-trade-price", currency.getLastTradePrice());
                currencySection.set("reserve-items", currency.getReserveItems());
                currencySection.set("item-model-data", currency.getItemModelData());
                currencySection.set("deprecated", currency.isDeprecated());
                if (currency.getReplacementKey() != null) {
                    currencySection.set("replacement-key", currency.getReplacementKey());
                    currencySection.set("replacement-rate", currency.getReplacementRate());
                }
                currencySection.set("bank-balance", bank.getBankBalance(entry.getKey()));
            }

            ConfigurationSection ordersSection = bankSection.createSection("orders");
            int orderIndex = 0;
            for (List<OrderData> orderList : bank.getOrdersByCurrency().values()) {
                for (OrderData order : orderList) {
                    ConfigurationSection orderSection = ordersSection.createSection(String.valueOf(orderIndex++));
                    orderSection.set("id", order.getId());
                    orderSection.set("currency", order.getCurrencyKey());
                    orderSection.set("seller", order.getSeller().toString());
                    orderSection.set("amount", order.getAmount());
                    orderSection.set("price", order.getPrice());
                    orderSection.set("created-at", order.getCreatedAt());
                }
            }
        }

        ConfigurationSection playersSection = config.createSection("players");
        for (Map.Entry<UUID, Map<String, Double>> entry : balances.entrySet()) {
            ConfigurationSection playerSection = playersSection.createSection(entry.getKey().toString());
            ConfigurationSection balanceSection = playerSection.createSection("balances");
            for (Map.Entry<String, Double> balanceEntry : entry.getValue().entrySet()) {
                balanceSection.set(balanceEntry.getKey(), balanceEntry.getValue());
            }

            Map<Material, Integer> pending = pendingItems.get(entry.getKey());
            if (pending != null && !pending.isEmpty()) {
                ConfigurationSection pendingSection = playerSection.createSection("pending-items");
                for (Map.Entry<Material, Integer> pendingEntry : pending.entrySet()) {
                    pendingSection.set(pendingEntry.getKey().name(), pendingEntry.getValue());
                }
            }
        }

        if (!fxControls.isEmpty()) {
            ConfigurationSection fxSection = config.createSection("fx-controls");
            for (Map.Entry<String, Long> entry : fxControls.entrySet()) {
                fxSection.set(entry.getKey(), entry.getValue());
            }
        }

        try {
            config.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("保存 data.yml 失败: " + ex.getMessage());
        }
    }

    public void startPointGrowthTask() {
        long intervalSeconds = plugin.getConfig().getLong("points.growth-interval-seconds", 3600L);
        long ticks = Math.max(20L, intervalSeconds * 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::growPoints, ticks, ticks);
    }

    public void startAutoSaveTask() {
        long intervalSeconds = plugin.getConfig().getLong("storage.auto-save-seconds", 300L);
        long ticks = Math.max(20L, intervalSeconds * 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::save, ticks, ticks);
    }

    public void growPoints() {
        int pointsPerPlot = plugin.getConfig().getInt("points.points-per-bank-plot", 1);
        if (pointsPerPlot <= 0) {
            return;
        }
        for (BankData bank : banks.values()) {
            Nation nation = TownyAPI.getInstance().getNation(bank.getNationName());
            if (nation == null) {
                continue;
            }
            int bankPlots = countBankPlots(nation);
            if (bankPlots > 0) {
                bank.addPoints(bankPlots * pointsPerPlot);
            }
        }
    }

    private int countBankPlots(Nation nation) {
        int count = 0;
        for (Town town : nation.getTowns()) {
            for (TownBlock block : town.getTownBlocks()) {
                if (block.getType().equals(TownBlockType.BANK)) {
                    count++;
                }
            }
        }
        return count;
    }

    public BankData getBank(String nationName) {
        return banks.get(nationName);
    }

    public boolean hasBank(String nationName) {
        return banks.containsKey(nationName);
    }

    public CurrencyData getCurrencyByName(String currencyName) {
        String key = normalizeCurrencyName(currencyName);
        String nationName = currencyIndex.get(key);
        if (nationName == null) {
            return null;
        }
        BankData bank = banks.get(nationName);
        return bank == null ? null : bank.getCurrency(key);
    }

    public String getCurrencyKey(String currencyName) {
        return normalizeCurrencyName(currencyName);
    }

    public String getCurrencyDisplayName(String currencyKey) {
        String nationName = currencyIndex.get(currencyKey);
        if (nationName == null) {
            return currencyKey;
        }
        BankData bank = banks.get(nationName);
        if (bank == null) {
            return currencyKey;
        }
        CurrencyData currency = bank.getCurrency(currencyKey);
        return currency == null ? currencyKey : currency.getName();
    }

    public Map<String, Double> getBalances(UUID playerId) {
        return balances.getOrDefault(playerId, new HashMap<>());
    }

    public double getBalance(UUID playerId, String currencyKey) {
        Map<String, Double> playerBalances = balances.get(playerId);
        if (playerBalances == null) {
            return 0.0;
        }
        return playerBalances.getOrDefault(currencyKey, 0.0);
    }

    public void addBalance(UUID playerId, String currencyKey, double amount) {
        Map<String, Double> playerBalances = balances.computeIfAbsent(playerId, key -> new HashMap<>());
        playerBalances.put(currencyKey, playerBalances.getOrDefault(currencyKey, 0.0) + amount);
    }

    public boolean removeBalance(UUID playerId, String currencyKey, double amount) {
        Map<String, Double> playerBalances = balances.get(playerId);
        if (playerBalances == null) {
            return false;
        }
        double current = playerBalances.getOrDefault(currencyKey, 0.0);
        if (current < amount) {
            return false;
        }
        playerBalances.put(currencyKey, current - amount);
        return true;
    }

    public OperationResult createBank(Player player, String currencyName) {
        Nation nation = TownyUtil.getNation(player);
        if (nation == null) {
            return OperationResult.failure("你不属于任何国家。");
        }
        String nationName = nation.getName();
        if (banks.containsKey(nationName)) {
            return OperationResult.failure("你的国家已拥有中央银行。");
        }
        int initialPoints = plugin.getConfig().getInt("points.initial", 1);
        int createCost = plugin.getConfig().getInt("points.central-bank-create-cost", 1);
        if (initialPoints < createCost) {
            return OperationResult.failure("点数不足，无法建立中央银行。");
        }
        BankData bank = new BankData(nationName);
        bank.setPoints(initialPoints - createCost);

        if (currencyName != null && !currencyName.isEmpty()) {
            OperationResult currencyResult = createCurrencyInternal(bank, currencyName);
            if (!currencyResult.isSuccess()) {
                return currencyResult;
            }
        }

        banks.put(nationName, bank);
        save();
        return OperationResult.success("已为国家 " + nationName + " 创建中央银行。");
    }

    public OperationResult createCurrency(Player player, String currencyName) {
        Nation nation = TownyUtil.getNation(player);
        if (nation == null) {
            return OperationResult.failure("你不属于任何国家。");
        }
        BankData bank = banks.get(nation.getName());
        if (bank == null) {
            return OperationResult.failure("你的国家还没有中央银行。");
        }
        int cost = plugin.getConfig().getInt("points.currency-create-cost", 1);
        if (bank.getPoints() < cost) {
            return OperationResult.failure("点数不足，无法创建货币。");
        }
        OperationResult result = createCurrencyInternal(bank, currencyName);
        if (!result.isSuccess()) {
            return result;
        }
        bank.addPoints(-cost);
        save();
        return OperationResult.success("已创建货币: " + currencyName + "。");
    }

    private OperationResult createCurrencyInternal(BankData bank, String currencyName) {
        if (!isValidCurrencyName(currencyName)) {
            return OperationResult.failure("货币名称只能包含字母、数字或下划线，且长度需符合限制。");
        }
        String currencyKey = normalizeCurrencyName(currencyName);
        if (currencyIndex.containsKey(currencyKey)) {
            return OperationResult.failure("货币名称已存在。");
        }
        CurrencyData currency = new CurrencyData(currencyName);
        currency.setItemModelData(allocateItemModelData());
        bank.addCurrency(currencyKey, currency);
        currencyIndex.put(currencyKey, bank.getNationName());
        bank.setBankBalance(currencyKey, 0.0);
        return OperationResult.success("已创建货币: " + currencyName + "。");
    }

    public OperationResult bindCurrency(Player player, String currencyName, Material material, double ratio) {
        BankData bank = getPlayerBank(player);
        if (bank == null) {
            return OperationResult.failure("你的国家还没有中央银行。");
        }
        CurrencyData currency = getCurrencyForBank(bank, currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        currency.setBackingMaterial(material);
        currency.setBackingRatio(ratio);
        save();
        return OperationResult.success("已设置背书物品为 " + material.name() + "，比例 " + AmountUtil.format(ratio) + "。");
    }

    public OperationResult mintCurrency(Player player, String currencyName, double amount) {
        BankData bank = getPlayerBank(player);
        if (bank == null) {
            return OperationResult.failure("你的国家还没有中央银行。");
        }
        String currencyKey = normalizeCurrencyName(currencyName);
        CurrencyData currency = bank.getCurrency(currencyKey);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        double current = bank.getBankBalance(currencyKey);
        bank.setBankBalance(currencyKey, current + amount);
        save();
        return OperationResult.success("已向央行铸造 " + AmountUtil.format(amount) + " " + currency.getName() + "。");
    }

    public OperationResult burnCurrency(Player player, String currencyName, double amount) {
        BankData bank = getPlayerBank(player);
        if (bank == null) {
            return OperationResult.failure("你的国家还没有中央银行。");
        }
        String currencyKey = normalizeCurrencyName(currencyName);
        CurrencyData currency = bank.getCurrency(currencyKey);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        double current = bank.getBankBalance(currencyKey);
        if (current < amount) {
            return OperationResult.failure("央行库存不足，无法销毁。");
        }
        bank.setBankBalance(currencyKey, current - amount);
        save();
        return OperationResult.success("已从央行销毁 " + AmountUtil.format(amount) + " " + currency.getName() + "。");
    }

    public OperationResult issueCurrency(Player player, String currencyName, UUID target, double amount) {
        BankData bank = getPlayerBank(player);
        if (bank == null) {
            return OperationResult.failure("你的国家还没有中央银行。");
        }
        String currencyKey = normalizeCurrencyName(currencyName);
        CurrencyData currency = bank.getCurrency(currencyKey);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        double current = bank.getBankBalance(currencyKey);
        if (current < amount) {
            return OperationResult.failure("央行库存不足，无法发行。");
        }
        bank.setBankBalance(currencyKey, current - amount);
        addBalance(target, currencyKey, amount);
        save();
        return OperationResult.success("已发行 " + AmountUtil.format(amount) + " " + currency.getName() + "。");
    }

    public OperationResult setOfficialPrice(Player player, String currencyName, double price) {
        BankData bank = getPlayerBank(player);
        if (bank == null) {
            return OperationResult.failure("你的国家还没有中央银行。");
        }
        CurrencyData currency = getCurrencyForBank(bank, currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        currency.setOfficialPrice(price);
        save();
        return OperationResult.success("已设置官方价格为 " + AmountUtil.format(price) + "。");
    }

    public OperationResult depositBacking(Player player, String currencyName, double amount) {
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        String currencyKey = normalizeCurrencyName(currency.getName());
        if (currency.isDeprecated()) {
            return OperationResult.failure("该货币已停用，仅可进行旧币换新币。");
        }
        if (isFxControlled(currencyKey)) {
            return OperationResult.failure("外汇管制中，暂不可进行官方兑换。");
        }
        if (currency.getBackingMaterial() == null) {
            return OperationResult.failure("该货币未设置背书物品。");
        }
        double ratio = currency.getBackingRatio();
        int requiredItems = (int) Math.ceil(amount * ratio);
        PlayerInventory inventory = player.getInventory();
        if (!hasItems(inventory, currency.getBackingMaterial(), requiredItems)) {
            return OperationResult.failure("背包背书物品不足。");
        }
        removeItems(inventory, currency.getBackingMaterial(), requiredItems);
        currency.addReserveItems(requiredItems);
        addBalance(player.getUniqueId(), normalizeCurrencyName(currencyName), amount);
        save();
        return OperationResult.success("已存入背书物品并获得 " + AmountUtil.format(amount) + " " + currency.getName() + "。");
    }

    public OperationResult redeemCurrencyItem(Player player, String currencyName, NamespacedKey currencyKey) {
        String key = normalizeCurrencyName(currencyName);
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        if (currency.isDeprecated()) {
            return OperationResult.failure("该货币已停用，请使用旧币换新币。");
        }
        if (isFxControlled(key)) {
            return OperationResult.failure("外汇管制中，暂不可兑换货币物品。");
        }
        Material itemMaterial = getCurrencyItemMaterial();
        boolean strictMaterial = isStrictItemMaterial();
        int redeemed = CurrencyItem.consumeCurrencyItem(player.getInventory(), currencyKey, key, itemMaterial, strictMaterial);
        if (redeemed <= 0) {
            return OperationResult.failure("你的背包里没有可兑换的货币物品。");
        }
        addBalance(player.getUniqueId(), key, redeemed);
        save();
        return OperationResult.success("已兑换 " + redeemed + " " + currency.getName() + " 至余额。");
    }

    public OperationResult withdrawCurrencyItem(Player player, String currencyName, double amount, NamespacedKey currencyKey) {
        String key = normalizeCurrencyName(currencyName);
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        if (currency.isDeprecated()) {
            return OperationResult.failure("该货币已停用，请使用旧币换新币。");
        }
        if (isFxControlled(key)) {
            return OperationResult.failure("外汇管制中，暂不可提取货币物品。");
        }
        if (!AmountUtil.isWhole(amount)) {
            return OperationResult.failure("提取货币物品必须是整数数量。");
        }
        if (!removeBalance(player.getUniqueId(), key, amount)) {
            return OperationResult.failure("余额不足。");
        }
        Material itemMaterial = getCurrencyItemMaterial();
        List<String> lore = new ArrayList<>();
        lore.add("官方货币物品");
        lore.add("货币: " + currency.getName());
        int modelData = currency.getItemModelData();
        int remaining = (int) Math.round(amount);
        while (remaining > 0) {
            int stack = Math.min(remaining, 64);
            ItemStack token = CurrencyItem.createCurrencyItem(itemMaterial, stack, currencyKey, key, currency.getName(), modelData, lore);
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(token);
            for (ItemStack item : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
            }
            remaining -= stack;
        }
        save();
        return OperationResult.success("已提取 " + AmountUtil.format(amount) + " " + currency.getName() + " 货币物品。");
    }

    public OperationResult exchangeToBacking(Player player, String currencyName, double amount) {
        String key = normalizeCurrencyName(currencyName);
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        if (currency.isDeprecated()) {
            return OperationResult.failure("该货币已停用，请使用旧币换新币。");
        }
        if (isFxControlled(key)) {
            return OperationResult.failure("外汇管制中，暂不可兑换等价物。");
        }
        if (currency.getBackingMaterial() == null) {
            return OperationResult.failure("该货币没有设置背书物品。");
        }
        double ratio = currency.getBackingRatio();
        double exactItems = amount * ratio;
        if (!AmountUtil.isWhole(exactItems)) {
            return OperationResult.failure("兑换数量与背书比例无法整除，请调整数量。");
        }
        int items = (int) Math.round(exactItems);
        if (items <= 0) {
            return OperationResult.failure("兑换数量必须大于 0。");
        }
        if (currency.getReserveItems() < items) {
            return OperationResult.failure("央行储备不足，无法兑换等价物。");
        }
        if (!removeBalance(player.getUniqueId(), key, amount)) {
            return OperationResult.failure("余额不足。");
        }
        currency.addReserveItems(-items);
        giveItems(player.getInventory(), currency.getBackingMaterial(), items, player);
        save();
        return OperationResult.success("已兑换 " + AmountUtil.format(amount) + " " + currency.getName() + " 为 " + items + " 个 " + currency.getBackingMaterial().name() + "。");
    }

    public OperationResult createOrder(Player player, String currencyName, double amount, double price) {
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        if (currency.isDeprecated()) {
            return OperationResult.failure("该货币已停用，无法发布订单。");
        }
        if (currency.getBackingMaterial() == null) {
            return OperationResult.failure("该货币未设置背书物品。");
        }
        String currencyKey = normalizeCurrencyName(currencyName);
        if (isFxControlled(currencyKey)) {
            return OperationResult.failure("外汇管制中，暂不可发布订单。");
        }
        if (!removeBalance(player.getUniqueId(), currencyKey, amount)) {
            return OperationResult.failure("余额不足，无法挂单。");
        }
        long id = nextOrderId++;
        OrderData order = new OrderData(id, currencyKey, player.getUniqueId(), amount, price, System.currentTimeMillis());
        BankData bank = banks.get(currencyIndex.get(currencyKey));
        bank.getOrders(currencyKey).add(order);
        ordersById.put(id, order);
        save();
        return OperationResult.success("挂单已创建，编号 " + id + "。");
    }

    public OperationResult fillOrder(Player buyer, long orderId) {
        OrderData order = ordersById.get(orderId);
        if (order == null) {
            return OperationResult.failure("未找到该挂单。");
        }
        CurrencyData currency = getCurrencyByName(order.getCurrencyKey());
        if (currency == null || currency.getBackingMaterial() == null) {
            return OperationResult.failure("挂单货币无效。");
        }
        if (currency.isDeprecated()) {
            return OperationResult.failure("该货币已停用，无法交易。");
        }
        int requiredItems = (int) Math.ceil(order.getAmount() * order.getPrice());
        if (!hasItems(buyer.getInventory(), currency.getBackingMaterial(), requiredItems)) {
            return OperationResult.failure("背书物品不足，无法购买该挂单。");
        }
        removeItems(buyer.getInventory(), currency.getBackingMaterial(), requiredItems);
        addPendingItems(order.getSeller(), currency.getBackingMaterial(), requiredItems);
        addBalance(buyer.getUniqueId(), order.getCurrencyKey(), order.getAmount());

        BankData bank = banks.get(currencyIndex.get(order.getCurrencyKey()));
        List<OrderData> orderList = bank.getOrders(order.getCurrencyKey());
        orderList.removeIf(existing -> existing.getId() == orderId);
        ordersById.remove(orderId);
        currency.setLastTradePrice(order.getPrice());
        save();
        return OperationResult.success("购买成功，你获得 " + AmountUtil.format(order.getAmount()) + " " + currency.getName() + "。");
    }

    public OperationResult claimPendingItems(Player player) {
        Map<Material, Integer> items = pendingItems.get(player.getUniqueId());
        if (items == null || items.isEmpty()) {
            return OperationResult.failure("没有可领取的物品。");
        }
        PlayerInventory inventory = player.getInventory();
        Map<Material, Integer> remaining = new HashMap<>();
        for (Map.Entry<Material, Integer> entry : items.entrySet()) {
            int amount = entry.getValue();
            if (amount <= 0) {
                continue;
            }
            int left = giveItems(inventory, entry.getKey(), amount, player);
            if (left > 0) {
                remaining.put(entry.getKey(), left);
            }
        }
        if (remaining.isEmpty()) {
            pendingItems.remove(player.getUniqueId());
        } else {
            pendingItems.put(player.getUniqueId(), remaining);
        }
        save();
        return OperationResult.success("已领取待领取物品。");
    }

    public OperationResult pay(Player sender, UUID target, String currencyName, double amount) {
        String currencyKey = normalizeCurrencyName(currencyName);
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        if (currency.isDeprecated()) {
            return OperationResult.failure("该货币已停用，无法流通。");
        }
        if (!removeBalance(sender.getUniqueId(), currencyKey, amount)) {
            return OperationResult.failure("余额不足。");
        }
        addBalance(target, currencyKey, amount);
        save();
        return OperationResult.success("已支付 " + AmountUtil.format(amount) + " " + currency.getName() + "。");
    }

    public OperationResult adminCreateBank(String nationName, String currencyName) {
        if (nationName == null || nationName.isBlank()) {
            return OperationResult.failure("国家名称不能为空。");
        }
        if (banks.containsKey(nationName)) {
            return OperationResult.failure("该国家已拥有中央银行。");
        }
        BankData bank = new BankData(nationName);
        int initialPoints = plugin.getConfig().getInt("points.initial", 1);
        bank.setPoints(initialPoints);
        if (currencyName != null && !currencyName.isBlank()) {
            OperationResult result = createCurrencyInternal(bank, currencyName);
            if (!result.isSuccess()) {
                return result;
            }
        }
        banks.put(nationName, bank);
        save();
        return OperationResult.success("已为国家 " + nationName + " 创建中央银行。");
    }

    public OperationResult adminCreateCurrency(String nationName, String currencyName) {
        if (nationName == null || nationName.isBlank()) {
            return OperationResult.failure("国家名称不能为空。");
        }
        if (currencyName == null || currencyName.isBlank()) {
            return OperationResult.failure("货币名称不能为空。");
        }
        BankData bank = banks.get(nationName);
        if (bank == null) {
            bank = new BankData(nationName);
            bank.setPoints(0);
            banks.put(nationName, bank);
        }
        OperationResult result = createCurrencyInternal(bank, currencyName);
        if (result.isSuccess()) {
            save();
        }
        return result;
    }

    public OperationResult adminSetBankPoints(String nationName, int points) {
        BankData bank = banks.get(nationName);
        if (bank == null) {
            return OperationResult.failure("该国家没有中央银行。");
        }
        bank.setPoints(points);
        save();
        return OperationResult.success("已将 " + nationName + " 的央行点数设置为 " + points + "。");
    }

    public OperationResult adminAddBankPoints(String nationName, int delta) {
        BankData bank = banks.get(nationName);
        if (bank == null) {
            return OperationResult.failure("该国家没有中央银行。");
        }
        bank.addPoints(delta);
        save();
        return OperationResult.success("已为 " + nationName + " 增加点数 " + delta + "，当前点数 " + bank.getPoints() + "。");
    }

    public BankData getPlayerBank(Player player) {
        Nation nation = TownyUtil.getNation(player);
        if (nation == null) {
            return null;
        }
        return banks.get(nation.getName());
    }

    public CurrencyData getCurrencyForBank(BankData bank, String currencyName) {
        String currencyKey = normalizeCurrencyName(currencyName);
        return bank.getCurrency(currencyKey);
    }

    public boolean isValidCurrencyName(String name) {
        int min = plugin.getConfig().getInt("currency.min-name-length", 2);
        int max = plugin.getConfig().getInt("currency.max-name-length", 16);
        if (name == null || name.length() < min || name.length() > max) {
            return false;
        }
        for (char ch : name.toCharArray()) {
            if (!(Character.isLetterOrDigit(ch) || ch == '_')) {
                return false;
            }
        }
        return true;
    }

    private String normalizeCurrencyName(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    private boolean hasItems(PlayerInventory inventory, Material material, int amount) {
        if (amount <= 0) {
            return true;
        }
        int count = 0;
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == material) {
                count += item.getAmount();
                if (count >= amount) {
                    return true;
                }
            }
        }
        return false;
    }

    private void removeItems(PlayerInventory inventory, Material material, int amount) {
        int remaining = amount;
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack item = inventory.getItem(i);
            if (item == null || item.getType() != material) {
                continue;
            }
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
            if (item.getAmount() <= 0) {
                inventory.setItem(i, null);
            }
            if (remaining <= 0) {
                return;
            }
        }
    }

    private int giveItems(PlayerInventory inventory, Material material, int amount, Player player) {
        int remaining = amount;
        while (remaining > 0) {
            int stack = Math.min(remaining, material.getMaxStackSize());
            ItemStack item = new ItemStack(material, stack);
            Map<Integer, ItemStack> leftover = inventory.addItem(item);
            if (!leftover.isEmpty()) {
                for (ItemStack dropped : leftover.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), dropped);
                }
            }
            remaining -= stack;
        }
        return 0;
    }

    private void addPendingItems(UUID playerId, Material material, int amount) {
        Map<Material, Integer> items = pendingItems.computeIfAbsent(playerId, key -> new HashMap<>());
        items.put(material, items.getOrDefault(material, 0) + amount);
    }

    public List<OrderData> getOrdersForCurrency(String currencyName) {
        String currencyKey = normalizeCurrencyName(currencyName);
        String nationName = currencyIndex.get(currencyKey);
        if (nationName == null) {
            return new ArrayList<>();
        }
        BankData bank = banks.get(nationName);
        if (bank == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(bank.getOrders(currencyKey));
    }

    public List<OrderData> getAllOrders() {
        List<OrderData> orders = new ArrayList<>();
        for (BankData bank : banks.values()) {
            for (List<OrderData> list : bank.getOrdersByCurrency().values()) {
                orders.addAll(list);
            }
        }
        return orders;
    }

    public BankData getBankByCurrencyKey(String currencyKey) {
        String nationName = currencyIndex.get(normalizeCurrencyName(currencyKey));
        if (nationName == null) {
            return null;
        }
        return banks.get(nationName);
    }

    public List<CurrencyEntry> getCurrencyEntriesForNation(String nationName) {
        if (nationName == null) {
            return new ArrayList<>();
        }
        BankData bank = banks.get(nationName);
        if (bank == null) {
            return new ArrayList<>();
        }
        List<CurrencyEntry> entries = new ArrayList<>();
        for (Map.Entry<String, CurrencyData> entry : bank.getCurrencies().entrySet()) {
            entries.add(new CurrencyEntry(entry.getKey(), nationName, entry.getValue()));
        }
        return entries;
    }

    public List<CurrencyEntry> getCurrencyEntriesNotNation(String nationName) {
        List<CurrencyEntry> entries = new ArrayList<>();
        for (Map.Entry<String, String> entry : currencyIndex.entrySet()) {
            String currencyKey = entry.getKey();
            String ownerNation = entry.getValue();
            if (ownerNation == null) {
                continue;
            }
            if (nationName != null && ownerNation.equalsIgnoreCase(nationName)) {
                continue;
            }
            BankData bank = banks.get(ownerNation);
            if (bank == null) {
                continue;
            }
            CurrencyData currency = bank.getCurrency(currencyKey);
            if (currency == null) {
                continue;
            }
            entries.add(new CurrencyEntry(currencyKey, ownerNation, currency));
        }
        return entries;
    }

    public List<CurrencyEntry> getAllCurrencyEntries() {
        List<CurrencyEntry> entries = new ArrayList<>();
        for (Map.Entry<String, String> entry : currencyIndex.entrySet()) {
            String currencyKey = entry.getKey();
            String ownerNation = entry.getValue();
            if (ownerNation == null) {
                continue;
            }
            BankData bank = banks.get(ownerNation);
            if (bank == null) {
                continue;
            }
            CurrencyData currency = bank.getCurrency(currencyKey);
            if (currency == null) {
                continue;
            }
            entries.add(new CurrencyEntry(currencyKey, ownerNation, currency));
        }
        return entries;
    }

    public Map<Material, Integer> getPendingItems(UUID playerId) {
        return pendingItems.getOrDefault(playerId, new HashMap<>());
    }

    public boolean isAdmin(Player player) {
        return player.hasPermission("sovereigncurrency.admin");
    }

    public String getNationForCurrency(String currencyName) {
        return currencyIndex.get(normalizeCurrencyName(currencyName));
    }

    public boolean isFxControlled(String currencyKey) {
        String key = normalizeCurrencyName(currencyKey);
        Long until = fxControls.get(key);
        if (until == null) {
            return false;
        }
        if (until <= System.currentTimeMillis()) {
            fxControls.remove(key);
            return false;
        }
        return true;
    }

    public long getFxControlRemainingMillis(String currencyKey) {
        String key = normalizeCurrencyName(currencyKey);
        Long until = fxControls.get(key);
        if (until == null) {
            return 0L;
        }
        long remaining = until - System.currentTimeMillis();
        if (remaining <= 0L) {
            fxControls.remove(key);
            return 0L;
        }
        return remaining;
    }

    public OperationResult setFxControl(String currencyName, long durationMillis) {
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        String key = normalizeCurrencyName(currency.getName());
        long until = System.currentTimeMillis() + Math.max(0L, durationMillis);
        fxControls.put(key, until);
        save();
        return OperationResult.success("已设置外汇管制，持续 " + formatDuration(durationMillis) + "。");
    }

    public OperationResult clearFxControl(String currencyName) {
        CurrencyData currency = getCurrencyByName(currencyName);
        if (currency == null) {
            return OperationResult.failure("未找到该货币。");
        }
        fxControls.remove(normalizeCurrencyName(currency.getName()));
        save();
        return OperationResult.success("已取消外汇管制。");
    }

    public OperationResult replaceCurrency(Player player, String oldName, String newName, double rate) {
        BankData bank = getPlayerBank(player);
        if (bank == null) {
            return OperationResult.failure("你的国家还没有中央银行。");
        }
        String oldKey = normalizeCurrencyName(oldName);
        String newKey = normalizeCurrencyName(newName);
        CurrencyData oldCurrency = bank.getCurrency(oldKey);
        CurrencyData newCurrency = bank.getCurrency(newKey);
        if (oldCurrency == null || newCurrency == null) {
            return OperationResult.failure("旧币或新币不存在。");
        }
        if (oldKey.equalsIgnoreCase(newKey)) {
            return OperationResult.failure("旧币与新币不能相同。");
        }
        if (rate <= 0) {
            return OperationResult.failure("换币比例必须大于 0。");
        }
        oldCurrency.setDeprecated(true);
        oldCurrency.setReplacementKey(newKey);
        oldCurrency.setReplacementRate(rate);
        save();
        return OperationResult.success("已设置旧币换新币规则: 1 " + oldCurrency.getName() + " = " + AmountUtil.format(rate) + " " + newCurrency.getName() + "。");
    }

    public OperationResult exchangeOldToNew(Player player, String oldName, double amount, NamespacedKey currencyKey) {
        CurrencyData oldCurrency = getCurrencyByName(oldName);
        if (oldCurrency == null) {
            return OperationResult.failure("未找到该旧币。");
        }
        if (!oldCurrency.isDeprecated() || oldCurrency.getReplacementKey() == null) {
            return OperationResult.failure("该货币未启用旧币换新币功能。");
        }
        String oldKey = normalizeCurrencyName(oldCurrency.getName());
        CurrencyData newCurrency = getCurrencyByName(oldCurrency.getReplacementKey());
        if (newCurrency == null) {
            return OperationResult.failure("未找到对应的新币。");
        }
        double rate = oldCurrency.getReplacementRate();
        if (rate <= 0) {
            rate = 1.0;
        }
        if (amount <= 0) {
            return OperationResult.failure("数量必须大于 0。");
        }
        double balance = getBalance(player.getUniqueId(), oldKey);
        int itemNeeded = 0;
        if (balance >= amount) {
            // ok
        } else {
            double missing = amount - balance;
            if (!AmountUtil.isWhole(missing)) {
                return OperationResult.failure("余额不足且需要的物品数量不是整数，无法换新币。");
            }
            itemNeeded = (int) Math.round(missing);
            Material itemMaterial = getCurrencyItemMaterial();
            boolean strictMaterial = isStrictItemMaterial();
            int itemCount = CurrencyItem.countCurrencyItems(player.getInventory(), currencyKey, oldKey, itemMaterial, strictMaterial);
            if (itemCount < itemNeeded) {
                return OperationResult.failure("旧币余额和物品都不足。");
            }
        }

        if (balance > 0) {
            double take = Math.min(balance, amount);
            removeBalance(player.getUniqueId(), oldKey, take);
        }
        if (itemNeeded > 0) {
            Material itemMaterial = getCurrencyItemMaterial();
            boolean strictMaterial = isStrictItemMaterial();
            CurrencyItem.consumeCurrencyItems(player.getInventory(), currencyKey, oldKey, itemMaterial, strictMaterial, itemNeeded);
        }
        double newAmount = amount * rate;
        addBalance(player.getUniqueId(), normalizeCurrencyName(newCurrency.getName()), newAmount);
        save();
        return OperationResult.success("已将 " + AmountUtil.format(amount) + " " + oldCurrency.getName() + " 换成 " + AmountUtil.format(newAmount) + " " + newCurrency.getName() + "。");
    }

    private String formatDuration(long durationMillis) {
        long seconds = Math.max(0L, durationMillis / 1000L);
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long secs = seconds % 60L;
        if (hours > 0) {
            return hours + "小时" + (minutes > 0 ? minutes + "分钟" : "");
        }
        if (minutes > 0) {
            return minutes + "分钟";
        }
        return secs + "秒";
    }
}
