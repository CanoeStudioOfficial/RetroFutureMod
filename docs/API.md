# RetroFuture Java API 方法文档

本文件记录 `retrofuturecore/api` 统一公共 API 的全部可调用方法、命名对照与调用示例。
API 类已对齐高版本 Minecraft（Mojang 原版）类名，旧类保留为 `@Deprecated` 转发/基类。
同步规则见 `CODEPATH.md` P15；CraftTweaker 脚本方法见 `docs/CRAFTTWEAKER.md`。


> 注意：大洗牌后所有模块共用 modid/命名空间 `retrofuturecore`，`RetroFutureApi` 的模块常量与 `ModIds` 模块键不再作为注册命名空间使用；`RetroFutureContent` 的 `*s()` / `*s(modid)` 过滤在统一命名空间下等价于查看全部本 mod 内容。

---

## 0. 命名对照（新类 ← 旧 `@Deprecated` 类）

| 新 API 类（高版本名） | 旧类 | 对应物品 / 说明 |
| --- | --- | --- |
| `SpearItem` | `Spears` | 1.21.11 长矛（七档内置 + 自定义） |
| `TridentItem` | `Tridents` | 三叉戟（1.14.4 `TridentItem`） |
| `MaceItem` | `Maces` | 重锤（1.21） |
| `CrossbowItem` | `Crossbows` | 弩（1.14） |
| `BundleItem` | `Bundles` | 收纳袋（`BundleItem`） |
| `SpyglassItem` | `Spyglasses` | 望远镜 |
| `InstrumentItem` | `Horns` | 山羊角（1.19 `InstrumentItem`） |
| `BrushItem` | `Brushes` | 刷子（`BrushItem`） |
| `WindChargeItem` | `WindCharges` | 风弹 |
| `AnimalArmorItem` | `WolfArmors` | 狼铠（1.20.5 `AnimalArmorItem`） |
| `HarnessItem` | `Harnesses` | 快乐恶魂背带（1.21.6） |
| `NautilusArmorItem` | `NautilusArmors` | 鹦鹉螺铠（1.21.11） |
| `OminousBottleItem` | `OminousBottles` | 难寻之瓶（1.21） |
| `IceBallItem` | `IceBalls` | 冰球（26.4 `IceBallItem`） |
| `CompassItem` | `LodestoneCompasses` | 磁石罗盘（高版本由 `CompassItem` 承担） |
| `RecoveryCompassItem` | `RecoveryCompasses` | 回溯罗盘（1.19） |
| `OnAStickItem` | `WarpedFungusOnASticks` | 诡异菌钓竿（`OnAStickItem`） |
| `GlowItemFrameItem` | `GlowItemFrames` | 发光物品展示框 |
| `PotterySherdItem` | `PotterySherds` | 陶片 |
| `SmithingTemplateItem` | `TrimTemplates` | 纹饰锻造模板（`SmithingTemplateItem`） |
| `PiglinHeadItem` | `PiglinHeads` | 猪灵头颅（方块附属物品） |
| `DecoratedPotItem` | `DecoratedPots` | 饰纹陶罐（方块附属物品） |
| `CopperGolemStatueItem` | `CopperGolemStatues` | 铜傀儡雕像（方块附属物品） |
| `CopperChestItem` | `CopperChests` | 铜箱（方块附属物品） |
| `RecordItem` | `MusicDiscs` / `MusicDiscItem` | 唱片，注册静态方法合并进 `RecordItem` |

其余模块门面（`CoreApi`、`BuzzyBeesApi`、`CavesAndCliffsApi`、`GameDropsApi`、`NetherUpdateApi`、`WildUpdateApi`、`TrailsAndTalesApi`、`TrickyTrialsApi`、`UpdateAquaticApi`、`VillageAndPillageApi`）、`RetroFutureApi`、`ModernContent`、`ModernContentClient` 及 `api.bee`、`api.trial` 名称保持不变。

---

## 1. 通用约定

1. **注册时机**：物品注册在 `RegistryEvent.Register<Item>`（方块附属物品先用 `registerBlock` 注册方块到 `RegistryEvent.Register<Block>`，再 `register` 注册物品）；双端都要执行；早于 `ModelRegistryEvent`。
2. **模块开关**：对应模块在配置中关闭时，`register(...)` 记录警告并返回 `null`。
3. **重名保护**：与内置保留名冲突或重复注册同一 id 时抛 `IllegalArgumentException`。
4. **模型**：除特殊说明外，注册时自动调用 `ModernContent.model(item, 0, id)`，由客户端 `ModernContentClient` 在 `ModelRegistryEvent` 挂模型；模型文件放在调用方命名空间：
   `assets/<namespace>/models/item/<path>.json`。
5. **查询方法**：`builtIn(...)` 取内置、`custom()` 取自定义（按注册顺序不可变快照）、`all()` 取内置 + 自定义列表、`isXxx(ItemStack)` 判定。
6. **性能**：`all()` 每次调用构建小列表快照，仅适合注册/模型阶段或低频查询；热路径使用 `isXxx(ItemStack)`、`enabled()`、`BundleItem.isEmpty()`。
7. **旧类**：旧 API 类均可继续编译调用（静态方法通过继承/显式转发暴露）；新代码请用新类名。

---

## 2. 物品 API 方法

### 2.1 SpearItem（旧 Spears）
- `enabled()` → boolean：长矛流是否启用
- `builtIn(SpearTier tier)` → ItemSpear：内置长矛（关闭时 null）
- `builtIn()` → Map<SpearTier, ItemSpear>
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, SpearTier template, Supplier<Object> repair)` → ItemSpear
- `custom()` → Map<ResourceLocation, Custom>（Custom 含 id、item、template）
- `all()` → List<ItemSpear>
- `isSpear(ItemStack stack)` → boolean
- `tierOf(ItemStack stack)` → SpearTier（非长矛 null）
- 模型：`<path>.json`、`<path>_in_hand.json`（两者缺一警告并保持原模型）

示例：
```java
ItemSpear spear = SpearItem.register(event, new ResourceLocation("mymod", "ruby_spear"),
        SpearTier.DIAMOND, () -> "gemRuby");
