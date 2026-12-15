package com.canoestudio.retrofuturetrickytrials.spear;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Owners;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.EnchantWithLevels;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.SetDamage;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class SpearLoot {

    private static final LootCondition[] NONE = new LootCondition[0];
    private static final String[] POOLS = {"main", "pool0", "pool1", "pool2", "pool3", "pool4", "barter"};

    public static final List<String> ADDED = new ArrayList<String>();

    private SpearLoot() {
    }

    @SubscribeEvent
    public static void onLootLoad(LootTableLoadEvent event) {
        if (!SpearContent.enabled()) {
            return;
        }
        String name = event.getName().toString();
        LootTable table = event.getTable();
        boolean added;
        if ("minecraft:chests/village_blacksmith".equals(name) || (Owners.VILLAGE_AND_PILLAGE + ":chests/village/village_weaponsmith").equals(name)) {
            LootPool pool = poolWith(table, "minecraft:iron_sword");
            added = pool != null;
            if (added) {
                add(pool, SpearTier.IRON, 5, "");
                add(pool, SpearTier.COPPER, 7, "");
            }
        } else if ("minecraft:chests/end_city_treasure".equals(name)) {
            LootPool pool = poolWith(table, "minecraft:diamond_sword");
            added = pool != null;
            if (added) {
                add(pool, SpearTier.DIAMOND, 3, "", new EnchantWithLevels(NONE, new RandomValueRange(20.0F, 39.0F), true));
            }
        } else if ((Owners.NETHER_UPDATE + ":chests/bastion_treasure").equals(name)) {
            LootPool pool = poolWith(table, "minecraft:diamond_sword");
            added = pool != null;
            if (added) {
                add(pool, SpearTier.DIAMOND, 6, "_worn", new SetDamage(NONE, new RandomValueRange(0.8F, 1.0F)), new EnchantRandomly());
                add(pool, SpearTier.DIAMOND, 6, "");
            }
        } else if ((Owners.UPDATE_AQUATIC + ":chests/buried_treasure").equals(name)) {
            added = fillPlaceholder(table, SpearTier.IRON);
        } else if ((Owners.UPDATE_AQUATIC + ":chests/underwater_ruin_big").equals(name)
                || (Owners.UPDATE_AQUATIC + ":chests/underwater_ruin_small").equals(name)) {
            added = fillPlaceholder(table, SpearTier.STONE);
        } else {
            return;
        }
        if (added) {
            ADDED.add(name);
        } else {
            RetroFutureTrickyTrials.LOGGER.warn("Spear loot: {} has no pool to take spears.", name);
        }
    }

    private static boolean fillPlaceholder(LootTable table, SpearTier tier) {
        String placeholder = "minecraft:" + tier.itemName;
        LootPool pool = poolWith(table, placeholder);
        if (pool == null) {
            return false;
        }
        LootEntry empty = pool.removeEntry(placeholder);
        add(pool, tier, empty.getEffectiveWeight(0.0F), "");
        return true;
    }

    private static void add(LootPool pool, SpearTier tier, int weight, String suffix, LootFunction... functions) {
        String id = RetroFutureTrickyTrials.MOD_ID + ":" + tier.itemName + suffix;
        if (pool.getEntry(id) == null) {
            pool.addEntry(new LootEntryItem(SpearContent.spear(tier), weight, 0, functions, NONE, id));
        }
    }

    @Nullable
    private static LootPool poolWith(LootTable table, String entry) {
        for (String name : POOLS) {
            LootPool pool = table.getPool(name);
            // An entry is named by its item, with or without "minecraft:" (Nether Update's bastion writes it bare).
            if (pool != null && (pool.getEntry(entry) != null || pool.getEntry(entry.substring(entry.indexOf(':') + 1)) != null)) {
                return pool;
            }
            // Village & Pillage numbers its entries: "minecraft:iron_sword#6".
            for (int i = 0; pool != null && i < 64; i++) {
                if (pool.getEntry(entry + "#" + i) != null) {
                    return pool;
                }
            }
        }
        return null;
    }

    static final class EnchantRandomly extends LootFunction {
        EnchantRandomly() {
            super(NONE);
        }

        @Override
        public ItemStack apply(ItemStack stack, Random rand, LootContext context) {
            List<Enchantment> fits = new ArrayList<Enchantment>();
            for (Enchantment e : Enchantment.REGISTRY) {
                if (e.canApply(stack) || stack.getItem().canApplyAtEnchantingTable(stack, e)) {
                    fits.add(e);
                }
            }
            if (fits.isEmpty()) {
                return stack;
            }
            Enchantment e = fits.get(rand.nextInt(fits.size()));
            stack.addEnchantment(e, MathHelper.getInt(rand, e.getMinLevel(), e.getMaxLevel()));
            return stack;
        }
    }
}
