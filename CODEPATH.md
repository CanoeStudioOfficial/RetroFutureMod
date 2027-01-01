# CODEPATH.md

本仓库（`D:\Github\RetroFutureMod`，modid `retrofuture`，打成单 jar `retrofuture-2.0.0.jar`）是把 10 个上游 backport 仓库合并成一个 mod 的结果。
这份文档记录两件事：**上游路径与本仓库路径的对应关系**，以及**本 mod 独享、同步上游时绝对不能覆盖的补丁**。

---

## 1. 模块映射

路径映射规则（同步脚本据此改名）：

| 上游 | 本仓库 |
| --- | --- |
| `com/exiledradio/<上游包>` | `com/canoestudio/<本仓库包>` |
| `assets/<上游 modid>/` | `assets/<本仓库 modid>/` |
| `mixins.<上游 modid>.json` | `mixins.<本仓库 modid>.json` |
| 上游主类 `XxxBackport` | `RetroFutureXxx` |
| 上游插件 `XxxPlugin`（asm 包） | `RetroFutureXxxPlugin` |

模块表（基线 = 上次同步时上游的提交，可用 `git -C <仓库> show -s <hash>` 核对）：

| 上游仓库 | 上游包 | 上游 modid | 上游主类 | 本仓库包 | 本仓库 modid | 本仓库主类 | 同步基线 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `BackportCore` | `backportcore` | `backportcore` | `BackportCore` | `retrofuturecore` | `retrofuturecore` | `RetroFutureCore` | `5d6e0ffe` (1.9.5) |
| `CavesCliffsBackport` | `cavesandcliffsbackport` | `cavesandcliffsbackport` | `CavesAndCliffsBackport` | `retrofuturelushcave` | `retrofuturecore` | `RetroFutureLushCave` | `a3f99e3` (1.5.4) |
| `UpdateAquaticBackport` | `updateaquaticbackport` | `updateaquaticbackport` | `UpdateAquaticBackport` | `retrofutureupdateaquatic` | `retrofuturecore` | `RetroFutureUpdateAquatic` | `615331b` (1.6.3) |
| `VillagerBackport` | `villagerbackport` | `villagerbackport` | `VillagerBackport` | `retrofuturevillageandpillage` | `retrofuturecore` | `RetroFutureVillageAndPillage` | `84ac930` (2.11.2) |
| `BuzzyBeesBackport` | `buzzybeesbackport` | `buzzybeesbackport` | `BuzzyBeesBackport` | `retrofuturebuzzybees` | `retrofuturecore` | `RetroFutureBuzzyBees` | `c0c0819` (1.4.3) |
| `NetherUpdateBackport` | `netherupdatebackport` | `netherupdatebackport` | `NetherUpdateBackport` | `retrofuturenetherupdate` | `retrofuturecore` | `RetroFutureNetherUpdate` | `87ebebc` (1.5.2) |
| `WildUpdateBackport` | `wildupdatebackport` | `wildupdatebackport` | `WildUpdateBackport` | `retrofuturethewildupdate` | `retrofuturecore` | `RetroFutureWildUpdate` | `80d7fad` (1.4.4) |
| `TrailsAndTalesBackport` | `trailsandtalesbackport` | `trailsandtalesbackport` | `TrailsAndTalesBackport` | `retrofuturetrailsandtales` | `retrofuturecore` | `RetroFutureTrailsAndTales` | `5d9cf2e` (1.3.1) |
| `TrickyTrialsBackport` | `trickytrialsbackport` | `trickytrialsbackport` | `TrickyTrialsBackport` | `retrofuturetrickytrials` | `retrofuturecore` | `RetroFutureTrickyTrials` | `7fb053d` (1.4.3) |
| `GameDropsBackport` | `gamedropsbackport` | `gamedropsbackport` | `GameDropsBackport` | `retrofuturegamedrops` | `retrofuturecore` | `RetroFutureGameDrops` | `6668d20` (1.4.1) |


> **统一 modid（大洗牌）**：自本次重构起，十个模块的 Forge modid、注册命名空间、语言/资源目录、配置、网络相关标识统一为 `retrofuturecore`，只保留一个 `@Mod`（`RetroFutureCore`）；其余模块主类改为普通静态生命周期类，由 Core 依次调用。
> 模块内部逻辑键（`MODULE_ID`、`ModIds.*`、各模块 `Owners.*`）使用短名：`buzzy_bees`、`game_drops`、`lush_caves`、`nether_update`、`wild_update`、`trails_and_tales`、`tricky_trials`、`update_aquatic`、`village_and_pillage`；`Family` 设置页与 `config.*` 语言键也按这些短名分组。
> 配置合并为单个 `config/retrofuturecore.cfg`（各模块 `@Config(category = "<短名>")`）；资源合并到 `assets/retrofuturecore/` 与 `retrofuturecore_packs/`；旧存档/旧模块命名空间不做兼容（已确认）。

