# RetroFuture CraftTweaker 文档

本模组（RetroFuture / Backport Core 及附属）的 CraftTweaker 支持。所有入口都在 `mods.retrofuture` 命名空间下，需要安装 **CraftTweaker**（1.12.2 版，`CraftTweaker2`）。

脚本可以写全名（`mods.retrofuture.Stonecutter.add(...)`），也可以先 `import`：

```zenscript
import mods.retrofuture.Stonecutter;
import mods.retrofuture.LootTables;
import mods.retrofuture.LootConditions;
import mods.retrofuture.LootFunctions;
```

## 通用约定

- 带 `@Optional` 的参数可以省略。
- `IIngredient` 用在删除/匹配参数时不限数量（`<minecraft:apple>`、`<ore:ingotIron>`、`<minecraft:planks:0>` 都可以）。
- `IItemStack` 用在输出参数时，数量有效（`<minecraft:stone> * 4` 输出 4 个）；用在原料参数时，数量是否有效取决于系统（制箭台箭头按数量消耗，其余系统按是否匹配）。
- **生效时机**：
  - **late（延迟）**：改动在 CraftTweaker 的 post-init 阶段生效，和 CraftTweaker 自己的改动一起写入 `crafttweaker.log`。若当前没有安装提供该系统的附属，`crafttweaker.log` 会给出 `no installed backport has this system` 警告，改动无效。
  - **now（立即）**：改动在脚本执行时就生效，适合必须在 post-init 之前生效的系统（花盆/织布机/涂蜡/原矿机器/盔甲纹饰/水色）。
- 每个改动都会在 `crafttweaker.log` 中记录一条 `mods.retrofuture.<系统>: ...`。
- 调试命令：`/backporttweaks` 列出所有系统；`/backporttweaks <系统> [参数]` 查看该系统，例如 `/backporttweaks LootTables minecraft:chests/simple_dungeon`、`/backporttweaks armortrims`。
- 战利品表数据导出：`/dumploot [表 id]`（移植自 LootTableTweaker）把每张现代 JSON 表和 1.12.2 旧表导出为 `Pool Name | Entry Name | Item ID | Weight` 表格，写入服务端日志和 `<game>/retrofuturecore/dumps/dumploot.txt`（指定表时写入 `dumploot-<表 id>.txt`），不传参数则导出全部表，支持 Tab 补全，权限等级 2。

## 类与系统一览

| ZenClass | 系统 | 提供的附属 | 生效 |
| --- | --- | --- | --- |
| `mods.retrofuture.Stonecutter` | Stonecutter | Village & Pillage Backport | late |
| `mods.retrofuture.Fletching` | Fletching | Village & Pillage Backport | late |
| `mods.retrofuture.FletchingArrows` | FletchingArrows | Village & Pillage Backport | late |
| `mods.retrofuture.Smoker` | Smoker | Village & Pillage Backport | late |
| `mods.retrofuture.BlastFurnace` | BlastFurnace | Village & Pillage Backport | late |
| `mods.retrofuture.Campfire` | Campfire | Village & Pillage / Buzzy Bees / Nether Update Backport | late |
| `mods.retrofuture.Composter` | Composter | Village & Pillage Backport | late |
| `mods.retrofuture.Smithing` | Smithing | Village & Pillage / Nether Update / Trails & Tales Backport | late |
| `mods.retrofuture.VillagerTrades` | VillagerTrades | Village & Pillage Backport | late |
| `mods.retrofuture.WanderingTrader` | WanderingTrader | Village & Pillage Backport | late |
| `mods.retrofuture.Loom` | Loom | Village & Pillage Backport | now |
| `mods.retrofuture.CopperWax` | CopperWax | Caves & Cliffs Backport（Lush Cave） | now |
| `mods.retrofuture.RawOreMachines` | RawOreMachines | Caves & Cliffs Backport（Lush Cave） | now |
| `mods.retrofuture.ArmorTrims` | ArmorTrims | Core + Trails & Tales / Tricky Trials Backport | now |
| `mods.retrofuture.WaterColors` | — | Update Aquatic Backport | now |
| `mods.retrofuture.LootTables` | LootTables | Core 自带 | late |
| `mods.retrofuture.LootTable` | LootTables | Core 自带 | late |
| `mods.retrofuture.LootPool` | LootTables | Core 自带 | late |
| `mods.retrofuture.LootConditions` | LootTables | Core 自带 | 立即返回数据 |
| `mods.retrofuture.LootFunctions` | LootTables | Core 自带 | 立即返回数据 |