```

### 2.2 TridentItem（旧 Tridents）
- `enabled()` → boolean
- `builtIn()` → ItemTrident
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemTrident
- `custom()` → Map<ResourceLocation, ItemTrident>
- `all()` → List<ItemTrident>
- `isTrident(ItemStack stack)` → boolean
- 模型：`<path>.json`、`<path>_in_hand.json`、`<path>_throwing.json`（可选）；复用内置三叉戟数值与附魔

### 2.3 MaceItem（旧 Maces）
- `enabled()` → boolean
- `builtIn()` → ItemMace
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemMace
- `custom()` → Map<ResourceLocation, ItemMace>
- `all()` → List<ItemMace>
- `isMace(ItemStack stack)` → boolean
- 模型：`<path>.json`（标准物品模型，参考内置 `mace.json`）

### 2.4 CrossbowItem（旧 Crossbows）
- `enabled()` → boolean
- `builtIn()` → ItemCrossbow
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemCrossbow
- `custom()` → Map<ResourceLocation, ItemCrossbow>
- `all()` → List<ItemCrossbow>
- `isCrossbow(ItemStack stack)` → boolean
- 模型：`<path>.json`，overrides 使用谓词键 `retrofuturevillageandpillage:pulling`、`:pull`、`:charged`、`:firework`；烘焙模型自动包 `SeamlessItemModel`

### 2.5 BundleItem（旧 Bundles）
- `enabled()` → boolean
- `builtIn()` → ItemBundle（普通内置收纳袋）
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemBundle
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, @Nullable EnumDyeColor color)` → ItemBundle
- `custom()` → Map<ResourceLocation, ItemBundle>
- `isEmpty()` → boolean（零分配检查，热路径用）
- `all()` → List<ItemBundle>
- `isBundle(ItemStack stack)` → boolean
- 模型：`<path>.json`、`<path>_open_back.json`、`<path>_open_front.json`

### 2.6 SpyglassItem（旧 Spyglasses）
- `enabled()` → boolean
- `builtIn()` → ItemSpyglass
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemSpyglass
- `custom()` → Map<ResourceLocation, ItemSpyglass>
- `all()` → List<ItemSpyglass>
- `isSpyglass(ItemStack stack)` → boolean
- 模型：`<path>.json`、`<path>_in_hand.json`

### 2.7 InstrumentItem（旧 Horns）
- `enabled()` → boolean
- `builtIn()` → ItemGoatHorn
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemGoatHorn（参数类型为 `RegistryEvent.Register<Item>`）
- `custom()` → Map<ResourceLocation, ItemGoatHorn>
- `all()` → List<ItemGoatHorn>
- `isHorn(ItemStack stack)` → boolean
- 模型：`<path>.json`，overrides 谓词 `tooting`；客户端自动加 `tooting` 属性

### 2.8 BrushItem（旧 Brushes）
- `enabled()` → boolean
- `builtIn()` → ItemBrush
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemBrush（使用内置通用刷拭音效）
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent generic)` → ItemBrush
- `custom()` → Map<ResourceLocation, ItemBrush>
- `all()` → List<ItemBrush>
- `isBrush(ItemStack stack)` → boolean
- 模型：`<path>.json`，overrides 谓词 `brushing`；第一人称刷拭动作对自定义刷子生效

### 2.9 WindChargeItem（旧 WindCharges）
- `enabled()` → boolean
- `builtIn()` → ItemWindCharge
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemWindCharge（同时注册发射器发射行为）
- `custom()` → Map<ResourceLocation, ItemWindCharge>
- `all()` → List<ItemWindCharge>
- `isWindCharge(ItemStack stack)` → boolean
- 模型：`<path>.json`

### 2.10 AnimalArmorItem（旧 WolfArmors）
- `enabled()` → boolean
- `builtIn()` → ItemWolfArmor
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemWolfArmor
- `custom()` → Map<ResourceLocation, ItemWolfArmor>
- `all()` → List<ItemWolfArmor>
- `isWolfArmor(ItemStack stack)` → boolean
- 模型：`<path>.json`，overrides 谓词 `retrofuturetrailsandtales:dyed`；自动加 `dyed` 属性与物品颜色处理器

### 2.11 HarnessItem（旧 Harnesses）
- `enabled()` → boolean
- `builtIn(EnumDyeColor color)` → ItemHarness
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, EnumDyeColor color)` → ItemHarness
- `custom()` → Map<ResourceLocation, ItemHarness>
- `all()` → List<ItemHarness>
- `isHarness(ItemStack stack)` → boolean
- 模型：`<path>.json`；背带颜色由 `color` 决定恶魂外观

### 2.12 NautilusArmorItem（旧 NautilusArmors）
- `enabled()` → boolean
- `builtIn(NautilusArmorTier tier)` → ItemNautilusArmor
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, NautilusArmorTier template)` → ItemNautilusArmor
- `custom()` → Map<ResourceLocation, ItemNautilusArmor>
- `all()` → List<ItemNautilusArmor>
- `isNautilusArmor(ItemStack stack)` → boolean
- 模型：`<path>.json`；防护与穿戴贴图沿用模板档位

### 2.13 OminousBottleItem（旧 OminousBottles）
- `enabled()` → boolean
- `builtIn()` → ItemOminousBottle
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemOminousBottle
- `custom()` → Map<ResourceLocation, ItemOminousBottle>
- `all()` → List<ItemOminousBottle>
- `isOminousBottle(ItemStack stack)` → boolean
- 模型：`<path>.json`，metadata 0–4 共用同一模型

### 2.14 IceBallItem（旧 IceBalls）
- `enabled()` → boolean
- `builtIn()` → ItemIceBall
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemIceBall
- `custom()` → Map<ResourceLocation, ItemIceBall>
- `all()` → List<ItemIceBall>
- `isIceBall(ItemStack stack)` → boolean
- 模型：`<path>.json`

### 2.15 CompassItem（旧 LodestoneCompasses）
- `enabled()` → boolean
- `builtIn()` → ItemLodestoneCompass
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemLodestoneCompass
- `custom()` → Map<ResourceLocation, ItemLodestoneCompass>
- `all()` → List<ItemLodestoneCompass>
- `isLodestoneCompass(ItemStack stack)` → boolean
- 模型：`<path>.json`，overrides 谓词 `angle`；客户端自动加 `angle` 属性

### 2.16 RecoveryCompassItem（旧 RecoveryCompasses）
- `enabled()` → boolean
- `builtIn()` → Item
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → Item
- `custom()` → Map<ResourceLocation, Item>
- `all()` → List<Item>
- `isRecoveryCompass(ItemStack stack)` → boolean（零分配判定）
- 模型：`<path>.json`，overrides 谓词 `angle`；客户端自动加 `angle` 属性

### 2.17 OnAStickItem（旧 WarpedFungusOnASticks）
- `enabled()` → boolean
- `builtIn()` → ItemWarpedFungusOnAStick
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemWarpedFungusOnAStick
- `custom()` → Map<ResourceLocation, ItemWarpedFungusOnAStick>
- `addAllTo(Collection<? super ItemWarpedFungusOnAStick> out)` → void（零列表分配，目标集合收集）
- `all()` → List<ItemWarpedFungusOnAStick>
- `isWarpedFungusOnAStick(ItemStack stack)` → boolean
- 模型：`<path>.json`；自定义钓竿自动参与驾驭、加速与炽足兽引诱

### 2.18 GlowItemFrameItem（旧 GlowItemFrames）
- `enabled()` → boolean
- `builtIn()` → ItemGlowItemFrame
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → ItemGlowItemFrame
- `custom()` → Map<ResourceLocation, ItemGlowItemFrame>
- `all()` → List<ItemGlowItemFrame>
- `isGlowItemFrame(ItemStack stack)` → boolean
- 模型：`<path>.json`；放置出的展示框会掉落/被选取为同一自定义物品

### 2.19 PotterySherdItem（旧 PotterySherds）
- `ORE` = `"potterySherd"`
- `register(RegistryEvent.Register<Item> event, ResourceLocation id)` → Item（默认 uncommon）
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, EnumRarity rarity)` → Item
- `custom()` → Map<ResourceLocation, Item>
- `all()` → List<Item>
- `isSherd(ItemStack stack)` → boolean
- 模型：`<path>.json`；自动加入 `potterySherd` 矿辞

