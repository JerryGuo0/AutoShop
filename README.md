# AutoShop

> Minecraft Paper 服务器的多商店插件：支持系统收购玩家物品、系统出售物品给玩家、命令入口商店、分类配置文件、每日限额、VIP 加成，以及 CraftEngine / Slimefun / CustomFishing 自定义物品。

- 版本：`2.4.0`
- Minecraft API：`1.21`（使用 Paper 26.2 API 编译，`--release 21`）
- 作者：MagicWorkshop
- 许可证：GPL-3.0

## 功能特性

- **三种商店类型**
  - `ACQUIRE`：系统收购玩家物品。玩家把物品放进收购界面，按配置单价结算，可配置每日金币上限和每日物品数量上限。
  - `SALE`：系统出售物品给玩家。左键买 1 个、右键买一组、Shift + 左键买满背包。
  - `COMMAND`：打开时执行指定命令（例如接入其他插件的收购界面），本身不显示物品列表。
- **文件夹式商店配置**：每个商店一个文件夹，文件夹内按分类拆分 `.yml` 文件，支持 `order` 排序和分页显示。
- **收购界面实时预览**：放入物品后实时显示总价、本次可出售金额、未定价物品数、超出上限数量；关闭界面、返回或退出时自动退还所有已放入物品。
- **收购价格列表**：`/autoshop prices <shopId>`，或在商店列表右键收购商店打开。
- **自定义物品支持**：`minecraft:`、`ce:` / `craftengine:`、`slimefun:`、`cf:` / `customfishing:` 前缀。默认拒绝把自定义物品当成同材质的原版物品出售。
- **Vault 经济**：所有交易通过 Vault Economy 接口完成。
- **VIP 加成**：通过权限节点识别 VIP（无需依赖 LuckPerms），可分别设置每日金币上限、每日物品上限、收购单价倍率。
- **每日限额**：按玩家 UUID + 商店 ID 统计，跨天自动重置，数据保存在插件目录的 `data.yml`。
- **消息与商店按钮**：`messages.yml` 支持 MiniMessage（`<gradient:...>` 等）与旧版 `&` 颜色代码；出售界面可在指定槽位配置执行命令的按钮。

## 环境要求

- 服务端：Paper 1.21+（本仓库使用 Paper 26.2 API 构建）
- Java 21
- 必需依赖：`Vault`
- 必需软依赖（可选）：`CraftEngine`、`Slimefun`、`CustomFishing`
- 经济插件：任意支持 Vault 的经济插件

## 安装

1. 将 `AutoShop-2.4.0.jar` 放入服务器的 `plugins/` 目录。
2. 启动服务器，插件会生成 `plugins/AutoShop/`，包含：
   - `config.yml`
   - `messages.yml`
   - `data.yml`（首次交易后生成）
   - `shops/` 目录（需要手动创建并放入商店分类配置）
3. 编辑 `plugins/AutoShop/config.yml` 和 `plugins/AutoShop/shops/`。
4. 执行 `/autoshop reload`（需要 `autoshop.admin` 权限）或重启服务器。

仓库里的 `build/new-shop-data/` 是一套完整示例数据（`config.yml` + `shops/`），可以直接作为初始配置复制到 `plugins/AutoShop/` 使用后再修改。

## 命令与权限

### 命令

| 命令 | 说明 |
| --- | --- |
| `/autoshop` / `/ashop` | 打开商店列表 |
| `/autoshop <shopId>` | 直接打开指定商店 |
| `/autoshop prices <shopId>` | 查看收购商店的价格列表 |
| `/autoshop reload` | 重载配置（`config.yml`、`messages.yml`、商店、VIP、命令） |
| `/<自定义命令>` | `config.yml` 中 `open-commands` 定义的动态命令，名称可自定义 |

`open-commands` 示例（来自示例配置）：

```yaml
open-commands:
  vanillaacquire: vanilla_acquire
  vanillasale: vanilla_sale
  buildshop: building_sale
```

对应的玩家命令就是 `/vanillaacquire`、`/vanillasale`、`/buildshop`，每个命令只打开对应的商店。

### 权限

| 权限节点 | 默认 | 说明 |
| --- | --- | --- |
| `autoshop.use` | `true` | 打开商店、使用商店命令 |
| `autoshop.admin` | `op` | 重载配置，也可打开所有商店 |
| `autoshop.vip` | `false` | 获得 VIP 收购加成 |

此外，单个商店可以通过 `permission` 字段限制哪些玩家可见、可用。

## 配置说明

### `config.yml`