---

## 1. `mods.retrofuture.Stonecutter` — 切石机

```zenscript
mods.retrofuture.Stonecutter.add(IItemStack output, IIngredient input);
mods.retrofuture.Stonecutter.remove(IIngredient output, @Optional IIngredient input);
mods.retrofuture.Stonecutter.removeAll();
```

- `add`：输入 → 输出，输出数量保留。
- `remove`：删除产出匹配 `output` 的配方；给出 `input` 时只删除输入也匹配的。
- `removeAll`：删除切石机所有配方（之后用 `add` 添加的保留）。

```zenscript
mods.retrofuture.Stonecutter.add(<minecraft:stone_slab> * 2, <minecraft:stone>);
mods.retrofuture.Stonecutter.remove(<minecraft:stone_slab>);
mods.retrofuture.Stonecutter.remove(<minecraft:stone_slab>, <minecraft:stone>);
mods.retrofuture.Stonecutter.removeAll();
```

## 2. `mods.retrofuture.Fletching` — 制箭台锯子页（木工）

```zenscript
mods.retrofuture.Fletching.add(IItemStack output, IIngredient input);
mods.retrofuture.Fletching.remove(IIngredient output, @Optional IIngredient input);
mods.retrofuture.Fletching.removeAll();
```

```zenscript
mods.retrofuture.Fletching.add(<minecraft:stick> * 4, <minecraft:oak_planks>);
mods.retrofuture.Fletching.remove(<minecraft:stick>);
mods.retrofuture.Fletching.removeAll();
```

## 3. `mods.retrofuture.FletchingArrows` — 制箭台箭头页

```zenscript
mods.retrofuture.FletchingArrows.add(IItemStack output, IIngredient tip, IIngredient shaft, @Optional IIngredient feather);
mods.retrofuture.FletchingArrows.remove(IIngredient output, @Optional IIngredient tip);
mods.retrofuture.FletchingArrows.removeAll();
```

- 原料的**数量有意义**（`<minecraft:arrow> * 4` 表示需要 4 个）。
- 药水箭由一条通用规则处理，`remove(<minecraft:tipped_arrow>)` 可关闭它。
- `removeAll` 会连药水箭规则一起移除。

```zenscript
mods.retrofuture.FletchingArrows.add(<minecraft:arrow> * 4, <minecraft:flint>, <minecraft:stick>, <minecraft:feather>);
mods.retrofuture.FletchingArrows.remove(<minecraft:arrow>, <minecraft:flint>);
mods.retrofuture.FletchingArrows.remove(<minecraft:tipped_arrow>);
mods.retrofuture.FletchingArrows.removeAll();
```

## 4. `mods.retrofuture.Smoker` — 烟熏炉

```zenscript
mods.retrofuture.Smoker.add(IItemStack output, IIngredient input);
mods.retrofuture.Smoker.remove(IIngredient output, @Optional IIngredient input);
mods.retrofuture.Smoker.removeAll();
```

- 添加的配方不要求本身是熔炉配方；被删掉的配方在普通熔炉里仍可烧炼。

```zenscript
mods.retrofuture.Smoker.add(<minecraft:cooked_beef>, <minecraft:beef>);
mods.retrofuture.Smoker.remove(<minecraft:cooked_chicken>);
mods.retrofuture.Smoker.removeAll();
```

## 5. `mods.retrofuture.BlastFurnace` — 高炉

```zenscript
mods.retrofuture.BlastFurnace.add(IItemStack output, IIngredient input);
mods.retrofuture.BlastFurnace.remove(IIngredient output, @Optional IIngredient input);
mods.retrofuture.BlastFurnace.removeAll();
```

```zenscript
mods.retrofuture.BlastFurnace.add(<minecraft:iron_ingot>, <minecraft:iron_ore>);
mods.retrofuture.BlastFurnace.remove(<minecraft:iron_ingot>, <minecraft:iron_ore>);
mods.retrofuture.BlastFurnace.removeAll();
```

## 6. `mods.retrofuture.Campfire` — 营火

```zenscript
mods.retrofuture.Campfire.add(IItemStack output, IIngredient input);
mods.retrofuture.Campfire.remove(IIngredient output, @Optional IIngredient input);
mods.retrofuture.Campfire.removeAll();
```

- 普通营火与灵魂营火都生效。

```zenscript
mods.retrofuture.Campfire.add(<minecraft:cooked_porkchop>, <minecraft:porkchop>);
mods.retrofuture.Campfire.remove(<minecraft:cooked_porkchop>);
mods.retrofuture.Campfire.removeAll();
```