---

## 2. 本 mod 独享的补丁

这些内容在上游不存在，或与上游做法不同。同步时由三方合并（`git merge-file`，ours = 本仓库）保留；出现冲突时**取 ours**。

### P1　不内置任何 Mojang 音频，全部运行时下载

- 文件：`retrofuturecore/sound/client/MojangAssets.java`、`MojangSoundPack.java`、`MojangSoundPrompt.java`、`MissingSoundLog.java`、`MojangTrust.java`
- 说明：jar 内 `.ogg` 数量必须是 0（`e4f33f6d` 删除了 4791 个内置 ogg）。清单在 `resources/retrofuturecore/mojang_sounds.txt`，按 SHA-1 从 `resources.download.minecraft.net` 下载，存 `gameDir/retrofuturecore/assets/objects/<前2位>/<sha1>`，先只读复用启动器自己的 `assets/objects`。
- 同步注意：上游 `1.9.3` 的"音效先下、音乐最后下、音乐到齐后在菜单里重载"已合入，保留即可；**不得重新加入任何 ogg**。

### P2　音效设定的键名与默认值保持本仓库的 `assets.sounds`

- 文件：`retrofuturecore/CoreConfig.java`（`Assets.sounds`，默认 `ASK`）、`MojangAssets.java`、`MojangSoundPrompt.java`、`assets/retrofuturecore/lang/*.lang`（`retrofuturecore.general.assets.sounds`）
- 说明：上游 `1.9.2` 起把该设定改名为 `assets.downloadSounds` 并默认 `ALWAYS`（依据 CurseForge Code and File Safety Policy）。本仓库沿用旧键名 `sounds` 与 `ASK`，因此上游 `ConfigImport.keepSoundsOff()`（依赖 `downloadSounds`）已删除，lang 中 `retrofuturecore.general.assets.downloadSounds` 也已删除。
- 同步注意：若上游再次改动这两个字符串，不要直接引入，先改 `CoreConfig` 字段名、调用点与 lang 三处。
- 1.9.4 起上游把数据包资源包开关 `textures.dataPackResourcePacks` 改名 `textures.downloadResourcePacks`（默认 `ALWAYS`）。本仓库跟随改名，但迁移逻辑改写为 `ConfigImport.keepResourcePacksOff()`（只迁移 `textures`，不碰 `assets.sounds`），由 `RetroFutureCore` 构造器调用。

### P3　自研的世界定制界面（分节 + 侧栏布局）

- 文件：`retrofuturelushcave/client/CustomizeWorldScreen.java`、`retrofuturecore/settings/client/SettingsScreen.java`
- 来源：`81d45d52 Add sectioned world customization UI`（`+393 / -105`）
- 说明：上游同名的 `CustomizeWorldScreen` 有自己的 packs 行实现；本仓库已用自研版覆盖（含数据包行、生物群系权重侧栏入口）。**该文件任何上游改动都不直接落盘，冲突一律取 ours**。
- 同步注意（1.9.5）：上游把 `SettingsScreen` 的列表行/控件拆成了新文件 `settings/client/SettingsRow.java`、`SettingsControl.java`；本仓库继续使用自研的 `SettingsScreen.java`，这两个拆出的新文件不保留（已删除），后续同步仍以 ours 为准。

### P4　设置界面的方块渲染图标与统一 RetroFuture family 图标

- 文件：`retrofuturecore/settings/client/SettingsStyle.java`（`blockIcon()` / `familyIcon()` / `icon()`，比上游多约 63 行）、`retrofuturecore/settings/Family.java`（`Member.block` 字段）、`retrofuturecore/client/TexturesPackEntry.java`、`assets/retrofuturecore/textures/gui/family/{retrofuture-series.png,retrofuturecore.png}`
- 说明：每个成员用 3D 方块渲染作为图标，缺方块时回退到统一的 RetroFuture logo `retrofuture-series.png`。所有上游家族 logo（`backport-core.png` 与 9 个 `*-backport.png`）均已删除，`Family` 各成员的 `icon` 统一为 `retrofuture-series`，`TexturesPackEntry.ICON` 也指向 `retrofuture-series.png`。**上游同名 png 不得重新引入，SettingsStyle 不得覆盖**。

### P5　Dynamic Trees 外层树叶含水

