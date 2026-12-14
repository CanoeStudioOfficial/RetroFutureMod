package com.canoestudio.retrofuturelushcave.lush;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryEmpty;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.SetCount;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class LushLoot {

    public static final ResourceLocation SHIPWRECK_SUPPLY = new ResourceLocation("retrofutureupdateaquatic", "chests/shipwreck_supply");
    static final String MOSS_PLACEHOLDER = "minecraft:moss_block";
    public static final String GLOW_BERRIES_ENTRY = RetroFutureLushCave.MOD_ID + ":glow_berries";
    public static final String MOSS_ENTRY = RetroFutureLushCave.MOD_ID + ":moss_block";

    private LushLoot() {
    }

    @SubscribeEvent
    public static void lootLoad(LootTableLoadEvent event) {
        if (!LushContent.enabled()) {
            return;
        }
        if (LootTableList.CHESTS_ABANDONED_MINESHAFT.equals(event.getName())) {
            LootPool pool = event.getTable().getPool("pool1");
            if (pool != null && pool.getEntry("minecraft:iron_ingot") != null) {
                add(pool, LushContent.glowBerries, 15, 3, 6, GLOW_BERRIES_ENTRY);
            }
        } else if (SHIPWRECK_SUPPLY.equals(event.getName())) {
            LootPool pool = event.getTable().getPool("pool0");
            if (pool == null) {
                return;
            }
            LootEntry placeholder = pool.getEntry(MOSS_PLACEHOLDER);
            if (placeholder instanceof LootEntryEmpty) {
                pool.removeEntry(MOSS_PLACEHOLDER);
            }
            add(pool, LushContent.moss == null ? null : Item.getItemFromBlock(LushContent.moss), 7, 1, 4, MOSS_ENTRY);
        }
    }

    private static void add(LootPool pool, @Nullable Item item, int weight, int min, int max, String name) {
        if (item == null || pool.getEntry(name) != null) {
            return;
        }
        LootFunction[] count = {new SetCount(new LootCondition[0], new RandomValueRange(min, max))};
        pool.addEntry(new LootEntryItem(item, weight, 0, count, new LootCondition[0], name));
    }
}
