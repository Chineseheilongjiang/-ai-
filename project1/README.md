# SovereignCurrency 插件（主权货币）

## 简介
SovereignCurrency 是一个基于 Paper + Towny 的主权货币系统插件。它允许每个国家建立中央银行、发行本国货币，并通过背书物品、挂单交易和国际货币市场 GUI 实现流通。

核心特性：
- 全中文提示与界面
- 货币为独立物品（非改名纸张），支持 `CustomModelData`
- 国际货币市场 GUI（本国兑换/他国兑换/私人兑换）
- 管理员调试指令（点数、创建央行与货币）
- 外汇管制（5 分钟 / 30 分钟 / 1 小时 / 2 小时）
- 旧币换新币（旧币停用后不可流通，仅可换新币）

---

## 运行环境
- Java 21
- Paper 1.21.x
- Towny 0.100.3.6

---

## 安装步骤
1. 将 jar 放入服务器的 `plugins` 目录。
2. 启动服务器自动生成配置文件。
3. 确保 Towny 正常运行并已创建国家。
4. 使用下文指令创建中央银行与货币。

---

## 构建
在项目根目录执行：

```bash
mvn -DskipTests package
```

产物：
- 普通 jar：`target/sovereigncurrency-1.0.0.jar`
- Fat jar：`target/sovereigncurrency-1.0.0-all.jar`

说明：
- Fat jar 会打包项目依赖
- Paper 与 Towny 为服务器依赖，不会被打包

---

## 配置说明
配置文件路径：`plugins/SovereignCurrency/config.yml`

```yaml
points:
  initial: 1
  central-bank-create-cost: 1
  currency-create-cost: 1
  points-per-bank-plot: 1
  growth-interval-seconds: 3600
currency:
  min-name-length: 2
  max-name-length: 16
  max-amount-per-command: 1000000
  item-material: AMETHYST_SHARD
  item-custom-model-start: 1000
  item-strict-material: true
storage:
  auto-save-seconds: 300
messages:
  prefix: "[主权货币] "
```

关键项说明：
- `points.*`：央行点数与增长规则
- `currency.max-amount-per-command`：单次操作最大数量限制
- `currency.item-material`：货币物品的基础材质
- `currency.item-custom-model-start`：新货币的 `CustomModelData` 起始值
- `currency.item-strict-material`：是否严格要求货币物品材质匹配（防止非本插件物品被兑换）

---

## 货币物品说明（非纸张）
本插件的货币不是改名纸，而是独立的货币物品：
- 使用 `PersistentData` 绑定货币 ID
- 使用 `CustomModelData` 区分不同货币
- 可通过资源包为不同 `CustomModelData` 配置新模型

未使用资源包时：
- 仍然是独立物品（不同名称 + NBT 标记）
- 默认材质为 `AMETHYST_SHARD`，可在配置中修改

---

## 指令总览
- `/centralbank ...` 中央银行指令
- `/currency ...` 货币指令
- `/pay <货币> <玩家> <数量>` 转账
- `/money` 查看余额
- `/scgui <货币名>` 打开指定货币详情
- `/scadmin ...` 管理员调试指令（OP）

---

## 中央银行指令详解（重点）
### 1. `/centralbank create [货币名]`
**功能**：创建本国家中央银行，可选地立即创建一套货币。

**前提条件**：
- 玩家必须属于某个国家
- 玩家必须是国家国王或助理（OP 可跳过）
- 当前国家尚未创建中央银行
- 点数足够（`points.initial` - `points.central-bank-create-cost`）

**执行结果**：
- 创建国家中央银行
- 点数扣除建行费用
- 如提供 `[货币名]`，则立即创建货币并初始化货币物品模型

**示例**：
- `/centralbank create Gold`

---

### 2. `/centralbank points`
**功能**：查看本国家央行点数。

**前提条件**：
- 玩家必须属于某个拥有央行的国家

**执行结果**：
- 返回央行点数（用于创建货币）

**示例**：
- `/centralbank points`

---

### 3. `/centralbank info`
**功能**：查看中央银行详情。

**前提条件**：
- 玩家必须属于某个拥有央行的国家

**执行结果**：
- 返回国家名称与点数
- 返回已创建货币列表

**示例**：
- `/centralbank info`

---

## 国际货币市场 GUI
### 打开方式
- `/currency gui`（国际货币市场入口）
- `/scgui <货币名>`（直接打开指定货币详情）

