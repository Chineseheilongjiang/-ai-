package com.example.sovereigncurrency;

import com.palmergames.bukkit.towny.object.Nation;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class GuiManager {
    private static final String ACTION_OPEN_DOMESTIC = "open_domestic";
    private static final String ACTION_OPEN_PRIVATE = "open_private";
    private static final String ACTION_OPEN_FOREIGN = "open_foreign";
    private static final String ACTION_BACK = "back";
    private static final String ACTION_PAGE_PREV = "page_prev";
    private static final String ACTION_PAGE_NEXT = "page_next";
    private static final String ACTION_WITHDRAW_TOKEN = "withdraw_token";
    private static final String ACTION_WITHDRAW_BACKING = "withdraw_backing";
    private static final String ACTION_REDEEM_TOKEN = "redeem_token";
    private static final String ACTION_CREATE_ORDER = "create_order";
    private static final String ACTION_CLAIM = "claim";
    private static final String ACTION_SET_PRICE = "set_price";
    private static final String ACTION_FX_CONTROL = "fx_control";
    private static final String ACTION_SWAP_OLD = "swap_old";
    private static final String ACTION_FX_5M = "fx_5m";
    private static final String ACTION_FX_30M = "fx_30m";
    private static final String ACTION_FX_1H = "fx_1h";
    private static final String ACTION_FX_2H = "fx_2h";
    private static final String ACTION_FX_OFF = "fx_off";

    private final SovereignCurrencyPlugin plugin;
    private final BankManager bankManager;
    private final NamespacedKey currencyKey;
    private final NamespacedKey orderKey;
    private final NamespacedKey actionKey;
    private final Map<UUID, String> openCurrency = new HashMap<>();
    private final Map<UUID, PendingAction> pendingActions = new HashMap<>();

    public GuiManager(SovereignCurrencyPlugin plugin, BankManager bankManager, NamespacedKey currencyKey, NamespacedKey orderKey, NamespacedKey actionKey) {
        this.plugin = plugin;
        this.bankManager = bankManager;
        this.currencyKey = currencyKey;
        this.orderKey = orderKey;
        this.actionKey = actionKey;
    }

    public SovereignCurrencyPlugin getPlugin() {
        return plugin;
    }

    public boolean hasPendingAction(Player player) {
        return pendingActions.containsKey(player.getUniqueId());
    }

    public void openMarketHome(Player player) {
        Inventory inventory = buildMarketHome();
        player.openInventory(inventory);
    }

    public void openCurrencyGui(Player player, String currencyName) {
        openCurrencyDetail(player, currencyName);
    }

    public void openCurrencyDetail(Player player, String currencyName) {
        CurrencyData currency = bankManager.getCurrencyByName(currencyName);
        if (currency == null) {
            MessageUtil.send(plugin, player, "未找到该货币。");
            return;
        }
        String currencyKeyValue = bankManager.getCurrencyKey(currency.getName());
        Inventory inventory = buildCurrencyDetail(player, currencyKeyValue);
        if (inventory == null) {
            MessageUtil.send(plugin, player, "无法打开界面。");
            return;
        }
        openCurrency.put(player.getUniqueId(), currencyKeyValue);
        player.openInventory(inventory);
    }

    private Inventory buildMarketHome() {
        Inventory inventory = Bukkit.createInventory(new MarketGuiHolder(MarketView.HOME, 0, null), 27, "国际货币市场");
        inventory.setItem(11, actionItem(Material.EMERALD, "本国兑换", "查看本国官方兑换", ACTION_OPEN_DOMESTIC));
        inventory.setItem(13, actionItem(Material.ANVIL, "私人兑换", "查看市场挂单", ACTION_OPEN_PRIVATE));
        inventory.setItem(15, actionItem(Material.ENDER_PEARL, "他国兑换", "查看他国官方兑换", ACTION_OPEN_FOREIGN));
        return inventory;
    }

    private Inventory buildCurrencyList(Player player, List<CurrencyEntry> entries, MarketView view, int page, String title) {
        entries.sort(Comparator.comparing(entry -> entry.getCurrency().getName().toLowerCase(Locale.ROOT)));
        int pageSize = 45;
        int totalPages = Math.max(1, (int) Math.ceil(entries.size() / (double) pageSize));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int start = safePage * pageSize;
        int end = Math.min(start + pageSize, entries.size());

        Inventory inventory = Bukkit.createInventory(new MarketGuiHolder(view, safePage, null), 54, title);
        if (entries.isEmpty()) {
            ItemStack empty = new ItemStack(Material.BARRIER);
            ItemMeta meta = empty.getItemMeta();
            meta.setDisplayName("暂无可用货币");
            empty.setItemMeta(meta);
            inventory.setItem(22, empty);
        } else {
            int slot = 0;
            for (int i = start; i < end; i++) {
                CurrencyEntry entry = entries.get(i);
                CurrencyData currency = entry.getCurrency();
                String currencyKeyValue = entry.getCurrencyKey();
                BankData bank = bankManager.getBank(entry.getNationName());
                double bankBalance = bank == null ? 0.0 : bank.getBankBalance(currencyKeyValue);

                ItemStack item = new ItemStack(bankManager.getCurrencyItemMaterial());
                ItemMeta meta = item.getItemMeta();
                String name = currency.getName();
                if (currency.isDeprecated()) {
                    name = name + " (停用)";
                }
                meta.setDisplayName(name);
                List<String> lore = new ArrayList<>();
                lore.add("国家: " + entry.getNationName());
                lore.add("官方汇率: " + AmountUtil.format(currency.getOfficialPrice()));
                lore.add("市场成交价: " + AmountUtil.format(currency.getLastTradePrice()));
                lore.add("央行库存: " + AmountUtil.format(bankBalance));
                lore.add("背书储备: " + currency.getReserveItems());
                if (bankManager.isFxControlled(currencyKeyValue)) {
                    lore.add("外汇管制: 剩余 " + formatRemaining(bankManager.getFxControlRemainingMillis(currencyKeyValue)));
                }
                if (currency.isDeprecated()) {
                    lore.add("状态: 已停用，可换新币");
                }
                lore.add("点击进入兑换/交易");
                meta.setLore(lore);
                meta.getPersistentDataContainer().set(currencyKey, PersistentDataType.STRING, currencyKeyValue);
                item.setItemMeta(meta);
                inventory.setItem(slot++, item);
            }
        }

        inventory.setItem(45, actionItem(Material.BARRIER, "返回", "返回上一层", ACTION_BACK));
        inventory.setItem(48, actionItem(Material.ARROW, "上一页", "上一页", ACTION_PAGE_PREV));
        ItemStack pageInfo = new ItemStack(Material.PAPER);
        ItemMeta pageMeta = pageInfo.getItemMeta();
        pageMeta.setDisplayName("第 " + (safePage + 1) + " / " + totalPages + " 页");
        pageInfo.setItemMeta(pageMeta);
        inventory.setItem(49, pageInfo);
        inventory.setItem(50, actionItem(Material.ARROW, "下一页", "下一页", ACTION_PAGE_NEXT));
        return inventory;
    }

    private Inventory buildPrivateMarket(Player player, int page) {
        List<OrderData> orders = bankManager.getAllOrders();
        orders.sort(Comparator.comparingLong(OrderData::getCreatedAt));
        int pageSize = 45;
        int totalPages = Math.max(1, (int) Math.ceil(orders.size() / (double) pageSize));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        int start = safePage * pageSize;
        int end = Math.min(start + pageSize, orders.size());

        Inventory inventory = Bukkit.createInventory(new MarketGuiHolder(MarketView.PRIVATE_LIST, safePage, null), 54, "私人兑换市场");
        if (orders.isEmpty()) {
            ItemStack empty = new ItemStack(Material.BARRIER);
            ItemMeta meta = empty.getItemMeta();
            meta.setDisplayName("暂无挂单");
            empty.setItemMeta(meta);
            inventory.setItem(22, empty);
        } else {
            int slot = 0;
            for (int i = start; i < end; i++) {
                OrderData orderData = orders.get(i);
                CurrencyData currency = bankManager.getCurrencyByName(orderData.getCurrencyKey());
                String currencyName = currency == null ? orderData.getCurrencyKey() : currency.getName();
                String nationName = bankManager.getNationForCurrency(orderData.getCurrencyKey());

                ItemStack orderItem = new ItemStack(Material.EMERALD_BLOCK);
                ItemMeta orderMeta = orderItem.getItemMeta();
                orderMeta.setDisplayName("挂单 #" + orderData.getId());
                List<String> lore = new ArrayList<>();
                OfflinePlayer seller = Bukkit.getOfflinePlayer(orderData.getSeller());
                lore.add("货币: " + currencyName);
                lore.add("国家: " + (nationName == null ? "未知" : nationName));
                lore.add("卖家: " + (seller.getName() == null ? orderData.getSeller() : seller.getName()));
                lore.add("数量: " + AmountUtil.format(orderData.getAmount()));
                lore.add("单价: " + AmountUtil.format(orderData.getPrice()) + " 背书物品/单位");
                lore.add("点击购买");
                orderMeta.setLore(lore);
                orderMeta.getPersistentDataContainer().set(orderKey, PersistentDataType.LONG, orderData.getId());
                orderItem.setItemMeta(orderMeta);
                inventory.setItem(slot++, orderItem);
            }
        }

        inventory.setItem(45, actionItem(Material.BARRIER, "返回", "返回上一层", ACTION_BACK));
        inventory.setItem(48, actionItem(Material.ARROW, "上一页", "上一页", ACTION_PAGE_PREV));
        ItemStack pageInfo = new ItemStack(Material.PAPER);
        ItemMeta pageMeta = pageInfo.getItemMeta();
        pageMeta.setDisplayName("第 " + (safePage + 1) + " / " + totalPages + " 页");
        pageInfo.setItemMeta(pageMeta);
        inventory.setItem(49, pageInfo);
        inventory.setItem(50, actionItem(Material.ARROW, "下一页", "下一页", ACTION_PAGE_NEXT));
        return inventory;
    }

    private Inventory buildCurrencyDetail(Player player, String currencyKeyValue) {
        CurrencyData currency = bankManager.getCurrencyByName(currencyKeyValue);
        if (currency == null) {
            return null;
        }
        Inventory inventory = Bukkit.createInventory(new MarketGuiHolder(MarketView.CURRENCY_DETAIL, 0, currencyKeyValue), 54, "国际市场 - " + currency.getName());

        BankData bank = bankManager.getBankByCurrencyKey(currencyKeyValue);
        double bankBalance = bank == null ? 0.0 : bank.getBankBalance(currencyKeyValue);

        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.setDisplayName("货币信息 - " + currency.getName());
        List<String> infoLore = new ArrayList<>();
        infoLore.add("官方汇率: " + AmountUtil.format(currency.getOfficialPrice()));
        infoLore.add("市场成交价: " + AmountUtil.format(currency.getLastTradePrice()));
        if (currency.getBackingMaterial() != null) {
            infoLore.add("背书物品: " + currency.getBackingMaterial().name() + " x " + AmountUtil.format(currency.getBackingRatio()));
        } else {
            infoLore.add("背书物品: 无");
        }
        infoLore.add("央行库存: " + AmountUtil.format(bankBalance));
        infoLore.add("背书储备: " + currency.getReserveItems());
        if (bankManager.isFxControlled(currencyKeyValue)) {
            infoLore.add("外汇管制: 剩余 " + formatRemaining(bankManager.getFxControlRemainingMillis(currencyKeyValue)));
        }
        if (currency.isDeprecated()) {
            infoLore.add("状态: 已停用，可换新币");
            if (currency.getReplacementKey() != null) {
                CurrencyData replacement = bankManager.getCurrencyByName(currency.getReplacementKey());
                String replacementName = replacement == null ? currency.getReplacementKey() : replacement.getName();
                infoLore.add("新币: " + replacementName);
                infoLore.add("换币比例: " + AmountUtil.format(currency.getReplacementRate()));
            }
        }
        infoLore.add("你的余额: " + AmountUtil.format(bankManager.getBalance(player.getUniqueId(), currencyKeyValue)));
        infoMeta.setLore(infoLore);
        info.setItemMeta(infoMeta);
        inventory.setItem(4, info);

        ItemStack back = actionItem(Material.BARRIER, "返回", "返回市场列表", ACTION_BACK);
        ItemStack withdrawToken = actionItem(bankManager.getCurrencyItemMaterial(), "提取货币物品", "聊天输入提取数量", ACTION_WITHDRAW_TOKEN);
        ItemStack withdrawBacking = actionItem(Material.CHEST, "兑换等价物", "聊天输入兑换数量", ACTION_WITHDRAW_BACKING);
        ItemStack redeemToken = actionItem(Material.HOPPER, "存入货币物品", "将货币物品兑换为余额", ACTION_REDEEM_TOKEN);
        ItemStack order = actionItem(Material.EMERALD, "创建卖单", "聊天输入 数量 价格", ACTION_CREATE_ORDER);
        ItemStack claim = actionItem(Material.BARREL, "领取待收物品", "领取卖单收入的物品", ACTION_CLAIM);

        inventory.setItem(45, back);
        inventory.setItem(46, withdrawToken);
        inventory.setItem(47, withdrawBacking);
        inventory.setItem(48, redeemToken);
        inventory.setItem(49, order);
        inventory.setItem(50, claim);

        if (canManageCurrency(player, currencyKeyValue)) {
            inventory.setItem(51, actionItem(Material.NETHER_STAR, "设置官方汇率", "聊天输入官方汇率", ACTION_SET_PRICE));
            inventory.setItem(52, actionItem(Material.CLOCK, "外汇管制", "设置外汇管制时间", ACTION_FX_CONTROL));
        }
        if (currency.isDeprecated() && currency.getReplacementKey() != null) {
            inventory.setItem(53, actionItem(Material.GOLD_INGOT, "旧币换新币", "聊天输入换币数量", ACTION_SWAP_OLD));
        }

        List<OrderData> orders = bankManager.getOrdersForCurrency(currency.getName());
        orders.sort(Comparator.comparingLong(OrderData::getCreatedAt));
        int slot = 0;
        for (OrderData orderData : orders) {
            if (slot >= 36) {
                break;
            }
            ItemStack orderItem = new ItemStack(Material.EMERALD_BLOCK);
            ItemMeta orderMeta = orderItem.getItemMeta();
            orderMeta.setDisplayName("挂单 #" + orderData.getId());
            List<String> lore = new ArrayList<>();
            OfflinePlayer seller = Bukkit.getOfflinePlayer(orderData.getSeller());
            lore.add("卖家: " + (seller.getName() == null ? orderData.getSeller() : seller.getName()));
            lore.add("数量: " + AmountUtil.format(orderData.getAmount()));
            lore.add("单价: " + AmountUtil.format(orderData.getPrice()) + " 背书物品/单位");
            lore.add("点击购买");
            orderMeta.setLore(lore);
            orderMeta.getPersistentDataContainer().set(orderKey, PersistentDataType.LONG, orderData.getId());
            orderItem.setItemMeta(orderMeta);
            inventory.setItem(slot, orderItem);
            slot++;
        }

        return inventory;
    }

    private Inventory buildFxControlMenu(String currencyKeyValue) {
        CurrencyData currency = bankManager.getCurrencyByName(currencyKeyValue);
        if (currency == null) {
            return null;
        }
        Inventory inventory = Bukkit.createInventory(new MarketGuiHolder(MarketView.FX_CONTROL, 0, currencyKeyValue), 27, "外汇管制 - " + currency.getName());
        inventory.setItem(10, actionItem(Material.CLOCK, "管制 5 分钟", "持续 5 分钟", ACTION_FX_5M));
        inventory.setItem(12, actionItem(Material.CLOCK, "管制 30 分钟", "持续 30 分钟", ACTION_FX_30M));
        inventory.setItem(14, actionItem(Material.CLOCK, "管制 1 小时", "持续 1 小时", ACTION_FX_1H));
        inventory.setItem(16, actionItem(Material.CLOCK, "管制 2 小时", "持续 2 小时", ACTION_FX_2H));
        inventory.setItem(22, actionItem(Material.BARRIER, "取消管制", "立即取消", ACTION_FX_OFF));
        inventory.setItem(26, actionItem(Material.ARROW, "返回", "返回上一层", ACTION_BACK));
        return inventory;
    }

    private ItemStack actionItem(Material material, String name, String loreText, String action) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        List<String> lore = new ArrayList<>();
        lore.add(loreText);
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        item.setItemMeta(meta);
        return item;
    }

    public void handleInventoryClose(Player player) {
        openCurrency.remove(player.getUniqueId());
    }

    public void handlePlayerQuit(Player player) {
        openCurrency.remove(player.getUniqueId());
        pendingActions.remove(player.getUniqueId());
    }

    public void handleClick(Player player, Inventory inventory, ItemStack clickedItem) {
        if (!(inventory.getHolder() instanceof MarketGuiHolder holder)) {
            return;
        }
        if (clickedItem == null || clickedItem.getItemMeta() == null) {
            return;
        }
        ItemMeta meta = clickedItem.getItemMeta();
        if (meta.getPersistentDataContainer().has(orderKey, PersistentDataType.LONG)) {
            long orderId = meta.getPersistentDataContainer().get(orderKey, PersistentDataType.LONG);
            OperationResult result = bankManager.fillOrder(player, orderId);
            MessageUtil.send(plugin, player, result.getMessage());
            if (result.isSuccess()) {
                if (holder.getView() == MarketView.PRIVATE_LIST) {
                    player.openInventory(buildPrivateMarket(player, holder.getPage()));
                } else if (holder.getView() == MarketView.CURRENCY_DETAIL) {
                    openCurrencyDetail(player, holder.getCurrencyKey());
                }
            }
            return;
        }

        String action = meta.getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
        if (holder.getView() == MarketView.FX_CONTROL) {
            handleFxControlClick(player, holder, action);
            return;
        }

        if (action != null) {
            handleActionClick(player, holder, action);
            return;
        }

        if (meta.getPersistentDataContainer().has(currencyKey, PersistentDataType.STRING)) {
            String currencyKeyValue = meta.getPersistentDataContainer().get(currencyKey, PersistentDataType.STRING);
            openCurrencyDetail(player, currencyKeyValue);
        }
    }

    private void handleActionClick(Player player, MarketGuiHolder holder, String action) {
        switch (action) {
            case ACTION_OPEN_DOMESTIC -> openDomesticList(player, 0);
            case ACTION_OPEN_FOREIGN -> openForeignList(player, 0);
            case ACTION_OPEN_PRIVATE -> player.openInventory(buildPrivateMarket(player, 0));
            case ACTION_BACK -> handleBack(player, holder);
            case ACTION_PAGE_PREV -> openPage(player, holder, holder.getPage() - 1);
            case ACTION_PAGE_NEXT -> openPage(player, holder, holder.getPage() + 1);
            case ACTION_WITHDRAW_TOKEN -> {
                pendingActions.put(player.getUniqueId(), new PendingAction(PendingActionType.WITHDRAW_TOKEN, holder.getCurrencyKey()));
                player.closeInventory();
                MessageUtil.send(plugin, player, "请在聊天栏输入提取数量。");
            }
            case ACTION_WITHDRAW_BACKING -> {
                CurrencyData currency = bankManager.getCurrencyByName(holder.getCurrencyKey());
                if (currency == null || currency.getBackingMaterial() == null) {
                    MessageUtil.send(plugin, player, "该货币未设置背书物品。");
                    return;
                }
                pendingActions.put(player.getUniqueId(), new PendingAction(PendingActionType.WITHDRAW_BACKING, holder.getCurrencyKey()));
                player.closeInventory();
                MessageUtil.send(plugin, player, "请在聊天栏输入要兑换的货币数量。");
            }
            case ACTION_REDEEM_TOKEN -> {
                OperationResult result = bankManager.redeemCurrencyItem(player, holder.getCurrencyKey(), currencyKey);
                MessageUtil.send(plugin, player, result.getMessage());
                if (result.isSuccess()) {
                    refreshOpenCurrencyGuis(holder.getCurrencyKey());
                }
            }
            case ACTION_CREATE_ORDER -> {
                pendingActions.put(player.getUniqueId(), new PendingAction(PendingActionType.CREATE_ORDER, holder.getCurrencyKey()));
                player.closeInventory();
                MessageUtil.send(plugin, player, "请在聊天栏输入 数量 价格，例如: 10 2.5");
            }
            case ACTION_CLAIM -> {
                OperationResult result = bankManager.claimPendingItems(player);
                MessageUtil.send(plugin, player, result.getMessage());
            }
            case ACTION_SET_PRICE -> {
                if (!canManageCurrency(player, holder.getCurrencyKey())) {
                    MessageUtil.send(plugin, player, "你没有权限设置官方汇率。");
                    return;
                }
                pendingActions.put(player.getUniqueId(), new PendingAction(PendingActionType.SET_PRICE, holder.getCurrencyKey()));
                player.closeInventory();
                MessageUtil.send(plugin, player, "请在聊天栏输入官方汇率。");
            }
            case ACTION_FX_CONTROL -> {
                if (!canManageCurrency(player, holder.getCurrencyKey())) {
                    MessageUtil.send(plugin, player, "你没有权限设置外汇管制。");
                    return;
                }
                Inventory menu = buildFxControlMenu(holder.getCurrencyKey());
                if (menu != null) {
                    player.openInventory(menu);
                }
            }
            case ACTION_SWAP_OLD -> {
                pendingActions.put(player.getUniqueId(), new PendingAction(PendingActionType.SWAP_OLD, holder.getCurrencyKey()));
                player.closeInventory();
                MessageUtil.send(plugin, player, "请在聊天栏输入换币数量。");
            }
            default -> {
            }
        }
    }

    private void handleFxControlClick(Player player, MarketGuiHolder holder, String action) {
        if (action == null) {
            return;
        }
        OperationResult result = null;
        switch (action) {
            case ACTION_FX_5M -> result = bankManager.setFxControl(holder.getCurrencyKey(), 5 * 60 * 1000L);
            case ACTION_FX_30M -> result = bankManager.setFxControl(holder.getCurrencyKey(), 30 * 60 * 1000L);
            case ACTION_FX_1H -> result = bankManager.setFxControl(holder.getCurrencyKey(), 60 * 60 * 1000L);
            case ACTION_FX_2H -> result = bankManager.setFxControl(holder.getCurrencyKey(), 2 * 60 * 60 * 1000L);
            case ACTION_FX_OFF -> result = bankManager.clearFxControl(holder.getCurrencyKey());
            case ACTION_BACK -> {
                openCurrencyDetail(player, holder.getCurrencyKey());
                return;
            }
            default -> {
            }
        }
        if (result != null) {
            MessageUtil.send(plugin, player, result.getMessage());
        }
        openCurrencyDetail(player, holder.getCurrencyKey());
    }

    private void handleBack(Player player, MarketGuiHolder holder) {
        if (holder.getView() == MarketView.HOME) {
            return;
        }
        if (holder.getView() == MarketView.DOMESTIC_LIST || holder.getView() == MarketView.FOREIGN_LIST || holder.getView() == MarketView.PRIVATE_LIST) {
            openMarketHome(player);
            return;
        }
        if (holder.getView() == MarketView.CURRENCY_DETAIL || holder.getView() == MarketView.FX_CONTROL) {
            openReturnList(player, holder.getCurrencyKey());
        }
    }

    private void openPage(Player player, MarketGuiHolder holder, int page) {
        if (holder.getView() == MarketView.DOMESTIC_LIST) {
            openDomesticList(player, page);
        } else if (holder.getView() == MarketView.FOREIGN_LIST) {
            openForeignList(player, page);
        } else if (holder.getView() == MarketView.PRIVATE_LIST) {
            player.openInventory(buildPrivateMarket(player, page));
        }
    }

    private void openDomesticList(Player player, int page) {
        Nation nation = TownyUtil.getNation(player);
        if (nation == null) {
            MessageUtil.send(plugin, player, "你不属于任何国家。");
            player.openInventory(buildCurrencyList(player, new ArrayList<>(), MarketView.DOMESTIC_LIST, page, "本国官方兑换"));
            return;
        }
        List<CurrencyEntry> entries = bankManager.getCurrencyEntriesForNation(nation.getName());
        player.openInventory(buildCurrencyList(player, entries, MarketView.DOMESTIC_LIST, page, "本国官方兑换"));
    }

    private void openForeignList(Player player, int page) {
        Nation nation = TownyUtil.getNation(player);
        String nationName = nation == null ? null : nation.getName();
        List<CurrencyEntry> entries = bankManager.getCurrencyEntriesNotNation(nationName);
        player.openInventory(buildCurrencyList(player, entries, MarketView.FOREIGN_LIST, page, "他国官方兑换"));
    }

    private void openReturnList(Player player, String currencyKeyValue) {
        Nation nation = TownyUtil.getNation(player);
        String nationName = nation == null ? null : nation.getName();
        String owner = bankManager.getNationForCurrency(currencyKeyValue);
        if (owner != null && nationName != null && owner.equalsIgnoreCase(nationName)) {
            openDomesticList(player, 0);
        } else if (owner != null) {
            openForeignList(player, 0);
        } else {
            openMarketHome(player);
        }
    }

    public boolean handleChatInput(Player player, String message) {
        PendingAction pendingAction = pendingActions.remove(player.getUniqueId());
        if (pendingAction == null) {
            return false;
        }
        String currencyKeyValue = pendingAction.getCurrencyKey();
        switch (pendingAction.getType()) {
            case WITHDRAW_TOKEN -> handleWithdrawChat(player, message, currencyKeyValue, false);
            case WITHDRAW_BACKING -> handleWithdrawChat(player, message, currencyKeyValue, true);
            case CREATE_ORDER -> handleCreateOrderChat(player, message, currencyKeyValue);
            case SET_PRICE -> handleSetPriceChat(player, message, currencyKeyValue);
            case SWAP_OLD -> handleSwapOldChat(player, message, currencyKeyValue);
            default -> {
            }
        }
        return true;
    }

    private void handleWithdrawChat(Player player, String message, String currencyKeyValue, boolean backing) {
        double max = plugin.getConfig().getDouble("currency.max-amount-per-command", 1000000);
        try {
            double amount = AmountUtil.parsePositive(message.trim(), max);
            OperationResult result = backing
                ? bankManager.exchangeToBacking(player, currencyKeyValue, amount)
                : bankManager.withdrawCurrencyItem(player, currencyKeyValue, amount, currencyKey);
            MessageUtil.send(plugin, player, result.getMessage());
        } catch (IllegalArgumentException ex) {
            MessageUtil.send(plugin, player, ex.getMessage());
        }
        openCurrencyDetail(player, currencyKeyValue);
    }

    private void handleCreateOrderChat(Player player, String message, String currencyKeyValue) {
        String[] parts = message.trim().split("\\s+");
        if (parts.length != 2) {
            MessageUtil.send(plugin, player, "请输入 数量 价格，例如: 10 2.5");
            openCurrencyDetail(player, currencyKeyValue);
            return;
        }
        double max = plugin.getConfig().getDouble("currency.max-amount-per-command", 1000000);
        try {
            double amount = AmountUtil.parsePositive(parts[0], max);
            double price = AmountUtil.parsePositive(parts[1], max);
            OperationResult result = bankManager.createOrder(player, currencyKeyValue, amount, price);
            MessageUtil.send(plugin, player, result.getMessage());
            if (result.isSuccess()) {
                refreshOpenCurrencyGuis(currencyKeyValue);
            }
        } catch (IllegalArgumentException ex) {
            MessageUtil.send(plugin, player, ex.getMessage());
        }
        openCurrencyDetail(player, currencyKeyValue);
    }

    private void handleSetPriceChat(Player player, String message, String currencyKeyValue) {
        double max = plugin.getConfig().getDouble("currency.max-amount-per-command", 1000000);
        try {
            double price = AmountUtil.parsePositive(message.trim(), max);
            OperationResult result = bankManager.setOfficialPrice(player, currencyKeyValue, price);
            MessageUtil.send(plugin, player, result.getMessage());
            if (result.isSuccess()) {
                refreshOpenCurrencyGuis(currencyKeyValue);
            }
        } catch (IllegalArgumentException ex) {
            MessageUtil.send(plugin, player, ex.getMessage());
        }
        openCurrencyDetail(player, currencyKeyValue);
    }

    private void handleSwapOldChat(Player player, String message, String currencyKeyValue) {
        double max = plugin.getConfig().getDouble("currency.max-amount-per-command", 1000000);
        try {
            double amount = AmountUtil.parsePositive(message.trim(), max);
            OperationResult result = bankManager.exchangeOldToNew(player, currencyKeyValue, amount, currencyKey);
            MessageUtil.send(plugin, player, result.getMessage());
            if (result.isSuccess()) {
                refreshOpenCurrencyGuis(currencyKeyValue);
            }
        } catch (IllegalArgumentException ex) {
            MessageUtil.send(plugin, player, ex.getMessage());
        }
        openCurrencyDetail(player, currencyKeyValue);
    }

    public void refreshOpenCurrencyGuis(String currencyKeyValue) {
        for (Map.Entry<UUID, String> entry : new HashMap<>(openCurrency).entrySet()) {
            if (!entry.getValue().equalsIgnoreCase(currencyKeyValue)) {
                continue;
            }
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) {
                continue;
            }
            if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof MarketGuiHolder holder)) {
                openCurrency.remove(entry.getKey());
                continue;
            }
            if (holder.getView() != MarketView.CURRENCY_DETAIL) {
                continue;
            }
            if (!currencyKeyValue.equalsIgnoreCase(holder.getCurrencyKey())) {
                continue;
            }
            Inventory inventory = buildCurrencyDetail(player, currencyKeyValue);
            if (inventory == null) {
                continue;
            }
            player.getOpenInventory().getTopInventory().setContents(inventory.getContents());
        }
    }

    private boolean canManageCurrency(Player player, String currencyKeyValue) {
        if (bankManager.isAdmin(player)) {
            return true;
        }
        Nation nation = TownyUtil.getNation(player);
        if (nation == null) {
            return false;
        }
        String owner = bankManager.getNationForCurrency(currencyKeyValue);
        if (owner == null || !owner.equalsIgnoreCase(nation.getName())) {
            return false;
        }
        return TownyUtil.isLeaderOrAssistant(player);
    }

    private String formatRemaining(long remainingMillis) {
        long seconds = Math.max(0L, remainingMillis / 1000L);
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