## 7. `mods.retrofuture.Composter` — 堆肥桶

```zenscript
mods.retrofuture.Composter.add(IIngredient input, float chance);
mods.retrofuture.Composter.remove(IIngredient input);
mods.retrofuture.Composter.removeAll();
```

- `chance` 为一个物品增加层数的概率，范围 `(0, 1]`（1.14 原版：种子 0.3，多数作物 0.65）。
- `add` 覆盖该物品原有概率。

```zenscript
mods.retrofuture.Composter.add(<minecraft:rotten_flesh>, 0.5);
mods.retrofuture.Composter.remove(<minecraft:seeds>);
mods.retrofuture.Composter.removeAll();
```

## 8. `mods.retrofuture.Smithing` — 锻造台升级

```zenscript
mods.retrofuture.Smithing.add(IItemStack output, IIngredient base, @Optional IIngredient addition);
mods.retrofuture.Smithing.remove(IIngredient output, @Optional IIngredient base);
mods.retrofuture.Smithing.removeAll();
```

- `base` + `addition` → `output`；省略 `addition` 表示任意下界合金锭。
- 结果保留 `base` 的 NBT（附魔、名字等），与下界合金升级一致。
- 使用 1.20 锻造台时，升级还会消耗下界合金升级模板。

```zenscript
mods.retrofuture.Smithing.add(<minecraft:diamond_sword>, <minecraft:iron_sword>, <minecraft:netherite_ingot>);
mods.retrofuture.Smithing.add(<minecraft:diamond_pickaxe>, <minecraft:iron_pickaxe>);
mods.retrofuture.Smithing.remove(<minecraft:netherite_sword>, <minecraft:diamond_sword>);
mods.retrofuture.Smithing.removeAll();
```

## 9. `mods.retrofuture.VillagerTrades` — 村民交易

```zenscript
mods.retrofuture.VillagerTrades.add(String career, int level, IItemStack output, IItemStack input,
        @Optional IItemStack input2, @Optional(valueLong = 12) int maxUses);
mods.retrofuture.VillagerTrades.remove(String career, int level, IIngredient output, @Optional IIngredient input);
mods.retrofuture.VillagerTrades.removeAll(String career, @Optional int level);
```

- `career`：职业路径 `"命名空间:职业/子职业"`，例如 `"minecraft:farmer/fisherman"`。
- `level`：1（新手）到 5（大师）；`remove`/`removeAll` 中 `0` 表示所有等级。
- `remove`/`removeAll` 的 `career` 可用 `"*"` 或 `""` 表示所有职业。
- 每级会从该等级的池里抽两个交易；价格与库存由附属的定价逻辑决定，与它自己的交易一致。
- `maxUses` 默认 `12`。

```zenscript
mods.retrofuture.VillagerTrades.add("minecraft:farmer/farmer", 1,
        <minecraft:emerald> * 2, <minecraft:apple> * 10);
mods.retrofuture.VillagerTrades.add("minecraft:farmer/farmer", 2,
        <minecraft:emerald>, <minecraft:apple> * 6, <minecraft:gold_ingot>, 8);
mods.retrofuture.VillagerTrades.remove("minecraft:farmer/farmer", 1, <minecraft:emerald>);
mods.retrofuture.VillagerTrades.remove("*", 0, <minecraft:emerald>, <minecraft:apple>);
mods.retrofuture.VillagerTrades.removeAll("minecraft:farmer/farmer", 3);
mods.retrofuture.VillagerTrades.removeAll("*");
```

## 10. `mods.retrofuture.WanderingTrader` — 流浪商人

```zenscript
mods.retrofuture.WanderingTrader.add(String pool, IItemStack output, IItemStack input,
        @Optional IItemStack input2, @Optional(valueLong = 12) int maxUses);
mods.retrofuture.WanderingTrader.remove(IIngredient output, @Optional IIngredient input);
mods.retrofuture.WanderingTrader.removeAll(@Optional String pool);
```

- 三个池（`pool`，大小写不敏感）：
  - `"buying"`：抽取 2 个（1.21 及以后；旧版 1 个）
  - `"special"`：抽取 1 个（1.21 起 2 个）
  - `"ordinary"`：抽取 5 个
- `remove` 作用于所有池；给出 `input` 时只删同时匹配输入的。
- `removeAll` 省略 `pool`（或传空）时清空所有池。