### 首页
首页包含三个入口：
- **本国兑换**：显示本国发行货币的官方兑换列表
- **私人兑换**：显示所有玩家挂单
- **他国兑换**：显示他国货币的官方兑换列表

### 列表页
- 动态翻页，尽可能完整展示所有货币/挂单
- 显示每种货币的官方汇率与市场成交价
- 显示央行库存与背书储备
- 显示外汇管制剩余时间（如存在）

### 货币详情页
提供以下功能：
- **提取货币物品**（官方兑换）
- **兑换等价物**（官方兑换）
- **存入货币物品**（兑换为余额）
- **创建卖单**（私人市场挂单）
- **领取待收物品**
- **设置官方汇率**（国王/助理）
- **外汇管制**（国王/助理）
- **旧币换新币**（旧币已停用时）

---

## 货币指令详解
### `/currency create <名称>`
创建货币，消耗央行点数。

### `/currency bind <名称> <物品> <比例>`
设置货币背书物品与比例。
- 比例含义：1 单位货币 = `比例` 个背书物品

### `/currency mint <名称> <数量>`
央行铸造货币（增加央行库存）。

### `/currency burn <名称> <数量>`
央行销毁库存货币。

### `/currency issue <名称> <玩家> <数量>`
央行向玩家发行货币（从央行库存扣除）。

### `/currency deposit <名称> <数量>`
玩家存入背书物品，兑换为余额（官方兑换）。

### `/currency withdraw <名称> <数量> [currency|backing]`
从余额兑换物品（可选择类型）：
- `currency`：提取货币物品
- `backing`：兑换为等价物（背书物品）

### `/currency redeem <名称>`
将背包中的货币物品兑换为余额。

### `/currency order <名称> <数量> <价格>`
创建卖单（私人市场挂单）。

### `/currency price <名称> <价格>`
设置官方汇率（国王/助理）。

### `/currency control <名称> <5m|30m|1h|2h|off>`
设置外汇管制时长（国王/助理）。
- 外汇管制期间，将禁止：官方兑换、货币物品兑换、发布新订单

### `/currency replace <旧币> <新币> [比例]`
设置旧币换新币规则（国王/助理）。
- 默认比例为 1:1
- 设置后旧币不可流通，只能换新币

### `/currency swap <旧币> <数量>`
玩家将旧币兑换为新币。

### `/currency gui`
打开国际货币市场 GUI。

### `/currency claim`
领取挂单卖出后的待收物品。

---

## 管理员调试指令（OP）
### `/scadmin createbank <国家名> [货币名]`
直接为指定国家创建中央银行，可选创建货币。

### `/scadmin createcurrency <国家名> <货币名>`
直接为指定国家创建货币（若没有央行，会自动创建央行）。

### `/scadmin points get <国家名>`
查看指定国家央行点数。

### `/scadmin points set <国家名> <数值>`
设置指定国家央行点数。

### `/scadmin points add <国家名> <数值>`
为指定国家增加央行点数。

---

## 外汇管制说明
- 管制时段内禁止：官方兑换、货币物品兑换、发布新订单
- 不影响查看市场列表与已存在的订单
- 可通过 GUI 或 `/currency control` 设置时长

---

## 旧币换新币说明
- 由国家领袖/助理设置：`/currency replace <旧币> <新币> [比例]`
- 设置后旧币不再流通、不可挂单、不可兑换等价物
- 玩家只能通过 `/currency swap` 或 GUI 进行旧币换新币

---

## 数据存储
数据文件：`plugins/SovereignCurrency/data.yml`

存储内容包含：
- 国家央行点数
- 货币定义与背书规则
- 货币物品模型数据（`item-model-data`）
- 旧币换新币规则（`deprecated` / `replacement-key` / `replacement-rate`）
- 外汇管制时间（`fx-controls`）
- 央行库存、玩家余额
- 挂单与交易记录

---

## 常见流程示例
1. 国王创建央行与货币：`/centralbank create Gold`
2. 设置背书：`/currency bind Gold DIAMOND 2`
3. 央行铸造：`/currency mint Gold 1000`
4. 发放给玩家：`/currency issue Gold 玩家名 50`
5. 玩家打开市场：`/currency gui`
6. 玩家提取货币物品：`/currency withdraw Gold 10 currency`
7. 玩家兑换等价物：`/currency withdraw Gold 10 backing`
8. 国王设置外汇管制：`/currency control Gold 30m`
9. 国王设置旧币换新币：`/currency replace OldGold Gold 1`
10. 玩家换币：`/currency swap OldGold 100`