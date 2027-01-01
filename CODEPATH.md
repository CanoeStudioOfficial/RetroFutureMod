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
| `CavesCliffsBackport` | `cavesandcliffsbackport` | `cavesandcliffsbackport` | `CavesAndCliffsBackport` | `retrofuturelushcave` | `retrofuturelushcave` | `RetroFutureLushCave` | `a3f99e3` (1.5.4) |
| `UpdateAquaticBackport` | `updateaquaticbackport` | `updateaquaticbackport` | `UpdateAquaticBackport` | `retrofutureupdateaquatic` | `retrofutureupdateaquatic` | `RetroFutureUpdateAquatic` | `615331b` (1.6.3) |
| `VillagerBackport` | `villagerbackport` | `villagerbackport` | `VillagerBackport` | `retrofuturevillageandpillage` | `retrofuturevillageandpillage` | `RetroFutureVillageAndPillage` | `84ac930` (2.11.2) |
| `BuzzyBeesBackport` | `buzzybeesbackport` | `buzzybeesbackport` | `BuzzyBeesBackport` | `retrofuturebuzzybees` | `retrofuturebuzzybees` | `RetroFutureBuzzyBees` | `c0c0819` (1.4.3) |
| `NetherUpdateBackport` | `netherupdatebackport` | `netherupdatebackport` | `NetherUpdateBackport` | `retrofuturenetherupdate` | `retrofuturenetherupdate` | `RetroFutureNetherUpdate` | `87ebebc` (1.5.2) |
| `WildUpdateBackport` | `wildupdatebackport` | `wildupdatebackport` | `WildUpdateBackport` | `retrofuturethewildupdate` | `retrofuturethewildupdate` | `RetroFutureWildUpdate` | `80d7fad` (1.4.4) |
| `TrailsAndTalesBackport` | `trailsandtalesbackport` | `trailsandtalesbackport` | `TrailsAndTalesBackport` | `retrofuturetrailsandtales` | `retrofuturetrailsandtales` | `RetroFutureTrailsAndTales` | `5d9cf2e` (1.3.1) |
| `TrickyTrialsBackport` | `trickytrialsbackport` | `trickytrialsbackport` | `TrickyTrialsBackport` | `retrofuturetrickytrials` | `retrofuturetrickytrials` | `RetroFutureTrickyTrials` | `7fb053d` (1.4.3) |
| `GameDropsBackport` | `gamedropsbackport` | `gamedropsbackport` | `GameDropsBackport` | `retrofuturegamedrops` | `retrofuturegamedrops` | `RetroFutureGameDrops` | `6668d20` (1.4.1) |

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