- 文件：`retrofuturecore/compat/DynamicTreesLink.java`（新文件，+146 行）、`retrofuturecore/compat/DynamicTrees.java`（+86 行）
- 来源：`2584ce4b Add Dynamic Trees outer-leaf hydration support`

### P6　菜单 tooltip 崩溃修复、雾管线与高度类型恢复

- 文件：`retrofuturecore/presentation/client/{CreateWorldTabs,DebugOptionsScreen,MenuScreens,OptionTooltips,OptionsInjector,TitleScreenExtras,FogPipeline}.java`、`datapack/client/DataPackScreen.java`、`gamerules/client/GameRulesScreen.java`、`look264/client/PlayerOptionsScreen.java`、`lookfeel/client/WorldOptionsScreen.java`、`settings/client/SettingsScreen.java`、`retrofuturelushcave/height/HeightHooks.java`、`retrofuturelushcave/height/asm/ModCompatPatches.java`、`retrofuturetrailsandtales/presentation1205/client/RecoverWorldDataScreen.java`
- 来源：`2deca89f Prevent menu tooltip crashes and restore height type`

### P7　Nether Update 的额外小修复

- 文件：`retrofuturenetherupdate/changes/SmallFixes.java`（比上游多约 61 行）
- 来源：`acce7675 Fix`

### P8　Actinium 兼容层

- 独有文件：`retrofuturecore/asm/ActiniumWaterTransformer.java`、`retrofuturecore/waterlog/builtin/client/ActiniumWaterCompat.java`（初始导入即带，上游无此类）
- 插件注册：`retrofuturecore/asm/RetroFutureCorePlugin.java` 中的 `ActiniumWaterTransformer`
- 另有引用点：`retrofuturelushcave/height/compat/ShaderModHooks.java`、`height/asm/{ModCompatPatches,HeightTransformer,ClientPatches}.java`、`retrofuturecore/asm/{ProfilerPieTransformer,TitlePanoramaTransformer}.java`、`retrofuturecore/presentation/VanillaRevisions.java`（1.9.5 上游拆分了 `ScreenPatchesTransformer`，Actinium 检测移入 `ProfilerPieTransformer.actinium()`，F3 profiler 与标题全景两处仍跳过相应补丁）
- 同步注意：上游没有这套类，合并 `RetroFutureCorePlugin` 的 transformer 列表时**不要丢掉 Actinium 条目**。

### P9　Mouse Tweaks 兼容注解

- 文件：`src/main/java/yalter/mousetweaks/api/MouseTweaksIgnore.java`（独立包，上游没有）

### P10　品牌与命名（retrofuture）

- `retrofuturecore/settings/Family.java`：modid 全部为 `retrofuture*`，图标名、`block` 字段、颜色均为本仓库版本。
- `assets/*/lang/*.lang`：上游文案里的 "Backport Core" 在本仓库一律写作 "RetroFutureCore"；每次同步 lang 后需复查。
- `retrofuturelushcave/RetroFutureLushCave.java` 的 CraftTweaker 注释保留 `mods.retrofuture`（上游为 `mods.backport`）。
- 主类与插件类名：`RetroFutureXxx` / `RetroFutureXxxPlugin`，见第 1 节映射。

### P11　Lost Cities 集成

- 文件：`retrofuturelushcave/compat/lostcities/{LostCitiesCompat,LostCitiesOverlay,LostCitiesWorldType}.java`
- 依赖：`gradle/scripts/dependencies.gradle` 的 `lostCities`（`curse.maven:the-lost-cities-269024:2861574`，`compileOnly`，不打包）
- 说明：上游 `1.5.3` 起官方支持该世界类型；此类改动**以上游为准**，本仓库只保留 `after:lostcities` 依赖声明与不打包约定。

### P12　重命名层（不是功能补丁，但同步时必须对应）

| 本仓库 | 上游 |
| --- | --- |
| `retrofuturecore/settings/RetroFutureSettings.java` | `settings/BackportSettings.java` |
| `retrofuturecore/util/RetroFutureCheck.java` | `util/BackportCheck.java` |
| `retrofuturecore/asm/RetroFutureCorePlugin.java` | `asm/BackportCorePlugin.java` |
| 各模块 `RetroFutureXxx.java` / `asm/RetroFutureXxxPlugin.java` | 各模块主类 / `asm/XxxPlugin.java` |

### P13　鸣谢名单（GuiWinGame）的 1.20 Logo 布局