```zenscript
mods.retrofuture.WanderingTrader.add("ordinary", <minecraft:emerald> * 2, <minecraft:wheat> * 10);
mods.retrofuture.WanderingTrader.add("special", <minecraft:emerald>, <minecraft:pumpkin> * 4, null, 4);
mods.retrofuture.WanderingTrader.remove(<minecraft:emerald>);
mods.retrofuture.WanderingTrader.removeAll("buying");
mods.retrofuture.WanderingTrader.removeAll();
```

## 11. `mods.retrofuture.Loom` — 织布机旗帜图案

```zenscript
mods.retrofuture.Loom.add(String pattern, @Optional IIngredient item);
mods.retrofuture.Loom.remove(String pattern);
mods.retrofuture.Loom.removeAll();
```

- `pattern`：1.12.2 图案名（`creeper`、`stripe_top`）或短名（`cre`、`ts`），其他 mod 的图案也可以。
- 给出 `item` 时，该图案需要这个物品放在图案槽；不给出则进入免费列表。
- 立即生效。

```zenscript
mods.retrofuture.Loom.add("creeper");
mods.retrofuture.Loom.add("skull", <minecraft:skull>);
mods.retrofuture.Loom.remove("stripe_top");
mods.retrofuture.Loom.removeAll();
```

## 12. `mods.retrofuture.CopperWax` — 铜块涂蜡

```zenscript
mods.retrofuture.CopperWax.add(IIngredient item);
mods.retrofuture.CopperWax.remove(IIngredient item);
mods.retrofuture.CopperWax.removeAll();
```

- 除配置 `copper.waxItems` 与矿辞名 `honeycomb` 的物品外，额外让这些物品可以手动/发射器涂蜡。
- `remove` 也能移除蜂蜜块（honeycomb）；合成配方需用 CraftTweaker 自己的配方修改。
- 立即生效。

```zenscript
mods.retrofuture.CopperWax.add(<minecraft:slime_ball>);
mods.retrofuture.CopperWax.remove(<minecraft:slime_ball>);
mods.retrofuture.CopperWax.removeAll();
```

## 13. `mods.retrofuture.RawOreMachines` — 其他 mod 机器的粗矿配方

```zenscript
mods.retrofuture.RawOreMachines.remove(IIngredient raw, @Optional String mod);
mods.retrofuture.RawOreMachines.removeAll(@Optional String mod);
```

- Caves & Cliffs Backport 会在 post-init 把粗矿加工配方写入其他 mod 的机器（例如 `mekanism`、`thermalexpansion`），因此这里是在它**添加之前**移除。
- 省略 `mod` 表示所有机器；`removeAll` 省略 `mod` 表示移除全部粗矿配方。
- 立即生效（脚本执行时）。

```zenscript
mods.retrofuture.RawOreMachines.remove(<minecraft:raw_iron>, "mekanism");
mods.retrofuture.RawOreMachines.remove(<minecraft:raw_gold>);
mods.retrofuture.RawOreMachines.removeAll("thermalexpansion");
mods.retrofuture.RawOreMachines.removeAll();
```

## 14. `mods.retrofuture.ArmorTrims` — 盔甲纹饰

```zenscript
mods.retrofuture.ArmorTrims.addMaterial(String id, IIngredient item, String palette, int color);
mods.retrofuture.ArmorTrims.removeMaterial(String id);
mods.retrofuture.ArmorTrims.addPattern(String id, IItemStack template);
mods.retrofuture.ArmorTrims.removePattern(String id);
```

- `id` 必须带命名空间，如 `"mymod:ruby"`（`indexOf(':') <= 0` 会报错）。
- `addMaterial`：`item` 放在升级材料槽时使用该纹饰；`palette` 形如 `"<ns>:<path>"`，对应贴图 `<ns>:textures/trims/color_palettes/<path>.png`；`color` 为提示颜色 `0xRRGGBB`。
- `addPattern`：`template` 放在模板槽时使用该纹饰；贴图来自资源包 `<ns>:textures/trims/models/armor/<path>.png` 与 `<path>_leggings.png`。
- 立即生效（必须在首次资源加载前，脚本执行时）。
- `removeMaterial`/`removePattern` 找不到时会报错，可先 `/backporttweaks armortrims` 查看现有列表。

```zenscript
mods.retrofuture.ArmorTrims.addMaterial("mymod:ruby", <mymod:ruby>, "mymod:ruby", 0xE0115F);
mods.retrofuture.ArmorTrims.addPattern("mymod:heart", <mymod:heart_smithing_template>);
mods.retrofuture.ArmorTrims.removeMaterial("mymod:ruby");
mods.retrofuture.ArmorTrims.removePattern("mymod:heart");
```

