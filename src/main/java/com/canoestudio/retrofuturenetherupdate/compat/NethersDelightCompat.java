package com.canoestudio.retrofuturenetherupdate.compat;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Nether's Delight Legacy (modid {@code nethers_delight_legacy}) compat, the part that runs in game. The bytecode
 * part, {@code asm.NethersDelightTransformer}, points that mod at this mod's blocks, items, mobs, biome and
 * bartering table. This adds what it only does through other mods' own systems:
 * <ul>
 *   <li>The netherite machete: a diamond machete and a netherite ingot on the smithing table. That mod registers
 *       it only in Future MC's, Netherized's or Farmer's Future Delight's table.</li>
 *   <li>The {@code blockCampfire} ore name for the campfire (RetroFutureCore's, or whichever mod adds one named
 *       {@code campfire}). That mod gives it only to Future MC's and Farmer's Future Delight's, and its blackstone
 *       stove recipe needs it.</li>
 * </ul>
 * Hoglin loin cooks on the campfire already: it is a food with a furnace recipe.
 * Names no type of that mod, so nothing happens without it.
 */
public final class NethersDelightCompat {

    public static final String MOD_ID = "nethers_delight_legacy";

    private NethersDelightCompat() {
    }

    public static boolean active() {
        return ModIds.loaded(MOD_ID);
    }

    /** From post-init. */
    public static void postInit() {
        if (!active()) {
            return;
        }
        Item diamond = ForgeRegistries.ITEMS.getValue(new ResourceLocation(MOD_ID, "diamond_machete"));
        Item netherite = ForgeRegistries.ITEMS.getValue(new ResourceLocation(MOD_ID, "netherite_machete"));
        if (diamond != null && netherite != null) {
            SmithingUpgrades.add(diamond, null, new ItemStack(netherite), RetroFutureNetherUpdate.MOD_ID);
        }
        int campfires = 0;
        for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) {
            ResourceLocation id = item.getRegistryName();
            if (id != null && "campfire".equals(id.getPath()) && !hasOre(item, "blockCampfire")) {
                OreDictionary.registerOre("blockCampfire", item);
                campfires++;
            }
        }
        RetroFutureNetherUpdate.LOGGER.info("Nether's Delight Legacy: netherite machete upgrade {}, {} campfire(s) given blockCampfire.",
                diamond != null && netherite != null ? "added" : "not found", campfires);
    }

    private static boolean hasOre(Item item, String ore) {
        for (ItemStack stack : OreDictionary.getOres(ore, false)) {
            if (stack.getItem() == item) {
                return true;
            }
        }
        return false;
    }
}
