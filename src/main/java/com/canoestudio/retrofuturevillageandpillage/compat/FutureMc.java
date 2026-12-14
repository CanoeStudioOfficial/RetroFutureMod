package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class FutureMc {

    public static final String MOD_ID = "futuremc";

    public enum Duplicates {
        KEEP_OURS,
        KEEP_FUTURE_MC,
        SHOW_BOTH
    }

    private static final String[][] SHARED = {
            {"barrel", "fisherman"},
            {"composter", "farmer"},
            {"cartography_table", "cartographer"},
            {"fletching_table", "fletcher"},
            {"smithing_table", "tool"},
            {"loom", "shepherd"},
            {"blast_furnace", "armor"},
            {"smoker", "butcher"},
            {"grindstone", "weapon"},
            {"stonecutter", "mason"},
            {"bell", null},
            {"lantern", null},
    };

    private FutureMc() {
    }

    public static boolean isLoaded() {
        return Loader.isModLoaded(MOD_ID);
    }

    public static void register() {
        DuplicateBlocks.register(RetroFutureVillageAndPillage.MOD_ID, MOD_ID, FutureMc::keep, FutureMc::pairs);
        // Backport Core's shared blocks, which this mod had until 2.8.1, by the same setting.
        DuplicateBlocks.register("retrofuturecore", MOD_ID, FutureMc::keep, FutureMc::sharedPairs);
        // Sweet berries are an item without a block item, so they are not in the block pairs.
        DuplicateBlocks.registerItems(com.canoestudio.retrofuturevillageandpillage.fox.FoxContent::hiddenItems);
    }

    private static DuplicateBlocks.Keep keep() {
        switch (ModConfig.compat.futureMcDuplicates) {
            case KEEP_FUTURE_MC:
                return DuplicateBlocks.Keep.THEIRS;
            case SHOW_BOTH:
                return DuplicateBlocks.Keep.BOTH;
            default:
                return DuplicateBlocks.Keep.OURS;
        }
    }

    private static List<String[]> pairs() {
        // The workstations share names outright; the 1.14 building blocks mostly do, but Future
        // MC calls its standing signs "spruce_standing_sign" where 1.14 says "spruce_sign".
        List<String[]> names = new ArrayList<String[]>();
        for (String[] shared : SHARED) {
            names.add(new String[] {shared[0], shared[0]});
        }
        if (com.canoestudio.retrofuturevillageandpillage.building.BuildingContent.enabled()) {
            names.addAll(com.canoestudio.retrofuturevillageandpillage.building.BuildingContent.futureMcPairs());
        }
        return names;
    }

    private static List<String[]> sharedPairs() {
        List<String[]> names = new ArrayList<String[]>();
        for (String path : com.canoestudio.retrofuturecore.shared.SharedBlocks.woodNames()) {
            if (!path.endsWith("_button") && !path.endsWith("_pressure_plate")
                    && com.canoestudio.retrofuturecore.shared.SharedBlocks.registers(path)) {
                names.add(new String[] {path, path});
            }
        }
        // And the campfire, also Core's since 2.8.1.
        if (com.canoestudio.retrofuturecore.shared.SharedBlocks.registers("campfire")) {
            names.add(new String[] {"campfire", "campfire"});
        }
        return names;
    }

    public static List<String> mappings() {
        if (!ModConfig.compat.futureMcWorkstations || !isLoaded()) {
            return Collections.emptyList();
        }

        List<String> entries = new ArrayList<String>();

        for (String[] shared : SHARED) {
            if (shared[1] != null) {
                entries.add(MOD_ID + ":" + shared[0] + "=" + shared[1]);
            }
        }

        return entries;
    }

    public static boolean isHidden(Block block) {
        return DuplicateBlocks.isHidden(block);
    }

    public static Block preferred(Block block) {
        return DuplicateBlocks.preferred(block);
    }

    public static IBlockState preferred(IBlockState state, @Nullable Map<String, String> extra) {
        return DuplicateBlocks.preferred(state, extra);
    }

    public static Set<Item> hiddenItems() {
        return DuplicateBlocks.hiddenItems();
    }

    public static void removeLateRecipes() {
        DuplicateBlocks.removeLateRecipes();
    }
}