## 15. `mods.retrofuture.WaterColors` — 生物群系水色（Update Aquatic）

```zenscript
mods.retrofuture.WaterColors.set(String biome, int water);
mods.retrofuture.WaterColors.set(String biome, int water, int fog);
mods.retrofuture.WaterColors.setFog(String biome, int fog);
```

- `biome`：生物群系 id，或 `"modid:*"` 表示该 mod 的所有生物群系（`setFog` 同样支持）。
- 颜色范围 `0x000000`–`0xFFFFFF`。
- 优先级高于配置 `water.colorOverrides` 与内置颜色；按 id 查找，脚本运行时群系不必已存在。
- 立即生效；**不是仅客户端**，请保证服务端与客户端都放同一份脚本。

```zenscript
mods.retrofuture.WaterColors.set("biomesoplenty:bayou", 0x4C6559, 0x232317);
mods.retrofuture.WaterColors.set("biomesoplenty:*", 0x3F76E4);   // 只改水色
mods.retrofuture.WaterColors.setFog("minecraft:river", 0x0A0A40);
```

---

## 16. `mods.retrofuture.LootTables` — 战利品表（现代 + 1.12.2 统一入口）

RetroFuture 的现代战利品表（数据包 `data/<ns>/loot_table/<path>.json`、模组用 `ModernLoot.registerTableSource` 注册的表）和 1.12.2 旧 `LootTable` 都通过同一套调用修改：

- 如果该 id **有现代 JSON 表**（数据包 / 模组自有表 / 用 `newTable` 新建）：直接改现代 JSON，保留表里所有现代字段（`survives_explosion`、`explosion_decay`、`match_block`、`alternatives` 等）。
- 如果该 id **只有 1.12.2 旧表**：在 `LootTableLoadEvent`（LOWEST，冻结前）修改 `LootTable` / `LootPool` / `LootEntry`。
- 每次调用会同时登记到两层，运行时按实际表类型只走其中一层，不会重复生效或重复报错。

```zenscript
mods.retrofuture.LootTables.getTable(String id) as mods.retrofuture.LootTable;
mods.retrofuture.LootTables.newTable(String id) as mods.retrofuture.LootTable;

mods.retrofuture.LootTables.removeTable(String id);
mods.retrofuture.LootTables.removeModTable(String modid);

mods.retrofuture.LootTables.removePool(String tableId, String poolName);
mods.retrofuture.LootTables.removeEntry(String tableId, String poolName, String entryName);
mods.retrofuture.LootTables.removeItem(String tableId, String poolName, IIngredient item);
mods.retrofuture.LootTables.removeItem(String tableId, String poolName, String itemId);

mods.retrofuture.LootTables.removeGlobalItem(String itemId);
mods.retrofuture.LootTables.removeGlobalItem(IIngredient item);
mods.retrofuture.LootTables.removeModItem(String modid);
mods.retrofuture.LootTables.removeModEntry(String modid);

mods.retrofuture.LootTables.dump(String tableId);
```

- `getTable(id)`：取得已有表（现代或 1.12.2）的包装，用来改池和条目。
- `newTable(id)`：新建现代表（同 id 的数据包表会被替代；旧表会被屏蔽），返回包装。
- `removeTable(id)`：删除该 id 的表，掷表时什么都不掉（1.12.2 旧表也会被清空）。
- `removeModTable(modid)`：删除命名空间为 `modid` 的所有表。
- `removePool(tableId, poolName)`：删除指定池。
- `removeEntry(tableId, poolName, entryName)`：按条目名、物品/标签 id 或子表 id 删除条目（递归处理 `children`）。
- `removeItem(...)`：删除物品条目；`IIngredient` 版本支持矿辞/通配，`String` 版本传物品 id（例如 `"minecraft:blue_dye"`，会自动匹配旧表的 `minecraft:dye`）。
- `removeGlobalItem(...)`：从**所有**表中删除该物品的条目。
- `removeModItem(modid)`：从所有表中删除 `modid` 的物品条目。
- `removeModEntry(modid)`：从所有表中删除名字（条目名、物品/标签 id、子表 id）在 `modid` 命名空间下的条目。
- `dump(tableId)`：把表的最终 JSON（1.12.2 旧表则输出池和条目列表）写入 `crafttweaker.log`。
- 全量导出：服务端命令 `/dumploot [tableId]`（权限等级 2）把每张表导出为 `Pool Name | Entry Name | Item ID | Weight` 的 Markdown 表格，同时写入服务端日志与 `<game>/retrofuturecore/dumps/dumploot.txt`（指定 `tableId` 时为 `dumploot-<tableId>.txt`）；现代表的 `alternatives` / `group` / `sequence` 会展开到子条目，1.12.2 旧表会列出 `LootEntryItem` / `LootEntryTable` / `LootEntryEmpty` 条目。数据包/模组/脚本创建的现代表输出脚本改动后的结果；模组 jar 里 RetroFuture 不参与掷取的 `data/<ns>/loot_table(s)/*.json` 也会从原文件读取导出（不应用脚本改动）。1.12.2 的旧表会枚举所有模组 `assets/<ns>/loot_tables/**.json`（包括村庄箱子、试炼密室等平时按需加载的表），导出时通过 `LootTableManager` 按需加载并应用脚本改动。该功能移植自 LootTableTweaker 的 `/dumploot`。

