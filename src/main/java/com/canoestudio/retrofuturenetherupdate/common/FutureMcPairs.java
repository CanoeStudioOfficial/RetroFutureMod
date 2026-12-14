package com.canoestudio.retrofuturenetherupdate.common;

import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;
import com.canoestudio.retrofuturecore.migrate.FutureMcTable;
import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class FutureMcPairs {

    static final List<String> SAME_BLOCKS = Collections.unmodifiableList(Arrays.asList(
            "ancient_debris", "chain", "netherite_block", "soul_soil",
            // Village & Pillage's, which this mod copies only when that mod is absent.
            "lantern", "smithing_table", "stone_brick_wall", "mossy_stone_brick_wall"));

    static final String[][] RENAMED_BLOCKS = {
            {"soul_fire_lantern", "soul_lantern"},
            {"soul_fire_torch", "soul_torch"},
    };

    static final List<String> SAME_ITEMS = Collections.unmodifiableList(Arrays.asList(
            "netherite_ingot", "netherite_scrap",
            "netherite_sword", "netherite_shovel", "netherite_pickaxe", "netherite_axe", "netherite_hoe",
            "netherite_helmet", "netherite_chestplate", "netherite_leggings", "netherite_boots"));

    static final String[][] RENAMED_ITEMS = {
            {"record_pigstep", "music_disc_pigstep"},
    };

    static final String THEIR_DEBRIS_GENERATOR = "thedarkcolour.futuremc.world.gen.feature.AncientDebrisWorldGen";

    private FutureMcPairs() {
    }

    public static List<String[]> blockPairs() {
        List<String[]> pairs = new ArrayList<String[]>();
        for (String name : SAME_BLOCKS) {
            pairs.add(new String[] {name, name});
        }
        for (String[] pair : RENAMED_BLOCKS) {
            pairs.add(new String[] {pair[1], pair[0]});
        }
        return pairs;
    }

    public static List<String[]> itemPairs() {
        List<String[]> pairs = new ArrayList<String[]>();
        for (String name : SAME_ITEMS) {
            pairs.add(new String[] {name, name});
        }
        for (String[] pair : RENAMED_ITEMS) {
            pairs.add(new String[] {pair[1], pair[0]});
        }
        return pairs;
    }

    public static void preInit() {
        FutureMcTable.Contributor table = FutureMcTable.contributor(RetroFutureNetherUpdate.MOD_ID, () -> ModConfig.compat.convertRemoved);
        for (String[] pair : RENAMED_BLOCKS) {
            table.rename(pair[0], RetroFutureNetherUpdate.MOD_ID + ":" + pair[1]);
        }
        // Theirs faces the player; Village & Pillage's table, which ours copies, has one state.
        table.ignoreProperty("smithing_table", "facing");
        table.items((path, damage) -> {
            for (String[] pair : RENAMED_ITEMS) {
                if (pair[0].equals(path)) {
                    Item ours = Owners.ours(pair[1]);
                    return ours == null ? null : new FutureMcTable.ItemTarget(ours, 0);
                }
            }
            return null;
        });
        table.recordedStates("/assets/retrofuturenetherupdate/migration/futuremc_states.json");

        DuplicateBlocks.register(RetroFutureNetherUpdate.MOD_ID, FutureMcTable.FUTURE_MC, () -> ModConfig.compat.duplicates,
                FutureMcPairs::blockPairs);
        // Backport Core hides each item, the other mod's Kotlin items too (whose setCreativeTab refuses null), and
        // removes their recipes.
        DuplicateBlocks.registerItems(FutureMcPairs::itemsToHide);
        // Ours checks DuplicateBlocks itself (AncientDebrisGeneration), so with theirs kept it stops on its own;
        // with ours kept, Core takes theirs out of Forge's list in post-init.
        DuplicateBlocks.registerGenerator(RetroFutureNetherUpdate.MOD_ID, FutureMcTable.FUTURE_MC, () -> ModConfig.compat.duplicates,
                THEIR_DEBRIS_GENERATOR);
    }

    public static List<Item> itemsToHide() {
        List<Item> hide = new ArrayList<Item>();
        DuplicateBlocks.Keep keep = ModConfig.compat.duplicates;
        if (keep == DuplicateBlocks.Keep.BOTH || !Loader.isModLoaded(FutureMcTable.FUTURE_MC)) {
            return hide;
        }
        for (String[] pair : itemPairs()) {
            Item ours = item(RetroFutureNetherUpdate.MOD_ID, pair[0]);
            Item theirs = item(FutureMcTable.FUTURE_MC, pair[1]);
            if (ours != null && theirs != null) {
                hide.add(keep == DuplicateBlocks.Keep.OURS ? theirs : ours);
            }
        }
        return hide;
    }
    @Nullable
    static Item item(String modId, String name) {
        ResourceLocation key = new ResourceLocation(modId, name);
        Item item = ForgeRegistries.ITEMS.containsKey(key) ? ForgeRegistries.ITEMS.getValue(key) : null;
        return item == null || item.getRegistryName() == null || !key.equals(item.getRegistryName()) ? null : item;
    }

    @Nullable
    static Block block(String modId, String name) {
        ResourceLocation key = new ResourceLocation(modId, name);
        Block block = ForgeRegistries.BLOCKS.containsKey(key) ? ForgeRegistries.BLOCKS.getValue(key) : null;
        return block == null || block == Blocks.AIR || !key.equals(block.getRegistryName()) ? null : block;
    }

    public static void postInit() {
        DuplicateBlocks.Keep keep = ModConfig.compat.duplicates;
        if (keep == DuplicateBlocks.Keep.BOTH || !Loader.isModLoaded(FutureMcTable.FUTURE_MC)) {
            return;
        }
        Block ourDebris = block(RetroFutureNetherUpdate.MOD_ID, "ancient_debris");
        Block theirDebris = block(FutureMcTable.FUTURE_MC, "ancient_debris");
        if (ourDebris == null || theirDebris == null) {
            return;
        }
        Item hidden = Item.getItemFromBlock(keep == DuplicateBlocks.Keep.OURS ? theirDebris : ourDebris);
        Item scrap = item(keep == DuplicateBlocks.Keep.OURS ? RetroFutureNetherUpdate.MOD_ID : FutureMcTable.FUTURE_MC, "netherite_scrap");
        if (scrap != null && FurnaceRecipes.instance().getSmeltingResult(new ItemStack(hidden)).isEmpty()) {
            GameRegistry.addSmelting(hidden, new ItemStack(scrap), 2.0F);
        }
    }
}