- 文件：`retrofuturecore/asm/TitleLogoTransformer.java`（新增 `patchCredits`，补丁号 `P29-credits`）、`retrofuturecore/presentation/client/TitleLogo.java`（`rect` / `edition` 从只认 `GuiMainMenu` 放宽到 `GuiScreen`，`edition` 的 y 改用原版传入值）
- 来源：本仓库自修，上游无。上游 P29 只改 `GuiMainMenu.drawScreen`；装了 1.20 外观后 `minecraft.png` 为 1024×256（逻辑 256×64，单块 256×44）、`edition.png` 为 512×64（逻辑 128×16），鸣谢名单的 `GuiWinGame` 仍按 1.12.2 的两块 155×44 采样，Logo 乱码。
- 说明：`GuiWinGame.drawScreen` 的 2 个 `drawTexturedModalRect`（Logo）与 1 个 `drawModalRectWithCustomSizedTexture`（Java Edition）改走同一组 `titleLogoRect` / `titleEdition` 钩子；1.20 布局下整块画 256×44 于 `width/2 - 128`，edition 画 128×14 于 `width/2 - 64`、Logo 顶下 37。
- 同步注意：上游若更新 `TitleLogoTransformer` / `TitleLogo`，必须保留对 `GuiWinGame.drawScreen` 的钩子；冲突取 ours 后再套用上游新改动。

### P14　CraftTweaker 战利品表 API（LootTweaker + LootTableTweaker 集成，现代表 + 1.12.2 旧表）

- 文件：`retrofuturecore/loot/LootTableTweaks.java`、`retrofuturecore/loot/LegacyLootTweaks.java`、`retrofuturecore/loot/LootTableDump.java`、`retrofuturecore/loot/DumpLootCommand.java`、`retrofuturecore/compat/crafttweaker/{CtLootTables,CtLootTable,CtLootPool,CtLootConditions,CtLootFunctions,CtJson}.java`
- 导出：`/dumploot [表 id]` 移植自 LootTableTweaker 的 `CommandTableDump`，同时导出数据包现代表、模组 jar 内的 `loot_table` JSON 与 1.12.2 旧表（枚举 `assets/<ns>/loot_tables/**.json`，未加载的表按需加载；`Pool Name | Entry Name | Item ID | Weight`），写日志与 `retrofuturecore/dumps/dumploot.txt`。
- 来源：本仓库自建，上游无。把 `source/LootTweaker-1.12` 与 `source/LootTableTweaker-master` 的能力合并为 `mods.retrofuture.LootTables` 统一命名空间；两者只看得到 1.12.2 的 `LootTable` / `LootTableLoadEvent`，改不到 RetroFuture 的现代 JSON 战利品表，这一层同时编辑现代表（保留 `survives_explosion`、`explosion_decay`、`match_block`、`alternatives` 等字段）和 1.12.2 旧表（`LootTableLoadEvent` LOWEST 改 `pools`/`lootEntries`/`poolConditions`）。
- 接入点：`PackLootTables.find` 读取后应用脚本改动（`LootTableTweaks.apply`），`ModernLoot.roll(String id, ...)` / `rollReference` 对模组自有表和 `newTable` 新表同样应用；`ModernLoot.roll(String id, JsonObject, Context)` 供其他模组按表 id 读取现代表（例如后续 BetterNether 的方块表）时套用脚本改动。1.12.2 旧表由 `LegacyLootTweaks.Listener` 在 `LootTableLoadEvent` 处理，没有现代表的 id 才走这一层；`LootModifiers.init` 里注册监听器和 `set_name`/`set_potion`/`survives_explosion` 三个 1.12.2 序列化器。系统注册为 `RecipeTweaks.LOOT_TABLES`，`/backporttweaks LootTables [表 id]` 可查看。
- 同步注意：上游若改动 `PackLootTables.find` / `ModernLoot.roll` / `ModernLoot.rollReference` / `LootModifiers.init`，保留 `LootTableTweaks.apply`、`isRemoved`、`hasModernTable` 与 `LegacyLootTweaks` 监听器注册；冲突取 ours 后再套用上游新改动。

### P15　统一公共 API 层（`retrofuturecore/api`）