**命名规则**

- 池名：优先用池 JSON 的 `"name"` 字段；没有则按 1.12.2 规则：第一个池 `main`，之后 `pool1`、`pool2`…
- 条目名：可用可选的 `name` 参数指定（写入 `entry_name`）；否则按物品/标签 id（`name`）或子表 id（`value`）匹配。
- 表 id 省略命名空间时默认 `minecraft:`，大小写不敏感。

**1.12.2 旧表补充**

- 原料的堆叠数量、耐久、NBT、非耐久物品的 metadata 会自动生成 `set_count` / `set_damage` / `set_nbt` / `set_metadata`。
- 现代条件/函数名基本可直接读取；`furnace_smelt` 映射为 `smelt`，`enchanted_count_increase` 映射为 `looting_enchant`，`any_of` 映射为 `alternative`。
- 为 1.12.2 额外注册了 `minecraft:set_name`、`minecraft:set_potion`、`minecraft:survives_explosion` 序列化器。
- 1.12.2 原版没有的现代专属函数/条件（如 `set_components`、`apply_bonus`、`filtered` 等）在旧表上会记录错误并跳过该条改动。
- `removeTable` / `removeModTable` 对旧表同样生效；`addPool`/`getPool` 等按 1.12.2 池名操作。

```zenscript
// 修改现代表（也适用于 1.12.2 表）
val table = mods.retrofuture.LootTables.getTable("minecraft:chests/simple_dungeon");
val main = table.getPool("main");
main.addItemEntry(<minecraft:diamond>, 5, 0, [mods.retrofuture.LootFunctions.setCount(1, 3)],
        [mods.retrofuture.LootConditions.killedByPlayer()], "my_diamond");
main.addLootTableEntry("minecraft:chests/abandoned_mineshaft", 2);
main.setRolls(2, 4);

// 删除
mods.retrofuture.LootTables.removeItem("minecraft:chests/simple_dungeon", "main", <minecraft:iron_ingot>);
mods.retrofuture.LootTables.removeGlobalItem("minecraft:diamond");
mods.retrofuture.LootTables.removeModItem("betternether");

// 新建表
val custom = mods.retrofuture.LootTables.newTable("mymod:chests/custom");
val pool = custom.addPool("main", 1, 1, 0, 0);
pool.addItemEntry(<minecraft:apple> * 4, 10);
pool.addEmptyEntry(5);

// 查看最终结果（写入 crafttweaker.log）
mods.retrofuture.LootTables.dump("mymod:chests/custom");
```

## 17. `mods.retrofuture.LootTable` — 战利品表包装

由 `LootTables.getTable(id)` / `newTable(id)` 返回。

```zenscript
String id;                                   // 只读属性：表 id（已归一化）
mods.retrofuture.LootPool getPool(String poolName);
mods.retrofuture.LootPool addPool(String poolName,
        float minRolls, float maxRolls, float minBonusRolls, float maxBonusRolls);
void removePool(String poolName);
void clear();
void dump();
```

- `getPool`：取指定名字的池（第一个池通常是 `main`）；池不存在时会在应用阶段报错。
- `addPool`：新增一个空池，`rolls` 为 `minRolls..maxRolls`，`bonus_rolls` 为 `minBonusRolls..maxBonusRolls`（都必须 ≥ 0 且 max ≥ min；池名在表内必须唯一）。
- `removePool`：删除指定池。
- `clear`：清空所有池。
- `dump`：同 `LootTables.dump(id)`。

