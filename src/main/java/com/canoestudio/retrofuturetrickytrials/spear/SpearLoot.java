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

/**
 * 1.21.11's spears in chest loot, each where 1.21.11 has it and in the table that owns that chest here:
 * <ul>
 * <li>Village weaponsmith: an iron spear (weight 5) and a copper spear (7), beside the iron sword. 1.12.2's one
 * village smith chest ({@code minecraft:chests/village_blacksmith}) and Village &amp; Pillage's weaponsmith.</li>
 * <li>End city treasure: a diamond spear (3), enchanted at levels 20-39 as the diamond sword there.</li>
 * <li>Bastion treasure (Nether Update): two diamond spears (6 each), one 80-100% worn and randomly enchanted, as the two
 * diamond swords.</li>
 * <li>Buried treasure (an iron spear, 1) and ocean ruins (a stone spear, 2) are Update Aquatic's: its tables hold an
 * empty entry of that weight named for the spear, which becomes the spear.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class SpearLoot {

    private static final LootCondition[] NONE = new LootCondition[0];
    private static final String[] POOLS = {"main", "pool0", "pool1", "pool2", "pool3", "pool4", "barter"};

    /** The tables spears went into, for the self-test. */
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

    /** Update Aquatic's empty entry named for the spear, replaced by the spear at its weight. */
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

    /**
     * 1.12.2's {@code enchant_randomly} with every enchantment a spear takes: 1.12.2's asks each enchantment's type,
     * and the melee ones (1.21.11's {@code enchantable/melee_weapon}) fit swords only.
     */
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