- 目录：`src/main/java/com/canoestudio/retrofuturecore/api/`（含子包 `api/bee`、`api/trial`）。
- 来源：本仓库自建，上游无。所有对外可调用的功能统一收进这一个 API 文件夹，其他 mod、附属 backport 与以后新增的高版本内容都从这里调用或注册。
- 入口与门面：
  - `RetroFutureApi`：总入口，`version()` 与 10 个模块的 modid 常量。
  - 每个模块一个门面：`CoreApi`（现代战利品表函数/条件/表源、按表 id 掷表、`LootTableTweaks` 增删改、`SmithingUpgrades` 锻造升级）、`BuzzyBeesApi`、`CavesAndCliffsApi`（`Heights` 扩展高度 y -64..319）、`GameDropsApi`（`AxeStripping` 去皮规则）、`NetherUpdateApi`（`NetherBiomes` 与下界雾源）、`WildUpdateApi`（山羊角、sculk 可替换判定）、`TrailsAndTalesApi`（告示牌双面/发光/封蜡、头颅音符盒、狼甲染色、狼/骆驼生成）、`TrickyTrialsApi`（试炼密室配置与规则、长矛）、`UpdateAquaticApi`（三叉戟、附魔、伤害来源）、`VillageAndPillageApi`（八卦/声望、村民交易等级、流浪商人交易）。
  - `api.bee.{BeeFlowers,BeeNests,BeeSmoke}`：由 `retrofuturebuzzybees/api/` 迁入的实现；旧类保留为 `@Deprecated` 静态转发（按旧类名反射的调用方仍可用）。
  - `api.trial.{TrialChambers,ChamberSpawnerEvent,ChamberVaultEvent,TrialSpawnerMobEvent,VaultRewardEvent}`：由 `retrofuturetrickytrials/api/` 迁入的实现；旧 `TrialChambersApi` 与旧事件类保留为 `@Deprecated` 转发，旧事件类继承新事件类而内部仍投递旧类实例（`ChamberRules`/`TileEntityVault`/`TileEntityTrialSpawner` 继续构造旧类），Forge 的父监听链保证监听旧类或新类都能收到事件；**不得把内部投递改成新类**，否则只监听旧类的调用方会收不到。