```zenscript
val t = mods.retrofuture.LootTables.getTable("minecraft:chests/igloo_chest");
val p = t.getPool("main");
p.setRolls(3, 5);
t.removePool("pool1");
```

## 18. `mods.retrofuture.LootPool` — 战利品池包装

由 `LootTable.getPool(name)` / `addPool(...)` 返回。

```zenscript
void addItemEntry(IItemStack stack, int weight, @Optional String name);
void addItemEntry(IItemStack stack, int weight, int quality, @Optional String name);
void addItemEntry(IItemStack stack, int weight, int quality, IData[] functions, IData[] conditions, @Optional String name);

void addLootTableEntry(String tableName, int weight, @Optional String name);
void addLootTableEntry(String tableName, int weight, int quality, @Optional String name);
void addLootTableEntry(String tableName, int weight, int quality, IData[] conditions, @Optional String name);

void addEmptyEntry(int weight, @Optional String name);
void addEmptyEntry(int weight, int quality, @Optional String name);
void addEmptyEntry(int weight, int quality, IData[] conditions, @Optional String name);

void removeEntry(String entryName);
void clearEntries();
void addConditions(IData[] conditions);
void clearConditions();
void setRolls(float minRolls, float maxRolls);
void setBonusRolls(float minBonusRolls, float maxBonusRolls);
```

- `addItemEntry`：
  - `stack` 的 id 使用现代 id（`Components.modernId`，如 `<minecraft:dye:8>` → `minecraft:blue_dye`）。
  - 堆叠数量 > 1、有耐久损耗、有 NBT 时，若 `functions` 未显式包含 `set_count` / `set_damage` / `set_nbt`，会自动追加对应函数。
  - 1.12.2 旧表上还会为带 metadata 的非耐久物品自动追加 `set_metadata`。
- `addLootTableEntry`：引用另一张表，`tableName` 省略命名空间时默认 `minecraft:`；旧表上会自动映射回 1.12.2 表 id。
- `addEmptyEntry`：不产出任何物品的权重条目。
- `name`（可选）：条目的 `entry_name`，同一池内不可重名（否则报错并跳过）；不指定时用物品/表 id。
- `removeEntry`：按条目名、物品/标签 id 或子表 id 删除（1.12.2 旧表同样支持现代 id 解析）。
- `clearEntries`：清空池内所有条目。
- `addConditions` / `clearConditions`：追加/清空池级条件。
- `setRolls` / `setBonusRolls`：设置池的抽取次数 / 每点幸运增加的次数（min ≥ 0，max ≥ min）。

```zenscript
val pool = mods.retrofuture.LootTables.getTable("minecraft:chests/simple_dungeon").getPool("main");
pool.addItemEntry(<minecraft:diamond>, 5, 0,
        [mods.retrofuture.LootFunctions.setCount(1, 3), mods.retrofuture.LootFunctions.smelt()],
        [mods.retrofuture.LootConditions.randomChance(0.5)],
        "rare_diamond");
pool.addLootTableEntry("minecraft:chests/abandoned_mineshaft", 2);
pool.addEmptyEntry(10, 0, [mods.retrofuture.LootConditions.survivesExplosion()]);
pool.addConditions([mods.retrofuture.LootConditions.killedByPlayer()]);
pool.setRolls(2, 4);
pool.setBonusRolls(0, 1);
pool.removeEntry("rare_diamond");
pool.clearConditions();
pool.clearEntries();
```

## 19. `mods.retrofuture.LootConditions` — 条件工厂

返回 `IData`（JSON 风格 map），可直接放进 `IData[] conditions`，也可以嵌套组合。

```zenscript
IData randomChance(float chance);
IData randomChanceWithLooting(float chance, float multiplier);
IData killedByPlayer();
IData killedByNonPlayer();
IData survivesExplosion();
IData inverted(IData condition);
IData anyOf(IData[] conditions);
IData allOf(IData[] conditions);
IData json(String json);
```

| 方法 | 生成的 JSON | 说明 |
| --- | --- | --- |
| `randomChance(chance)` | `minecraft:random_chance` | 按概率 `chance`（0–1）通过 |
| `randomChanceWithLooting(chance, multiplier)` | `minecraft:random_chance_with_looting` | 概率 `chance + multiplier * 抢夺等级` |
| `killedByPlayer()` | `minecraft:killed_by_player` | 被玩家击杀 |
| `killedByNonPlayer()` | `minecraft:killed_by_player` + `inverse: true` | 非玩家击杀 |
| `survivesExplosion()` | `minecraft:survives_explosion` | 未被爆炸摧毁 |
| `inverted(condition)` | `minecraft:inverted` | 条件取反 |
| `anyOf(conditions)` | `minecraft:any_of` | 任意一个满足（1.12.2 映射为 `alternative`） |
| `allOf(conditions)` | `minecraft:all_of` | 全部满足 |
| `json(json)` | 原样解析 | 读取一段 JSON（对象或数组） |