```yaml
settings:
  # 为 true 时，原版收购条目不会接受 CraftEngine/Slimefun 自定义物品
  reject-custom-as-vanilla: true
  vip:
    enabled: true
    permission: autoshop.vip
    daily-money-multiplier: 2.0
    daily-items-multiplier: 2.0
    price-multiplier: 1.0

shops:
  vanilla_acquire:
    type: ACQUIRE
    title: "<gradient:#FFD166:#F77F00><bold>原版收购</bold></gradient>"
    icon: minecraft:diamond
    limits:
      daily-money: 4000      # 每日收购金币上限，0 或不写 = 不限制
      daily-items: 0         # 每日收购物品数量上限，0 = 不限制
      daily-item-default: 0  # 具体物品未设置 daily-limit 时的默认值
    folder: vanilla_acquire  # shops/ 下的文件夹名

  vanilla_sale:
    type: SALE
    title: "<gradient:#93C5FD:#1D4ED8><bold>原版出售</bold></gradient>"
    icon: minecraft:copper_ingot
    folder: vanilla_sale
    show-in-list: true       # false 时不出现在商店列表中，但仍可通过命令打开
    back-command: stardewhub # 可选：出售界面点“返回”时执行该命令

open-commands:
  vanillaacquire: vanilla_acquire
```

商店字段：

| 字段 | 说明 |
| --- | --- |
| `type` | `ACQUIRE` / `SALE` / `COMMAND`（也接受部分别名） |
| `title` | 商店标题，支持 MiniMessage 或 `&` 颜色代码 |
| `icon` | 列表图标，支持原版和自定义物品写法 |
| `permission` | 可选，限制玩家使用/看到该商店 |
| `folder` | 分类配置所在文件夹名，默认与商店 ID 相同；只允许 `A-Za-z0-9_-` |
| `limits.daily-money` | 每日收购金币上限，`0` 表示不限制 |
| `limits.daily-items` | 每日收购物品总数上限，`0` 表示不限制 |
| `limits.daily-item-default` | 物品级每日上限的默认值 |
| `show-in-list` | `false` 时从商店列表隐藏 |
| `back-command` | 可选，返回按钮执行的命令 |
| `command` | 仅 `COMMAND` 商店需要：打开时执行的命令（不带 `/`） |
| `buttons` | 可选，出售界面上的自定义按钮，见下 |

`COMMAND` 商店示例：

```yaml
fish_merchant:
  type: COMMAND
  title: "<gradient:#7DD3FC:#0369A1><bold>鱼商收购</bold></gradient>"
  icon: cf:tuna_fish
  command: sellfish
```

出售界面自定义按钮示例（点击槽位执行命令）：

```yaml
buttons:
  fish_merchant:
    slot: 49
    icon: minecraft:cod
    display-name: "<gradient:#00CED1:#008B8B><bold>鱼商收购</bold></gradient>"
    lore:
      - "&7点击打开自带鱼市收购"
    command: sellfish
```

### 商店分类文件

目录结构：

```text
plugins/AutoShop/
├── config.yml
├── messages.yml
├── data.yml
└── shops/
    └── vanilla_acquire/
        └── items.yml
```

`shops/<folder>/` 下每个 `.yml` 是一个分类文件，按 `order` 升序排列，文件名作为次级排序：

```yaml
order: 1
name: 物品
items:
  diamond:
    item: minecraft:diamond
    price: 2.0
    daily-limit: 0
```

#### 收购（ACQUIRE）物品字段

| 字段 | 说明 |
| --- | --- |
| `item` | 支持的物品写法，见下方“物品写法” |
| `price` | 收购单价（玩家每卖出一个获得的金额） |
| `daily-limit` | 单物品每日上限：`-1` 使用商店的 `daily-item-default`，`0` 不限制 |
| `display-name` | 可选，界面显示名称 |
| `lore` | 可选，界面 Lore |

> 说明：当前版本实际结算只使用商店级 `limits.daily-money` / `limits.daily-items` 做每日上限；`daily-limit` / `daily-item-default` 已解析并在界面中显示，尚未参与实际扣减。

#### 出售（SALE）物品字段

| 字段 | 说明 |
| --- | --- |
| `item` | 支持的物品写法 |
| `price` | 出售单价（玩家每买一个支付的价格） |
| `amount` | 配置中保留的字段（当前实际购买数量由点击方式决定：左键 1、右键一组、Shift+左键装满背包） |
| `permission` | 可选，需要玩家拥有的权限节点 |
| `display-name` | 可选，界面显示名称 |
| `lore` | 可选，界面 Lore |

### 物品写法

| 写法 | 示例 | 说明 |
| --- | --- | --- |
| 原版物品 | `minecraft:diamond` 或 `diamond` | 需要 Paper 1.21+ 的 Material 名称 |
| CraftEngine | `ce:customcrops:stardew_broccoli` 或 `craftengine:...` | 需要安装并启用 CraftEngine，且物品 ID 存在 |
| Slimefun | `slimefun:某ID` | 需要安装并启用 Slimefun |
| CustomFishing | `cf:tuna_fish` 或 `customfishing:...` | 需要安装并启用 CustomFishing |

### 消息配置 `messages.yml`

- 使用 MiniMessage 语法，例如 `<gradient:#FFD166:#F77F00><bold>系 统 商 店</bold></gradient>`。
- 同时兼容旧版 `&6`、`&7`、`&#FFD700` 这类颜色代码。
- 支持 `{placeholder}` 占位符，例如 `{price}`、`{amount}`、`{money}`、`{permission}`。