- `SpearItem`（长矛 API，含模型）：`builtIn()/builtIn(tier)` 取内置七把长矛，`custom()/all()/isSpear/tierOf` 查询；`register(event, id, template, repair)` 注册自定义长矛（注册名、翻译键、`CreativePlacement`、并入 `SpearItem.all()`；长矛流关闭时返回 null）。`SpearClient.registerModels/bakeModels` 遍历 `SpearItem.all()`，按物品注册名所在命名空间自动注册 `<path>.json` 与 `<path>_in_hand.json` 两个模型并包成 `ByPerspective`——即调用注册 API 就自动带上模型；调用方只需在本命名空间 `assets/<ns>/models/item/` 放这两个模型文件。
- `TridentItem`、`MaceItem`、`CrossbowItem`（第二批武器 API，含模型）：各自 `builtIn()` 取内置物品，`register(event, id)` 注册自定义三叉戟/重锤/弩（注册名、翻译键、`CreativePlacement`、并入各自 `all()`；对应模块开关关闭时返回 null）。三叉戟由 `TridentClient.registerModels/bakeModels` 遍历 `TridentItem.all()`，按注册名命名空间自动注册 `<path>.json`、`<path>_in_hand.json`、`<path>_throwing.json` 三个模型并包成 `TridentBakedModel`；重锤与弩通过 `ModernContent.model` 由 `ModernContentClient` 自动挂 `<path>.json` 模型，弩的烘焙模型由 `CrossbowClient.onModelBake` 遍历 `CrossbowItem.all()` 包上 `SeamlessItemModel`。自定义三叉戟/重锤/弩复用内置数值与各自的 `instanceof ItemTrident/ItemMace/ItemCrossbow` 判定。门面：`UpdateAquaticApi.registerTrident/isTrident`、`TrickyTrialsApi.mace/registerMace`、`VillageAndPillageApi.crossbow/registerCrossbow`。
- `BundleItem`、`SpyglassItem`、`InstrumentItem`、`BrushItem`、`WindChargeItem`、`AnimalArmorItem`（第三批特殊物品 API，含模型）：各自 `builtIn()` 取内置物品、`register(...)` 注册自定义物品（注册名、翻译键、`CreativePlacement`、并入各自 `all()`；对应模块开关关闭时返回 null），基础模型经 `ModernContent.model` 由 `ModernContentClient` 自动挂载，专属客户端钩子：`BundleClient` 遍历 `BundleItem.all()`（`BundleModels.wrap` 改为按命名空间取 `<path>.json`/`<path>_open_back.json`/`<path>_open_front.json` 并设 TEISR）、`SpyglassClient` 遍历 `SpyglassItem.all()`（`<path>.json`+`<path>_in_hand.json`，包 `ByPerspective`/`SeamlessSpyglassModel`；内置的 `spyglass.json` 资源包特例仅对内置生效）、`ItemsClient.models` 遍历 `InstrumentItem.all()` 加 `tooting` 覆盖、`ArchaeologyClient` 遍历 `BrushItem.all()` 加 `brushing` 覆盖且 `renderHand` 与 `ArchaeologyContent.brushing` 改用 `instanceof ItemBrush`（`ArchaeologyContent.BRUSH_GENERIC` 为 public 供 API 使用）、`WolfClient` 遍历 `AnimalArmorItem.all()` 加 `dyed` 覆盖与物品颜色处理器、`WindChargeItem` 注册时一并登记发射器行为。门面：`CavesAndCliffsApi.spyglass/registerSpyglass`、`WildUpdateApi.goatHorn/registerGoatHorn`、`TrailsAndTalesApi.brush/registerBrush/wolfArmor/registerWolfArmor`、`TrickyTrialsApi.bundle/registerBundle/windCharge/registerWindCharge`。
- `RecordItem`/`RecordItem`、`OminousBottleItem`、`HarnessItem`、`NautilusArmorItem`、`IceBallItem`（第四批物品 API，含模型）：`RecordItem.register(event, id, song, comparatorSignal[, rarity])` 注册 API 自带的 `RecordItem`（`ItemRecord` 子类，声明 `comparatorSignal()` 供 Core `JukeboxSignal` 按名反射，模型经 `ModernContent.model` 自动挂 `<path>.json`，描述行键 `item.record.<path>.desc`）；`OminousBottleItem` 为 metadata 0..4 全部挂同一 `<path>.json` 模型；`HarnessItem`（按颜色）、`NautilusArmorItem`（按模板 `NautilusArmorTier`）、`IceBallItem` 均 `builtIn()/register(...)` 并经 `ModernContent.model` 自动挂 `<path>.json`；各模块开关关闭时返回 null。门面：`CoreApi.registerMusicDisc/musicDiscs`、`TrickyTrialsApi.ominousBottle/registerOminousBottle/harness/registerHarness/nautilusArmor/registerNautilusArmor`、`GameDropsApi.iceBall/registerIceBall`。
- `CompassItem`、`RecoveryCompassItem`、`OnAStickItem`（第五批物品 API，含模型/指针属性）：磁石罗盘与回溯罗盘均通过 `register(event, id)` 注册物品并经 `ModernContent.model` 自动挂 `<path>.json`，`BlocksClient.models` 遍历 `CompassItem.all()`、`ItemsClient.models` 遍历 `RecoveryCompassItem.all()` 加 `angle` 模型属性；`ItemLodestoneCompass` 的 `useOn` 已由 `== BlocksContent.lodestoneCompass` 改为 `instanceof ItemLodestoneCompass`（含创造模式新建同物品），且其构造器改为 public；`OnAStickItem` 注册诡异菌钓竿（`ItemWarpedFungusOnAStick` 构造器改为 public），`EntityStrider.canBeSteered` 改用 `instanceof ItemWarpedFungusOnAStick`、`StriderContent.temptItems` 并入 `OnAStickItem.all()`。门面：`NetherUpdateApi.lodestoneCompass/registerLodestoneCompass/warpedFungusOnAStick/registerWarpedFungusOnAStick`、`WildUpdateApi.recoveryCompass/registerRecoveryCompass`。
- `GlowItemFrameItem`、`PotterySherdItem`、`SmithingTemplateItem`、`PiglinHeadItem`、`DecoratedPotItem`、`CopperGolemStatueItem`、`CopperChestItem`（剩余物品 API，一次性补齐）：`GlowItemFrameItem` 注册发光物品展示框（`EntityGlowItemFrame` 记录放置物品 `frameItem`，`writeSpawnData/readSpawnData` 写读物品数字 id，NBT 键 `GlowFrameItem`，掉落与选取均用该物品，`ItemGlowItemFrame.onItemUse` 传入 `stack.getItem()`）；`PotterySherdItem` 注册陶片（`potterySherd` 矿辞，内置列表来自 `ArchaeologyContent.SHERD_ITEMS` 与 `DecorContent.SHERD_ITEMS`）；`SmithingTemplateItem` 注册纹饰模板物品（`<path>_armor_trim_smithing_template`）与 `ArmorTrims.registerPattern`（`ItemTrimTemplate` 新增 public 构造器 `(namespace, pattern)`，tooltip 键用 `trim_pattern.<ns>.<pattern>` 与 `item.<ns>.smithing_template.*`，旧构造器保持 `retrofuturetrickytrials` 命名空间）；`PiglinHeadItem`、`DecoratedPotItem`、`CopperGolemStatueItem`、`CopperChestItem` 为方块附属物品，均提供 `registerBlock` 与 `register(event, id, block)`（方块须先按同名注册），物品自动设注册名/翻译键/`CreativePlacement`/模型并经 `HeadsClient`、`ArchaeologyClient`、`CopperGolemClient` 遍历各自 `all()` 设物品 TEISR（`HeadsContent.EQUIP` 改 public 供 `PiglinHeadItem` 注册发射器行为；`CopperGolemStatueItem` 为各非站立 pose 注册 metadata 模型 `<path>_<pose>.json`；铜氧化/打蜡转换仍走 `CopperGolemContent` 内置表）。门面：`CavesAndCliffsApi.glowItemFrame/registerGlowItemFrame`、`TrailsAndTalesApi.decoratedPot/registerDecoratedPot/piglinHead/registerPiglinHead/registerPotterySherd/registerTrimTemplate`、`TrickyTrialsApi.copperChest/registerCopperChest/copperGolemStatue/registerCopperGolemStatue/registerPotterySherd/registerTrimTemplate`。
- 方法调用文档：全部 API 方法签名、命名对照与调用示例见 `docs/API.md`。
- 统一内置内容查询：`RetroFutureContent` 提供按注册名/模块查询全部 10 个模块内置方块、物品、实体、附魔、药水、药水类型、生物群系与音效的统一 getter（`block/item/entity/enchantment/potion/potionType/biome/sound` 及 `*s()`），同步不得删除或改名。
- 命名对齐：以上物品 API 类已按高版本 Mojang 原版类名重命名并保留旧类转发：`SpearItem`、`TridentItem`、`MaceItem`、`CrossbowItem`、`BundleItem`、`SpyglassItem`、`InstrumentItem`、`BrushItem`、`WindChargeItem`、`AnimalArmorItem`、`HarnessItem`、`NautilusArmorItem`、`OminousBottleItem`、`IceBallItem`、`CompassItem`、`RecoveryCompassItem`、`OnAStickItem`、`GlowItemFrameItem`、`PotterySherdItem`、`SmithingTemplateItem`、`PiglinHeadItem`、`DecoratedPotItem`、`CopperGolemStatueItem`、`CopperChestItem`、`RecordItem`、`RecordItem` 为同名旧类（`Spears`、`Tridents`、`Maces`、`Crossbows`、`Bundles`、`Spyglasses`、`Horns`、`Brushes`、`WindCharges`、`WolfArmors`、`Harnesses`、`NautilusArmors`、`OminousBottles`、`IceBalls`、`LodestoneCompasses`、`RecoveryCompasses`、`WarpedFungusOnASticks`、`GlowItemFrames`、`PotterySherds`、`TrimTemplates`、`PiglinHeads`、`DecoratedPots`、`CopperGolemStatues`、`CopperChests`、`MusicDiscs`、`MusicDiscItem`），均为 `@Deprecated` 转发/基类（新类非 final、构造器包内可见，旧类继承新类；RecordItem 继承 MusicDiscItem，旧 MusicDiscs 静态方法转发至 RecordItem），同步时旧类同样不得删除。
- `ModernContent` + `ModernContentClient`（高版本内容统一注册）：把各模块 `common.Content` 的注册套路（方块/方块物品/物品/模型请求/音效/多方块 state 映射，注册名与翻译键 `<modid>.<path>`）通用化为按 `ResourceLocation` 参数化的入口；`sound(modId, name)` 由内部 `Events` 在音效注册事件登记，`model()` 请求由客户端 `ModernContentClient` 在 `ModelRegistryEvent` 挂模型。以后移植高版本内容或其他 mod 注册内容统一走这里；各模块既有的 `common.Content` 仍随上游维护。
- 同步注意：`api/` 整个文件夹为本仓库独有，上游同步不得覆盖或删除；`retrofuturebuzzybees/api/*`、`retrofuturetrickytrials/api/*` 旧类仅作兼容转发，不得删除。上游若改动 `BeeFlowers`/`BeeNests`/`BeeSmoke`/`TrialChambersApi` 或试炼事件的实现，手工合并进 `api/bee`、`api/trial` 对应类；上游若改动 `SpearClient` 的模型注册/烘焙，必须保留遍历 `SpearItem.all()` 与 `SpearItem.register` 的注册钩子；上游若改动 `TridentClient` 的模型注册/烘焙或 `CrossbowClient.onModelBake`，必须保留遍历 `TridentItem.all()`、`CrossbowItem.all()` 与 `TridentItem`/`MaceItem`/`CrossbowItem` 的注册钩子；上游若改动 `BundleClient`/`BundleModels`、`SpyglassClient`、`ItemsClient`、`ArchaeologyClient`/`ArchaeologyContent`、`WolfClient`，必须保留遍历 `BundleItem.all()`/`SpyglassItem.all()`/`InstrumentItem.all()`/`BrushItem.all()`/`AnimalArmorItem.all()` 的钩子与 `instanceof ItemBrush` 判定；保留 `JukeboxSignal` 按名读取唱片 `comparatorSignal()` 的实现（`RecordItem` 依赖）；保留 `BlocksClient.models` 遍历 `CompassItem.all()`、`ItemsClient.models` 遍历 `RecoveryCompassItem.all()`、`ItemLodestoneCompass` 的 `instanceof` 绑定判定与 `EntityStrider.canBeSteered` 的 `instanceof ItemWarpedFungusOnAStick`、`StriderContent.temptItems` 的 `OnAStickItem.all()`；保留 `EntityGlowItemFrame` 的 `frameItem` 字段与 `GlowFrameItem` NBT/刷怪数据、`ItemTrimTemplate(namespace, pattern)` 构造器、`HeadsContent.EQUIP` 的 public 可见性，以及 `HeadsClient`/`ArchaeologyClient`/`CopperGolemClient` 遍历 `PiglinHeadItem.all()`/`DecoratedPotItem.all()`/`CopperGolemStatueItem.all()`/`CopperChestItem.all()` 的 TEISR 钩子。

