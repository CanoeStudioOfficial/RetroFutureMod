package com.canoestudio.retrofuturethewildupdate.changes;

import com.canoestudio.retrofuturethewildupdate.ModConfig;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.SetCount;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class RulesEvents {

    private RulesEvents() {
    }

    public static void init() {
        if (Loader.isModLoaded("fluidlogged_api")) {
            try {
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(
                        Class.forName("com.canoestudio.retrofuturethewildupdate.changes.LeavesWater"));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void worldLoad(WorldEvent.Load event) {
        if (event.getWorld().isRemote || !RulesHooks.rulesOn()) {
            return;
        }
        addRules(event.getWorld().getGameRules());
    }

    public static void addRules(GameRules rules) {
        for (String[] rule : RulesHooks.RULES) {
            if (!rules.hasRule(rule[0])) {
                rules.addGameRule(rule[0], rule[1], "true".equals(rule[1]) || "false".equals(rule[1])
                        ? GameRules.ValueType.BOOLEAN_VALUE : GameRules.ValueType.NUMERICAL_VALUE);
            }
        }
    }

    @SubscribeEvent
    public static void fluidSource(BlockEvent.CreateFluidSourceEvent event) {
        if (!RulesHooks.rulesOn()) {
            return;
        }
        World world = event.getWorld();
        Material m = event.getState().getMaterial();
        if (m == Material.WATER && !RulesHooks.bool(world, RulesHooks.WATER_SOURCES, true)) {
            event.setResult(Event.Result.DENY);
        } else if (m == Material.LAVA && RulesHooks.bool(world, RulesHooks.LAVA_SOURCES, false)) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    // ------------------------------------------------------------------------------------------

    public static boolean noSpawnOn(Block block) {
        return block == Blocks.CHORUS_FLOWER || ItemChanges.isScaffolding(block.getRegistryName());
    }

    @SubscribeEvent
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.isSpawner() || !ChangesHooks.on(ModConfig.changes.spawnBlocks)) {
            return;
        }
        BlockPos below = new BlockPos(event.getX(), event.getY(), event.getZ()).down();
        if (noSpawnOn(event.getWorld().getBlockState(below).getBlock())) {
            event.setResult(Event.Result.DENY);
        }
    }

    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void loot(LootTableLoadEvent event) {
        if (!LootTableList.CHESTS_SPAWN_BONUS_CHEST.equals(event.getName()) || !ChangesHooks.on(ModConfig.changes.mangroveBonusChest)) {
            return;
        }
        Block log = Owners.ourBlock("mangrove_log");
        LootPool pool = null;
        for (String name : new String[] {"pool3", "main", "pool1", "pool2"}) {
            LootPool p = event.getTable().getPool(name);
            if (p != null && p.getEntry("minecraft:log2") != null) {
                pool = p;
            }
        }
        if (log == null || pool == null) {
            RetroFutureWildUpdate.LOGGER.warn("The bonus chest loot table is not vanilla's; no mangrove logs were added to it.");
            return;
        }
        pool.addEntry(mangroveLogs(Item.getItemFromBlock(log)));
    }

    static LootEntry mangroveLogs(Item log) {
        LootCondition[] none = new LootCondition[0];
        LootFunction[] count = {new SetCount(none, new RandomValueRange(1.0F, 3.0F))};
        return new LootEntryItem(log, 3, 0, count, none, "retrofuturethewildupdate:mangrove_log");
    }
}