其他现代条件（`entity_properties`、`match_tool`、`block_state_property`、`table_bonus` 等）可以直接写 map 字面量：

```zenscript
val cond = {"condition": "minecraft:random_chance", "chance": 0.25};
val any = mods.retrofuture.LootConditions.anyOf([
        mods.retrofuture.LootConditions.killedByPlayer(),
        mods.retrofuture.LootConditions.randomChance(0.1)
]);
```

## 20. `mods.retrofuture.LootFunctions` — 函数工厂

返回 `IData`，可直接放进 `IData[] functions`。

```zenscript
IData setCount(int count);
IData setCount(float min, float max);
IData setDamage(float damage);
IData setDamage(float min, float max);
IData setName(String name);
IData setNBT(IData tag);
IData enchantRandomly(@Optional String[] enchantments);
IData enchantWithLevels(float min, float max, boolean treasure);
IData enchantWithLevels(float min, float max);
IData lootingEnchantBonus(float min, float max, @Optional(valueLong = 0) int limit);
IData smelt();
IData setPotion(String id);
IData json(String json);
```

| 方法 | 生成的 JSON | 说明 |
| --- | --- | --- |
| `setCount(count)` / `setCount(min, max)` | `minecraft:set_count` | 设置数量 |
| `setDamage(damage)` / `setDamage(min, max)` | `minecraft:set_damage` | 设置耐久比例：`1` 全新、`0` 完全损坏 |
| `setName(name)` | `minecraft:set_name` | 设置自定义名称 |
| `setNBT(tag)` | `minecraft:set_nbt` | 写入 NBT（1.13–1.20.4 写法，JSON 风格 map） |
| `enchantRandomly(enchantments)` | `minecraft:enchant_randomly` | 随机附魔；省略列表表示任意可附魔 |
| `enchantWithLevels(min, max, treasure)` | `minecraft:enchant_with_levels` | 按等级范围附魔，`treasure` 是否允许宝藏附魔 |
| `lootingEnchantBonus(min, max, limit)` | `minecraft:enchanted_count_increase` | 每级抢夺增加 `min..max` 个，`limit` 为上限（0 = 不限；1.12.2 映射为 `looting_enchant`） |
| `smelt()` | `minecraft:furnace_smelt` | 熔炉烧炼结果（1.12.2 映射为 `smelt`） |
| `setPotion(id)` | `minecraft:set_potion` | 设置药水类型，例如 `"minecraft:healing"` |
| `json(json)` | 原样解析 | 读取一段 JSON（对象或数组） |

其他函数（`explosion_decay`、`apply_bonus`、`set_components`、`set_lore`、`exploration_map` 等）可以直接写 map 字面量：

```zenscript
val fn = {"function": "minecraft:set_lore", "lore": ["第一行", "第二行"]};
val decay = {"function": "minecraft:explosion_decay"};
```

---

## 附：完整脚本示例

```zenscript
import mods.retrofuture.Stonecutter;
import mods.retrofuture.VillagerTrades;
import mods.retrofuture.WaterColors;
import mods.retrofuture.LootTables;
import mods.retrofuture.LootConditions;
import mods.retrofuture.LootFunctions;

// 切石机
Stonecutter.add(<minecraft:stone_slab> * 2, <minecraft:stone>);

// 村民交易
VillagerTrades.add("minecraft:farmer/farmer", 1, <minecraft:emerald> * 2, <minecraft:apple> * 10);

// 水色（服务端 + 客户端都要放）
WaterColors.set("biomesoplenty:bayou", 0x4C6559, 0x232317);

// 战利品表：现代表与 1.12.2 旧表都适用
val main = LootTables.getTable("minecraft:chests/simple_dungeon").getPool("main");
main.addItemEntry(<minecraft:diamond>, 5, 0,
        [LootFunctions.setCount(1, 3)],
        [LootConditions.killedByPlayer()],
        "my_diamond");
main.setRolls(2, 4);
LootTables.dump("minecraft:chests/simple_dungeon");
```