---

## 3. 同步红线（不得被上游覆盖）

1. `assets/*/sounds/**/*.ogg` 一律不落盘（P1）。
2. `CoreConfig.Assets.sounds` 的字段名与 `ASK` 默认值（P2）。
3. `CustomizeWorldScreen.java`、`SettingsScreen.java` 的自研布局（P3）。
4. `SettingsStyle.blockIcon/familyIcon` 与 `textures/gui/family/` 下仅保留的 RetroFuture 图标（`retrofuture-series.png`、`retrofuturecore.png`；上游 `backport-core.png` / `*-backport.png` 不得恢复）（P4）。
5. `Compat/DynamicTrees*.java`、`changes/SmallFixes.java`、P6 列出的 15 个文件（P5–P7）。
6. `RetroFutureCorePlugin` 的 Actinium 条目与 transformer 顺序（P8）。
7. 全部 `retrofuture*` 命名与 lang 品牌文案（P10）。
8. `TitleLogoTransformer` 对 `GuiWinGame.drawScreen` 的钩子与 `TitleLogo` 的 `GuiScreen` 兼容（P13）。
9. `LootTableTweaks` 及 `PackLootTables.find` / `ModernLoot` 中的脚本改动接入点、`mods.retrofuture.LootTables` 系列（P14）。
10. `retrofuturecore/api/` 整个目录、`SpearClient`/`TridentClient`/`BundleClient`/`SpyglassClient`/`ItemsClient`/`BlocksClient`/`ArchaeologyClient`/`HeadsClient`/`CopperGolemClient`/`WolfClient` 等遍历 API `all()` 的模型/属性/TEISR 钩子、`CrossbowClient.onModelBake`、`ItemLodestoneCompass`/`EntityStrider` 的 `instanceof` 判定、`EntityGlowItemFrame` 的 `frameItem`/`GlowFrameItem`、`ItemTrimTemplate(namespace, pattern)`，以及 `retrofuturebuzzybees/api`、`retrofuturetrickytrials/api` 的兼容转发类（P15）。

---

## 4. 同步流程

上游更新后，对每个变化的模块做三方合并（ours = 本仓库文件，base = 第 1 节基线提交，head = 上游最新）：

```bash
git -C <上游仓库> diff --name-status <基线>..<最新>
git merge-file -p --diff3 <本仓库文件> <基线版本> <上游最新版本>
```

规则：

- 合并结果与 ours 相同 → 跳过；与 head 相同 → 直接写入。
- 冲突且命中第 3 节清单 → 取 ours。
- 冲突但属上游新功能 → 采纳 head，再按 P2/P10 做名称与品牌替换。
- `.lang` 按 key 合并：上游新增 key 取 head，双方都改的保留 ours。
- 上游新增文件 → 改名后复制；上游删除的文件 → 若本仓库无引用则跟随删除。

构建与部署（PowerShell）：

```powershell
cd D:\Github\RetroFutureMod
.\gradlew.bat build
Copy-Item .\build\libs\retrofuture-2.0.0.jar "D:\整合包开发最新版本\.minecraft\mods\retrofuture-2.0.0.jar" -Force
```

构建后自检：jar 内 `.ogg` 数量为 0；`com/canoestudio/retrofuturecore/asm/ActiniumWaterTransformer.class` 存在。