### 2.20 SmithingTemplateItem（旧 TrimTemplates）
- `register(RegistryEvent.Register<Item> event, ResourceLocation patternId)` → ItemTrimTemplate
- `register(RegistryEvent.Register<Item> event, ResourceLocation patternId, boolean decal)` → ItemTrimTemplate
- `custom()` → Map<ResourceLocation, ItemTrimTemplate>
- `isTrimTemplate(ItemStack stack)` → boolean
- 物品 id 为 `<namespace>:<path>_armor_trim_smithing_template`，同时注册 `ArmorTrims` 图案与 `armorTrimTemplate` 矿辞
- 资源：`assets/<ns>/textures/trims/models/armor/<path>[_leggings].png`、物品模型 `<path>_armor_trim_smithing_template.json`；语言键 `trim_pattern.<ns>.<path>`

### 2.21 PiglinHeadItem（旧 PiglinHeads）
- `enabled()` → boolean
- `builtIn()` → ItemPiglinHead
- `registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockPiglinHead block)` → BlockPiglinHead
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockPiglinHead block)` → ItemPiglinHead
- `custom()` → Map<ResourceLocation, ItemPiglinHead>
- `all()` → List<ItemPiglinHead>
- `isPiglinHead(ItemStack stack)` → boolean
- 方块须先以同一 id 注册；物品自动设 TEISR、发射器佩戴行为；模型 `<path>.json`（`builtin/entity`）

### 2.22 DecoratedPotItem（旧 DecoratedPots）
- `enabled()` → boolean
- `builtIn()` → ItemDecoratedPot
- `registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockDecoratedPot block)` → BlockDecoratedPot
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockDecoratedPot block)` → ItemDecoratedPot
- `custom()` → Map<ResourceLocation, ItemDecoratedPot>
- `all()` → List<ItemDecoratedPot>
- `isDecoratedPot(ItemStack stack)` → boolean
- 方块须先以同一 id 注册；物品自动设 TEISR；模型 `<path>.json`

### 2.23 CopperGolemStatueItem（旧 CopperGolemStatues）
- `enabled()` → boolean
- `builtIn(boolean waxed, int stage)` → ItemCopperGolemStatue（stage 0–3）
- `registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockCopperGolemStatue block)` → BlockCopperGolemStatue
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockCopperGolemStatue block)` → ItemCopperGolemStatue
- `custom()` → Map<ResourceLocation, ItemCopperGolemStatue>
- `all()` → List<ItemCopperGolemStatue>
- `isCopperGolemStatue(ItemStack stack)` → boolean
- 模型：`<path>.json` 与各非站立 pose 的 `<path>_<pose>.json`（metadata = pose ordinal）

### 2.24 CopperChestItem（旧 CopperChests）
- `enabled()` → boolean
- `builtIn(boolean waxed, int stage)` → ItemCopperChest
- `registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockCopperChest block)` → BlockCopperChest
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockCopperChest block)` → ItemCopperChest
- `custom()` → Map<ResourceLocation, ItemCopperChest>
- `all()` → List<ItemCopperChest>
- `isCopperChest(ItemStack stack)` → boolean
- 模型：`<path>.json`（`builtin/entity`）；铜氧化/打蜡转换仍落到内置铜制品表