## 界面操作说明

### 商店列表

- 左键商店：打开商店
- 右键收购商店：打开价格列表
- 底部按钮：上一页、下一页、关闭

### 收购界面

- 把物品放进中间的输入槽位（仓库中 28 个内容槽）
- 界面实时显示总价、本次可出售金额、忽略数量、超限数量、每日额度和剩余额度
- 点击绿色“出售”按钮结算
- 关闭、返回、退出服务器时，未出售的物品自动退回玩家背包；背包满时会掉落在玩家脚下

### 出售界面

- 左键：买 1 个
- 右键：买一组（物品最大堆叠数）
- Shift + 左键：买满背包（受余额和背包空间限制）
- 金币不足或背包空间不足时会提示并拒绝交易

## 数据文件

- `data.yml`：按玩家 UUID 和商店 ID 保存每日已收购金额、物品数量和各物品数量，日期变化时自动清零。
- 保存时机：每次收购记录后立即保存，插件关闭时也会保存。

## 项目结构

```text
AutoShop/
├── src/main/java/com/magicworkshop/autoshop/
│   ├── AutoShopPlugin.java        # 插件入口
│   ├── AutoShopCommand.java       # /autoshop 命令
│   ├── ShopManager.java           # 读取 config.yml 和 shops/ 分类文件
│   ├── Shop.java / ShopType.java  # 商店模型与类型
│   ├── AcquireEntry.java / SaleEntry.java
│   ├── ItemSpec.java              # 物品解析与匹配（原版/自定义）
│   ├── CustomItemHooks.java       # CraftEngine/Slimefun/CustomFishing 反射钩子
│   ├── EconomyHook.java           # Vault 经济封装
│   ├── LimitManager.java          # 每日限额统计（data.yml）
│   ├── VipManager.java            # VIP 权限倍率
│   ├── ShopService.java           # 收购/出售业务逻辑
│   ├── ShopCommandRegistrar.java  # 动态 open-commands 注册
│   ├── Messages.java              # messages.yml
│   ├── Text.java                  # MiniMessage / 传统颜色解析
│   ├── ShopButton.java
│   └── gui/
│       ├── GuiManager.java        # 商店列表/收购/出售/价格界面
│       ├── ShopListener.java      # 点击、拖拽、关闭、退出事件
│       ├── ShopHolder.java
│       └── ShopLayout.java        # 54 格箱子布局与槽位常量
├── src/main/resources/
│   ├── plugin.yml
│   ├── config.yml
│   ├── messages.yml
│   └── shops.yml                  # 旧版遗留文件，当前代码不读取
├── build/                         # 历史构建产物与手动编译目录
├── LICENSE                        # GPL-3.0
└── README.md
```

## 构建

本仓库目前**没有** Maven/Gradle 构建脚本，使用手动 `javac` 编译（JDK 21、Paper API、Vault）。`build/AutoShop-2.4.0.jar` 是已经编译好的产物。

基本步骤：

1. 准备 JDK 21、Paper 服务端及其 `libraries/` 下的依赖 jar，以及 `Vault.jar`。
2. 将 `src/main/java` 下所有 `.java` 编译到临时目录，classpath 至少包含 Paper API、Vault 和 Paper 服务端依赖：
   ```powershell
   javac --release 21 -encoding UTF-8 -cp "<Paper API 及依赖>;<Vault.jar>" -d build/classes @build/sources-2.4.0.txt
   ```
3. 把 `src/main/resources` 下的资源文件复制到编译输出目录根部（`plugin.yml`、`config.yml`、`messages.yml`）。
4. 打包为 jar：
   ```powershell
   jar cf build/AutoShop-2.4.0.jar -C build/classes .
   ```
5. 部署到服务器的 `plugins/` 目录并重启。

> 注意：`src/main/resources/config.yml` 只包含 `settings`，完整的示例商店配置在 `build/new-shop-data/config.yml` 和 `build/new-shop-data/shops/`。

## 已知说明 / 限制

- `daily-limit` 和 `daily-item-default` 目前仅解析、显示，实际每日限额由商店级 `daily-money` / `daily-items` 生效。
- 出售物品的 `amount` 字段当前不参与实际购买数量计算，购买数量按点击方式（1 / 一组 / 装满）决定。
- 自定义物品通过反射读取 CraftEngine、Slimefun、CustomFishing 的 API；对应插件未安装或版本 API 变化时，该自定义物品条目会被跳过并在控制台输出警告。
- 收购界面中，`ShopService.sell` 会先通过 Vault 给玩家入账，再移除已结算的物品；如果经济插件或服务器出现异常，建议先用测试账号验证。
- `messages.yml` 中物品名称/Lore 同时支持 MiniMessage 和传统颜色代码，若同时出现 `<` 与 `&` 可能会按 MiniMessage 解析，建议统一一种写法。

## 许可证

本项目使用 GNU General Public License v3.0（GPL-3.0），详见 [LICENSE](LICENSE)。
