package com.canoestudio.retrofuturecore.ownership;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class BlockOwnership {

    private static final Map<String, String> OWNERS = new LinkedHashMap<String, String>();

    private static final Map<String, BooleanSupplier> PROVIDES = new HashMap<String, BooleanSupplier>();

    private static final Map<String, BooleanSupplier> PROVIDES_NAME = new HashMap<String, BooleanSupplier>();

    static {
        // RetroFutureCore (since 1.5.1): 1.13's blocks Village & Pillage shipped first for its villages, that Update
        // Aquatic and Trails & Tales copy, and the sea pickle (V&P's first, Update Aquatic's until 1.3.0). Core registers
        // them in every game under names that never change (shared/SharedBlocks); with an older V&P or Update Aquatic
        // installed, SharedBlocks.preInit hands each group back to that mod as Core 1.5.0's table had it.
        String core = "retrofuturecore";
        for (String wood : new String[] {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"}) {
            own(core, "stripped_" + wood + "_log", "stripped_" + wood + "_wood");
            if (!"oak".equals(wood)) {
                // 1.12.2 already has oak's.
                own(core, wood + "_trapdoor", wood + "_button", wood + "_pressure_plate");
            }
        }
        own(core, "blue_ice", "sea_pickle");

        // Village & Pillage Backport (1.14): the smithing table, which Nether Update (netherite) and Trails & Tales
        // (templates) copy.
        own("retrofuturevillageandpillage", "smithing_table");

        // Caves & Cliffs Backport (1.17): tuff and the copper set, which Tricky Trials (1.21) copies.
        String cc = "retrofuturelushcave";
        own(cc, "tuff", "copper_ore", "raw_copper_block");
        for (String stage : new String[] {"", "exposed_", "weathered_", "oxidized_"}) {
            String block = stage.isEmpty() ? "copper_block" : stage + "copper";
            for (String waxed : new String[] {"", "waxed_"}) {
                own(cc, waxed + block, waxed + stage + "cut_copper", waxed + stage + "cut_copper_stairs",
                        waxed + stage + "cut_copper_slab", waxed + stage + "cut_copper_double_slab");
            }
        }

        // Wild Update Backport (1.19): the sculk sensor, which Trails & Tales (1.20) copies for its calibrated one.
        own("retrofuturethewildupdate", "sculk_sensor");
        // Amethyst and its geodes' layers, which Trails & Tales (1.20) copies for the calibrated sculk sensor and
        // the amethyst trim.
        own(cc, "amethyst_block", "budding_amethyst", "small_amethyst_bud", "medium_amethyst_bud",
                "large_amethyst_bud", "amethyst_cluster", "calcite", "smooth_basalt");

        // Tricky Trials Backport (1.21.5's leaf litter), which Game Drops Backport's dappled forest drops from its poplars.
        own("retrofuturetrickytrials", "leaf_litter");
    }

    private BlockOwnership() {
    }

    private static void own(String modId, String... paths) {
        for (String path : paths) {
            OWNERS.put(path, modId);
        }
    }

    public static synchronized boolean declare(String ownerModId, String... paths) {
        boolean all = true;
        for (String path : paths) {
            String owner = OWNERS.get(path);
            if (owner == null || ownerModId.startsWith(owner + ":")) {
                // An owner may hand its own block to a pseudo-owner of its own ("modid:switched_off", never a
                // loaded mod) to say it does not register it in this game.
                OWNERS.put(path, ownerModId);
            } else if (!owner.equals(ownerModId)) {
                all = false;
            }
        }
        return all;
    }

    public static synchronized void reassign(String ownerModId, String... paths) {
        for (String path : paths) {
            OWNERS.put(path, ownerModId);
        }
    }

    public static synchronized void provides(String ownerModId, BooleanSupplier registering) {
        PROVIDES.put(ownerModId, registering);
    }

    public static synchronized void provides(String ownerModId, BooleanSupplier registering, String... paths) {
        for (String path : paths) {
            PROVIDES_NAME.put(path, registering);
        }
    }

    @Nullable
    public static synchronized String owner(String path) {
        return OWNERS.get(path);
    }

    public static synchronized boolean ownerProvides(String path) {
        String owner = OWNERS.get(path);
        if (owner == null || !Loader.isModLoaded(owner)) {
            return false;
        }
        BooleanSupplier one = PROVIDES_NAME.get(path);
        if (one != null) {
            return one.getAsBoolean();
        }
        BooleanSupplier registering = PROVIDES.get(owner);
        return registering == null || registering.getAsBoolean();
    }

    public static boolean shouldRegister(String modId, String path) {
        return modId.equals(owner(path)) || !ownerProvides(path);
    }

    @Nullable
    public static Block block(String path) {
        if (!ownerProvides(path)) {
            return null;
        }
        ResourceLocation name = new ResourceLocation(owner(path), path);
        Block block = ForgeRegistries.BLOCKS.containsKey(name) ? ForgeRegistries.BLOCKS.getValue(name) : null;
        return block == null || block == Blocks.AIR ? null : block;
    }

    @Nullable
    public static Block resolve(String path, String fallbackModId) {
        Block owned = block(path);
        if (owned != null) {
            return owned;
        }
        ResourceLocation name = new ResourceLocation(fallbackModId, path);
        Block block = ForgeRegistries.BLOCKS.containsKey(name) ? ForgeRegistries.BLOCKS.getValue(name) : null;
        return block == null || block == Blocks.AIR ? null : block;
    }

    public static synchronized Map<String, String> table() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, String>(OWNERS));
    }
}