### 2.25 RecordItem（旧 MusicDiscs / MusicDiscItem）
- 构造：`RecordItem(String recordName, SoundEvent music, int comparatorSignal, @Nullable EnumRarity rarity)`
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song, int comparatorSignal)` → RecordItem（默认 rare）
- `register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song, int comparatorSignal, @Nullable EnumRarity rarity)` → RecordItem
- `all()` → Map<ResourceLocation, RecordItem>
- `isRecord(ItemStack stack)` → boolean
- 实例方法（继承自 `MusicDiscItem`）：`comparatorSignal()` → int、`music()` → SoundEvent、`getRarity(ItemStack)` → EnumRarity
- 描述行语言键 `item.record.<path>.desc`；物品模型 `<path>.json`；`song` 建议用 `ModernContent.sound(modid, name)` 创建

示例：
```java
SoundEvent song = ModernContent.sound("mymod", "music_disc.ruby");
RecordItem disc = RecordItem.register(event, new ResourceLocation("mymod", "ruby_disc"), song, 12);
```

---

## 3. ModernContent（高版本内容统一注册）

- `<B extends Block> B block(IForgeRegistry<Block> registry, ResourceLocation id, B block, @Nullable String tool)`：命名、翻译键 `<modid>.<path>`、采集工具、注册并记录方块
- `ItemBlock registerBlockItem(IForgeRegistry<Item> registry, Block block)`：为方块注册默认 `ItemBlock`
- `<I extends Item> I blockItem(IForgeRegistry<Item> registry, Block block, I item)`：为方块注册指定物品（同位 id、创造标签、meta 0 模型）
- `<I extends Item> I item(IForgeRegistry<Item> registry, ResourceLocation id, I item)`：命名、翻译键、创造标签、注册并挂 meta 0 模型
- `void model(Item item, int meta, ResourceLocation model)`：登记客户端模型请求
- `Map<Item, Map<Integer, ResourceLocation>> itemModels()`：全部模型请求
- `List<Block> blocks()`：全部已注册方块
- `void multipart(Block block)` / `List<Block> multipartBlocks()`：多方块 blockstate 只映射到 `multipart`
- `void ignoreProperties(Block block, IProperty<?>... properties)` / `Map<Block, IProperty<?>[]> ignoredProperties()`：忽略 blockstate 属性
- `SoundEvent sound(String modId, String name)`：取得/创建音效事件 `<modId>:<name>`，由内部 `Events` 在 `RegistryEvent.Register<SoundEvent>` 自动注册
- `SoundType soundType(String modId, String name, float volume, float pitch)`：五个基础音效组成音效类型
- 客户端自动装配：`ModernContentClient.registerModels(ModelRegistryEvent)` 为 `itemModels()`、`ignoredProperties()`、`multipartBlocks()` 设置模型与 state mapper

示例：
```java
@SubscribeEvent
public static void registerBlocks(RegistryEvent.Register<Block> event) {
    ModernContent.block(event.getRegistry(), new ResourceLocation("mymod", "ruby_block"), new Block(Material.IRON), "pickaxe");
}
@SubscribeEvent
public static void registerItems(RegistryEvent.Register<Item> event) {
    Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("mymod", "ruby_block"));
    ModernContent.registerBlockItem(event.getRegistry(), block);
}
```

---

## 4. 模块门面方法

### 4.1 RetroFutureApi
- 常量：`CORE`、`BUZZY_BEES`、`CAVES_AND_CLIFFS`、`GAME_DROPS`、`NETHER_UPDATE`、`WILD_UPDATE`、`TRAILS_AND_TALES`、`TRICKY_TRIALS`、`UPDATE_AQUATIC`、`VILLAGE_AND_PILLAGE`
- `version()` → String

### 4.2 CoreApi
- `version()` → String
- `registerLootFunction(String name, ModernLoot.Function function)`
- `registerLootCondition(String name, ModernLoot.Condition condition)`
- `registerLootTableSource(ModernLoot.TableSource source)`
- `hasModernLootTable(String id)` → boolean
- `modernLootTable(String id)` → JsonObject
- `rollLootTable(WorldServer world, String id, Random random, float luck)` → List<ItemStack>
- `editLootTable(String tableId, LootTableTweaks.Edit edit)`
- `editAllLootTables(LootTableTweaks.Edit edit)`
- `createLootTable(String tableId)`
- `removeLootTable(String tableId)`
- `removeModLootTables(String modid)`
- `isLootTableRemoved(String id)` → boolean
- `addSmithingUpgrade(Item base, @Nullable Ingredient addition, ItemStack result, String source)`
- `removeSmithingUpgrades(String source)`
- `smithingUpgrades()` → List<SmithingUpgrades.Upgrade>
- `registerMusicDisc(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song, int comparatorSignal)` → RecordItem
- `registerMusicDisc(..., @Nullable EnumRarity rarity)` → RecordItem
- `musicDiscs()` → Map<ResourceLocation, RecordItem>

### 4.3 BuzzyBeesApi
- `addFlower(Predicate<IBlockState>)` / `addFlowerItem(Predicate<ItemStack>)` / `addGrowable(Predicate<IBlockState>)` / `addGrower(Function<IBlockState, IBlockState>)`
- `isFlower(IBlockState)` / `isFlowerItem(ItemStack)` / `grow(IBlockState)`
- `addNestTree(Predicate<IBlockState>)` / `setNestChance(Biome, float)` / `isNestTree(IBlockState)` / `nestChance(Biome, boolean)`
- `addSmokeSource(Predicate<IBlockState>)` / `isSmokeSource(IBlockState)` / `isSmokey(World, BlockPos)`

### 4.4 CavesAndCliffsApi
- `minY(World)` / `maxY(World)` / `topY(World)` → int
- `isExtended(World)` / `isTall(World)` → boolean
- `surfaceHeight(int)` → int
- `spyglass()` → ItemSpyglass；`registerSpyglass(RegistryEvent.Register<Item>, ResourceLocation)` → ItemSpyglass
- `glowItemFrame()` → ItemGlowItemFrame；`registerGlowItemFrame(RegistryEvent.Register<Item>, ResourceLocation)` → ItemGlowItemFrame

### 4.5 GameDropsApi
- `addStripping(Map<Block, Block> pairs)` / `addStrippingRule(Function<IBlockState, IBlockState>)` / `stripped(IBlockState)`
- `iceBall()` → ItemIceBall；`registerIceBall(RegistryEvent.Register<Item>, ResourceLocation)` → ItemIceBall

### 4.6 NetherUpdateApi
- `kind(Biome)` → NetherBiomes.Kind；`biome(NetherBiomes.Kind)` → Biome；`kindAt(World, BlockPos)` → NetherBiomes.Kind；`isActive(World)` → boolean；`setFogSource(WorldProviderNether.FogSource)`
- `lodestoneCompass()` → ItemLodestoneCompass；`registerLodestoneCompass(RegistryEvent.Register<Item>, ResourceLocation)` → ItemLodestoneCompass
- `warpedFungusOnAStick()` → ItemWarpedFungusOnAStick；`registerWarpedFungusOnAStick(RegistryEvent.Register<Item>, ResourceLocation)` → ItemWarpedFungusOnAStick

### 4.7 WildUpdateApi
- `createGoatHorn(boolean screaming, UUID goat)` → ItemStack；`dropGoatHorn(EntityLivingBase, boolean)` → EntityItem；`isSculkReplaceable(IBlockState, boolean)` → boolean
- `goatHorn()` → ItemGoatHorn；`registerGoatHorn(RegistryEvent.Register<Item>, ResourceLocation)` → ItemGoatHorn
- `recoveryCompass()` → Item；`registerRecoveryCompass(RegistryEvent.Register<Item>, ResourceLocation)` → Item

### 4.8 TrailsAndTalesApi
- `setSignColor(TileEntitySign, boolean front, EnumDyeColor)` / `setSignGlowing(TileEntitySign, boolean, boolean)` / `setSignWaxed(TileEntitySign, boolean)` → boolean
- `isHeadBlock(IBlockState)` / `isHeadItem(ItemStack)` → boolean
- `setWolfArmorColor(ItemStack, int rgb)`；`addWolfSpawns(Biome)`；`addCamelSpawns(Biome)`
- `brush()` → ItemBrush；`registerBrush(RegistryEvent.Register<Item>, ResourceLocation)` → ItemBrush
- `wolfArmor()` → ItemWolfArmor；`registerWolfArmor(RegistryEvent.Register<Item>, ResourceLocation)` → ItemWolfArmor
- `decoratedPot()` → ItemDecoratedPot；`registerDecoratedPot(RegistryEvent.Register<Item>, ResourceLocation, BlockDecoratedPot)` → ItemDecoratedPot
- `piglinHead()` → ItemPiglinHead；`registerPiglinHead(RegistryEvent.Register<Item>, ResourceLocation, BlockPiglinHead)` → ItemPiglinHead
- `registerPotterySherd(RegistryEvent.Register<Item>, ResourceLocation)` → Item
- `registerTrimTemplate(RegistryEvent.Register<Item>, ResourceLocation patternId)` / `(..., boolean decal)` → ItemTrimTemplate

### 4.9 TrickyTrialsApi
- 试炼密室：`registerSpawnerConfig(ResourceLocation, JsonObject)`、`registerLootTable(ResourceLocation, JsonObject)`、`addChamberRules(String, JsonObject)`、`hasSpawnerConfig(String)` → boolean、`problems()` → List<String>
- 长矛：`spear(SpearTier)` → ItemSpear、`spears()` → Map<SpearTier, ItemSpear>、`registerSpear(RegistryEvent.Register<Item>, ResourceLocation, SpearTier, Supplier<Object>)` → ItemSpear
- 重锤：`mace()` → ItemMace、`registerMace(RegistryEvent.Register<Item>, ResourceLocation)` → ItemMace
- 收纳袋：`bundle()` → ItemBundle、`registerBundle(RegistryEvent.Register<Item>, ResourceLocation)`、`registerBundle(..., @Nullable EnumDyeColor)`
- 风弹：`windCharge()` → ItemWindCharge、`registerWindCharge(RegistryEvent.Register<Item>, ResourceLocation)` → ItemWindCharge
- 难寻之瓶：`ominousBottle()` → ItemOminousBottle、`registerOminousBottle(RegistryEvent.Register<Item>, ResourceLocation)` → ItemOminousBottle
- 背带：`harness(EnumDyeColor)` → ItemHarness、`registerHarness(RegistryEvent.Register<Item>, ResourceLocation, EnumDyeColor)` → ItemHarness
- 鹦鹉螺铠：`nautilusArmor(NautilusArmorTier)` → ItemNautilusArmor、`registerNautilusArmor(RegistryEvent.Register<Item>, ResourceLocation, NautilusArmorTier)` → ItemNautilusArmor
- 铜制品：`copperChest(boolean waxed, int stage)` → ItemCopperChest、`registerCopperChest(RegistryEvent.Register<Item>, ResourceLocation, BlockCopperChest)` → ItemCopperChest、`copperGolemStatue(boolean, int)` → ItemCopperGolemStatue、`registerCopperGolemStatue(RegistryEvent.Register<Item>, ResourceLocation, BlockCopperGolemStatue)` → ItemCopperGolemStatue
- 陶片 / 纹饰模板：`registerPotterySherd(RegistryEvent.Register<Item>, ResourceLocation)` → Item；`registerTrimTemplate(RegistryEvent.Register<Item>, ResourceLocation[, boolean decal])` → ItemTrimTemplate

### 4.10 UpdateAquaticApi
- `enabled()` → boolean
- `trident()` → ItemTrident；`tridentType()` → EnumEnchantmentType
- `loyalty()` / `riptide()` / `impaling()` / `channeling()` → EnchantmentTrident
- `loyaltyLevel(ItemStack)` / `riptideLevel(ItemStack)` / `impalingLevel(ItemStack)` / `channelingLevel(ItemStack)` → int
- `tridentDamage(Entity trident, Entity thrower)` → DamageSource
- `registerTrident(RegistryEvent.Register<Item>, ResourceLocation)` → ItemTrident；`isTrident(ItemStack)` → boolean

### 4.11 VillageAndPillageApi
- `addGossip(EntityVillager, UUID, GossipType, int)`；`reputation(EntityVillager, EntityPlayer)` → int；`forgive(EntityVillager, UUID)` → boolean
- `firstTierTrades(EntityVillager)` → MerchantRecipeList；`unlockTradeTier(EntityVillager, int)`；`tradeTier(EntityVillager, int index)` → int
- `wanderingTrades(Random)` → MerchantRecipeList；`wanderingTradeExamples(Random)` → List<MerchantRecipe>
- `crossbow()` → ItemCrossbow；`registerCrossbow(RegistryEvent.Register<Item>, ResourceLocation)` → ItemCrossbow

### 4.12 RetroFutureContent（统一内置内容查询）

用于按注册名（或 命名空间 + 路径）查询全部 10 个模块的内置内容，无需直接访问各模块 `*Content` 类或手写 Forge 注册表调用：

- 常量与判定：
  - `MOD_IDS` → `Set<String>`（10 个模块 modid）
  - `owns(ResourceLocation id)` → boolean（命名空间是否属于本 mod 任一模块）
- 方块：`block(ResourceLocation)`、`block(String namespace, String path)` → `Block`（找不到为 null）；`blocks()`、`blocks(String modid)` → `Map<ResourceLocation, Block>`
- 物品：`item(ResourceLocation)`、`item(String namespace, String path)` → `Item`；`items()`、`items(String modid)` → `Map<ResourceLocation, Item>`
- 实体：`entity(ResourceLocation)`、`entity(String namespace, String path)` → `EntityEntry`；`entityClass(ResourceLocation)` → `Class<? extends Entity>`；`entities()`、`entities(String modid)` → `Map<ResourceLocation, EntityEntry>`
- 附魔：`enchantment(ResourceLocation)`、`enchantment(String namespace, String path)` → `Enchantment`；`enchantments()`、`enchantments(String modid)`
- 药水：`potion(...)` / `potionType(...)` 及 `potions()` / `potionTypes()`（同样支持按 modid 过滤）
- 生物群系：`biome(ResourceLocation)`、`biome(String namespace, String path)`、`biomes()`、`biomes(String modid)`
- 音效：`sound(ResourceLocation)`、`sound(String namespace, String path)`、`sounds()`、`sounds(String modid)`

约定：
- 单条查询找不到或模块关闭时返回 null。
- `*s()` 返回按注册表顺序排列、不可修改的 `Map`；`*s(modid)` 按模块命名空间过滤（如 `RetroFutureApi.CAVES_AND_CLIFFS`）。
- 示例：
```java
Block tuff = RetroFutureContent.block(RetroFutureApi.CAVES_AND_CLIFFS, "tuff");
Item trident = RetroFutureContent.item(RetroFutureApi.UPDATE_AQUATIC, "trident");
Map<ResourceLocation, Item> lushItems = RetroFutureContent.items(RetroFutureApi.CAVES_AND_CLIFFS);
Class<? extends Entity> frog = RetroFutureContent.entityClass(new ResourceLocation("retrofuturethewildupdate", "frog"));
```

---

## 5. api.bee 与 api.trial

### 5.1 api.bee
- `BeeFlowers`：`addFlower(Predicate<IBlockState>)`、`addFlowerItem(Predicate<ItemStack>)`、`addGrowable(Predicate<IBlockState>)`、`addGrower(Function<IBlockState, IBlockState>)`、`isFlower(IBlockState)`、`isFlowerItem(ItemStack)`、`grow(IBlockState)`
- `BeeNests`：`addTree(Predicate<IBlockState>)`、`setBiomeChance(Biome, float)`、`isNestTree(IBlockState)`、`chance(Biome, boolean)`
- `BeeSmoke`：`addSource(Predicate<IBlockState>)`、`isSmokeSource(IBlockState)`、`isSmokey(World, BlockPos)`

### 5.2 api.trial
- `TrialChambers`：`registerSpawnerConfig(ResourceLocation, JsonObject)`、`registerLootTable(ResourceLocation, JsonObject)`、`addChamberRules(String, JsonObject)`、`hasSpawnerConfig(String)`、`problems()`
- 事件（`MinecraftForge.EVENT_BUS`）：
  - `ChamberSpawnerEvent`：`getWorld()`、`getPos()`、`getChamber()`、`getTemplateConfig()`、`getNormalConfig()/setNormalConfig(String)`、`getOminousConfig()/setOminousConfig(String)`、`getTargetCooldownLength()/setTargetCooldownLength(int)`、`getRequiredPlayerRange()/setRequiredPlayerRange(int)`
  - `ChamberVaultEvent`：`getWorld()`、`getPos()`、`getChamber()`、`isOminous()`、`getLootTable()/setLootTable(String)`、`getKeyItem()/setKeyItem(ItemStack)`
  - `TrialSpawnerMobEvent`：`getWorld()`、`getSpawnerPos()`、`getEntity()`、`isOminous()`、`getConfig()`
  - `VaultRewardEvent`：`getWorld()`、`getVaultPos()`、`getPlayer()`、`isOminous()`、`getLootTable()`、`getItems()`

---

## 6. 调用示例

### 6.1 注册自定义长矛（含模型）
```java
@Mod.EventBusSubscriber(modid = "mymod")
public final class RubyItems {
    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        SpearItem.register(event, new ResourceLocation("mymod", "ruby_spear"),
                SpearTier.DIAMOND, () -> "gemRuby");
    }
}
```
资源：
- `assets/mymod/models/item/ruby_spear.json`（图标）
- `assets/mymod/models/item/ruby_spear_in_hand.json`（手持模型）

### 6.2 注册方块附属物品（以猪灵头颅为例）
```java
@SubscribeEvent
public static void registerBlocks(RegistryEvent.Register<Block> event) {
    PiglinHeadItem.registerBlock(event, new ResourceLocation("mymod", "ruby_head"), new BlockPiglinHead());
}
@SubscribeEvent
public static void registerItems(RegistryEvent.Register<Item> event) {
    BlockPiglinHead block = (BlockPiglinHead) ForgeRegistries.BLOCKS.getValue(new ResourceLocation("mymod", "ruby_head"));
    PiglinHeadItem.register(event, new ResourceLocation("mymod", "ruby_head"), block);
}
```

### 6.3 注册自定义唱片 + 自定义音效
```java
SoundEvent song = ModernContent.sound("mymod", "music_disc.ruby");
RecordItem.register(event, new ResourceLocation("mymod", "ruby_disc"), song, 12);
```

### 6.4 使用门面查询内置与判定
```java
ItemSpear ironSpear = SpearItem.builtIn(SpearTier.IRON);
boolean isSpear = SpearItem.isSpear(stack);
Item trident = UpdateAquaticApi.trident();
boolean extended = CavesAndCliffsApi.isExtended(world);
```

---

### 2.26 剩余物品 API（补全）

以下 API 用于注册自定义物品并通过 `isXxx(ItemStack)` 判定；均提供 `register(RegistryEvent.Register<Item>, ResourceLocation, ...)` 与 `custom()`，模型自动按传入 id 挂 `assets/<namespace>/models/item/<path>.json`；内置物品仍由各模块注册。方块物品类额外提供 `registerBlock(RegistryEvent.Register<Block>, ResourceLocation, B block)`。

**方块物品类**

| API 类 | 目标物品类 | register 额外参数 | 判定 |
| --- | --- | --- | --- |
| `BeehiveItem` | `ItemBeehive` | `Block block` | `isBeehive` |
| `LightItem` | `ItemLight` | `Block block` | `isLight` |
| `CandleItem` | `ItemCandle` | `Block block` | `isCandle` |
| `GlowLichenItem` | `ItemGlowLichen` | `Block block` | `isGlowLichen` |
| `SculkVeinItem` | `ItemSculkVein` | `BlockSculkVein block` | `isSculkVein` |
| `PinkPetalsItem` | `ItemPinkPetals` | `BlockPinkPetals block` | `isPinkPetals` |
| `ResinClumpItem` | `ItemResinClump` | `BlockResinClump block` | `isResinClump` |
| `SegmentedItem` | `ItemSegmented` | `BlockSegmented block` | `isSegmented` |
| `FrogspawnItem` | `ItemFrogspawn` | `Block block` | `isFrogspawn` |
| `TurtleEggItem` | `ItemTurtleEgg` | `BlockTurtleEgg block` | `isTurtleEgg` |
| `CarvedPumpkinItem` | `ItemCarvedPumpkin` | `Block block` | `isCarvedPumpkin` |
| `SoftBlockItem` | `ItemSoftBlock` | `Block block, String shape, int burnTime` | `isSoftBlock` |
| `StrawBedItem` | `ItemStrawBed` | `BlockStrawBed block` | `isStrawBed` |
| `SulfurSpikeItem` | `ItemSulfurSpike` | `BlockSulfurSpike block` | `isSulfurSpike` |
| `ModdedDeepslateOreItem` | `ItemModdedDeepslateOre` | `BlockModdedDeepslateOre block` | `isModdedDeepslateOre` |
| `JigsawItem` | `ItemJigsaw` | `Block block` | `isJigsaw` |
| `TestBlockItem` | `ItemTestBlock` | `Block block` | `isTestBlock` |
| `WorkstationBlockItem` | `ItemBlockWorkstation` | `Block block` | `isWorkstationBlock` |
| `ScaffoldingBlockItem` | `ItemScaffolding` | `Block block` | `isScaffolding` |
| `ShelfItem` | `ShelfContent.ItemShelf` | `BlockShelf block` | `isShelf` |

**特殊/多参数物品类**

| API 类 | 目标物品类 | register 额外参数 | 判定 |
| --- | --- | --- | --- |
| `CoralFanItem` | `ItemCoralFan` | `BlockCoral floor, BlockCoralWallFan wall`（无 `registerBlock`） | `isCoralFan` |
| `HangingSignItem` | `ItemHangingSign` | `BlockHangingSign.Ceiling ceiling, BlockHangingSign.Wall wall` | `isHangingSign` |
| `WoodItem` | `ItemWood` | `BlockPlanks.EnumType type` | `isWood` |
| `SignItem` | `ItemWoodSign` | `SignWood wood` | `isSign` |
| `ModdedRawOreItem` | `ItemModdedRawOre` | `ModdedRawOres.Metal metal` | `isModdedRawOre` |
| `FishBucketItem` | `ItemFishBucket` | `Function<World, ? extends EntityAbstractFish> fish` | `isFishBucket` |
| `PowderSnowBucketItem` | `ItemPowderSnowBucket` | `Block block` | `isPowderSnowBucket` |
| `DyeItem` | `ItemModernDye` | `EnumDyeColor color` | `isDye` |
| `BannerPatternItem` | `ItemBannerPattern` | `BannerPattern pattern, String fallbackDescription` | `isBannerPattern` |
| `PatternItem` | `ItemPattern` | `BannerPattern pattern, boolean description, EnumRarity rarity` | `isPattern` |
| `ColoredEggItem` | `ItemColoredEgg` | `FarmVariant variant` | `isColoredEgg` |
| `BoatItem` | `ItemWoodBoat` | `BoatWood wood, boolean chest` | `isBoat` |

**无额外参数物品类**：`ExplorerMapItem`（`isExplorerMap`）、`CushionItem`（`isCushion`）、`SulfurCubeBucketItem`（`isSulfurCubeBucket`）、`AxolotlBucketItem`（`isAxolotlBucket`）、`TadpoleBucketItem`（`isTadpoleBucket`）、`HoneyBottleItem`（`isHoneyBottle`）、`GlowBerriesItem`（`isGlowBerries`）、`SweetBerriesItem`（`isSweetBerries`）、`PillagerCrossbowItem`（`isPillagerCrossbow`）、`DebugStickItem`（`isDebugStick`）、`ScuteItem`（`isScute`）、`DescribedItem`（`isDescribed`）、`SuspiciousStewItem`（`isSuspiciousStew`）、`SnoutPatternItem`（`isSnoutPattern`）。

**马铠（`HorseArmorItem`）**
- `registerLeather(RegistryEvent.Register<Item> event, ResourceLocation id)` → `ItemLeatherHorseArmor`
- `registerCopper(RegistryEvent.Register<Item> event, ResourceLocation id)` → `CopperGearContent.ItemCopperHorseArmor`
- `registerNetherite(RegistryEvent.Register<Item> event, ResourceLocation id)` → `HorseArmor.ItemNetheriteHorseArmor`
- `custom()` → `Map<ResourceLocation, Item>`；`isHorseArmor(ItemStack stack)` → boolean

**已有 API 的补充**
- `SmithingTemplateItem.builtIn(Templates template)` → `Item`（取 Trails & Tales 内置锻造模板物品）；`SmithingTemplateItem.isTemplate(ItemStack stack)` → boolean（内置 `ItemSmithingTemplate` 或自定义 `ItemTrimTemplate`）
- `RecordItem.builtIn()` → `Map<String, ItemRecord>`（全部内置唱片：绿洞/下界/荒野/硫磺/饰纹模块唱片，按注册名）

---

## 6.5 扩展 API 补全

### 6.5.1 ModernContent 新增

- 实体：`entity(IForgeRegistry<EntityEntry> registry, ResourceLocation id, Class<E> entityClass, int networkId, int trackingRange, int updateFrequency, boolean sendsVelocityUpdates)` → `EntityEntry`；带刷怪蛋重载末尾追加 `int eggPrimaryColor, int eggSecondaryColor`
- 配方：`shaped(IForgeRegistry<IRecipe> registry, ResourceLocation id, ItemStack result, Object... recipe)`、`shapeless(...)` → `IRecipe`；`smelting(ItemStack input, ItemStack result, float experience)`
- 附魔：`enchantment(IForgeRegistry<Enchantment> registry, ResourceLocation id, Enchantment enchantment)` → `Enchantment`
- 药水：`potion(IForgeRegistry<Potion> registry, ResourceLocation id, Potion potion)`、`potionType(IForgeRegistry<PotionType> registry, ResourceLocation id, PotionType type)`
- 生物群系：`biome(IForgeRegistry<Biome> registry, ResourceLocation id, Biome biome)` → `Biome`
- 村民交易：`villagerTrade(String careerKey, int level, TradeRegistry.VillagerTrade trade)`、`villagerCareerKeys()`、`villagerTrades(String careerKey, int level)`、`traderTrade(TradeRegistry.TraderPool pool, TradeRegistry.TraderTrade trade)`、`traderTrades(TradeRegistry.TraderPool pool)`
- 粒子（`ModernContentClient.particle(EnumParticleTypes type, IParticleFactory factory)`）：1.12.2 没有粒子类型注册表，只能替换/扩展现有原版粒子类型的客户端工厂，自定义粒子类型仍走资源包，这是原版限制。

### 6.5.2 CoreApi 新增

- 创造标签页放置（CreativePlacement）：`place(Block/Item)`、`place(..., CreativeTabs)`、`place(..., CreativeTabs, String modernId)`、`placeVariant(Item/Block, int meta, String modernId)`、`placeAfter(Item/Block, int meta, CreativeTabs, String anchor)`、`placeSpawnEgg(ResourceLocation[, String modernId])`、`placeSpawnEggs(String modId)`、`spawnEggByName(ResourceLocation)`、`spawnEggMods()`、`modernEggId(ResourceLocation)`、`addEnchantmentType(CreativeTabs, EnumEnchantmentType)`、`vanillaName(ResourceLocation)`、`placements()`、`placementChanges()`
- 盔甲纹饰（ArmorTrims）：`beginArmorTrimPacks()` / `endArmorTrimPacks()`、`registerTrimPattern(...)` / `registerTrimMaterial(...)`、`overrideTrimPattern(...)` / `overrideTrimMaterial(...)`、`removeTrimPattern(ResourceLocation)` / `removeTrimMaterial(ResourceLocation)`、`excludeTrimArmor(Predicate<ItemStack>)`、`drawTrimOnIcon(Predicate<Item>)` / `trimDrawsOnIcon(Item)`、`trimPatterns()` / `trimMaterials()` / `trimPalettes()`、`trimPattern(ResourceLocation)` / `trimMaterial(ResourceLocation)` / `trimMaterialById(String)`、`trimPatternForTemplate(ItemStack)` / `trimMaterialFor(ItemStack)` / `defaultTrimMaterial(ItemStack)` / `providedTrimMaterial(ItemStack)`、`isTrimmable(ItemStack)`、`getTrim(ItemStack)` / `carriedTrim(ItemStack)`、`applyTrim(ItemStack, ArmorTrims.Pattern, ArmorTrims.Material)`、`trimShowsInTooltip(ItemStack)`
- 锻造模板（SmithingTemplates）：`requireSmithingTemplate(String, Ingredient, BooleanSupplier)`、`addSmithingTransform(Ingredient, Ingredient, Ingredient, ItemStack, String)`、`removeSmithingTransforms(String)`、`addSmithingTrim(Ingredient, Predicate<ItemStack>, Ingredient, SmithingTemplates.TrimApplier, String)`（另有 `Predicate<ItemStack>` 材料重载）、`declareSmithingTableSupport(String)`、`smithingTemplateSlot()`、`smithingTables()`、`upgradesNeedSmithingTemplate()`、`isSmithingTemplate/isSmithingBase/isSmithingAddition/isTrimSmithingTemplate/isUpgradeSmithingTemplate(ItemStack)`、`findSmithingRecipe(ItemStack template, ItemStack base, ItemStack addition)` → `SmithingTemplates.Result`、`carrySmithingOver(ItemStack base, ItemStack out)`、`smithingTemplateRecipes()`、`smithingIngredientOf(Item...)`
- 地图图标（MapIcons）：`mapIcon(String name, int mapColor)`、`mapIcon(String name)`、`mapIconSprite(MapDecoration.Type)`、`mapIconsOnSheet()`、`setMapIconRenderer(MapIcons.Renderer)`、`renderMapIcon(MapDecoration, int index)`
- 木船（Boats）：`boatIdsOfToday(String)`、`boatMatches(String, Entity)`、`renameBoat(NBTTagCompound)`、`renameAllBoats(NBTTagCompound)`、`renamedBoat(ResourceLocation, boolean)`、`boatRenamedTo(ResourceLocation)`、`registerBoatFixes()`
- 方块归属（BlockOwnership）：`declareBlockOwner(String, String...)`、`reassignBlockOwner(String, String...)`、`provideBlocks(String, BooleanSupplier[, String...])`、`blockOwner(String)`、`blockOwnerProvides(String)`、`shouldRegisterBlock(String, String)`、`ownedBlock(String)`、`resolveOwnedBlock(String, String)`、`blockOwnershipTable()`
- 物品/效果归属（ItemOwnership）：`declareItems(String, String...)`、`declareEffects(String, String...)`、`provideOwnedItems(BooleanSupplier, String...)`、`itemOwner(String)` / `effectOwner(String)`、`itemProvided(String)` / `effectProvided(String)`、`shouldRegisterItem(String, String)` / `shouldRegisterEffect(String, String)`、`ownedItem(String, String)` / `ownedEffect(String, String)`、`itemOwnershipTable()` / `effectOwnershipTable()`
- 生物群系权重（BiomeWeights）：`biomeWeightDimensionOf(String, String)`、`biomeWeightsOf(String)`、`registerBiomeWeight(String modid, String biome, double defaultWeight[, String icon[, BiomeWeights.Dimension dimension]])`、`registeredBiomeWeights()`、`registeredBiomeWeight(String, String)`、`defaultBiomeWeight(String, String)`、`biomeWeightLines()`、`biomeWeight(String, String)`
- 战利品表导出（LootTableDump）：`lootTableIds(MinecraftServer)`、`dumpLootTables(MinecraftServer, String filter)` → `LootTableDump.Result`、`writeLootDump(String filter, List<String> lines)` → `File`（IO 异常包装为 `UncheckedIOException`）

### 6.5.3 模块门面新增

- **VillageAndPillageApi**：`usingOwnRaids()`、`raidView()` → `RaidView`、`usingRaidsBackport()`、`isRaider(Entity)`、`raidFrightRange(Entity)`、`heroLevel(EntityPlayer)`、`heroDiscount(EntityPlayer, int basePrice)`、`villagerLevelFor(int xp)`、`villagerXpForLevel(int)`、`villagerXpForNextLevel(int)`、`villagerCanLevelUp(int)`
- **UpdateAquaticApi**：`conduitEnabled()`、`conduit()` → `BlockConduit`、`nautilusShell()` → `Item`、`heartOfTheSea()` → `Item`
- **WildUpdateApi**：`frogVariant(int index)`、`frogVariant(String id)` → `FrogVariant`、`frogVariantFor(Biome)`、`frogSpawnsIn(Biome)`、`addFrogSpawns(Biome)`、`frogSpawnBiomes()`、`frogSpawnableOn(Block)`、`frogCanSpawnAt(World, BlockPos)`
- **TrailsAndTalesApi**：`armadilloSpawnPath(String)` → `int[]`、`addAllArmadilloSpawns()`、`addArmadilloSpawns(Biome)`、`isNoteBlockHead(IBlockState)`、`isNoteBlockHeadItem(ItemStack)`、`noteBlockHeadSound(World, BlockPos)` → `SoundEvent`、`noteBlockHasHead(World, BlockPos)`、`playNoteBlockHead(World, BlockPos[, Entity])`、`trackedNoteBlockPower(World, BlockPos)` → `Boolean`
- **TrickyTrialsApi**：`bundleItems(ItemStack)`、`canItemBeInBundle(ItemStack)`、`bundleSelectedItem(ItemStack)`、`bundleSelectedStack(ItemStack)`、`bundleToggleSelected(ItemStack, int)`、`bundleItemsToShow(int)`、`bundleNextScroll(double, int, int)`
- **NetherUpdateApi**：`netherApiLoaded()`、`netherApiHosts(World)`、`barteringRoll(EntityPiglin)` → `List<ItemStack>`
- **GameDropsApi**：`iceBallDeflectedBy(Entity)`、`archetypeSwallowable(ItemStack)`、`archetypeItems()` → `Set<Item>`、`archetypeExtra(String)`、`buildArchetypes()`、`campSettings()` → `CampSettings`、`campStructureTag(String)`、`sulfurEnabled()`

---

## 7. 相关文档

- `CODEPATH.md` P15：API 层文件清单、同步保护规则与旧类保留要求
- `docs/CRAFTTWEAKER.md`：CraftTweaker（`mods.retrofuture.LootTables` 等）脚本方法
