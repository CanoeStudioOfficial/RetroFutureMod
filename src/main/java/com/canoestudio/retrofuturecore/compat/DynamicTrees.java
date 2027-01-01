package com.canoestudio.retrofuturecore.compat;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Dynamic Trees (modid {@code dynamictrees}) support for every backport. Dynamic Trees grows its own trees in the
 * biomes its biome database says to and cancels 1.12.2's there; nothing here runs without it.
 *
 * <ul>
 *   <li>1.12.2's tree decoration steps aside by the biome that decorates the chunk: Dynamic Trees asks the biome at
 *       the chunk's corner, 1.12.2 decorates with the biome 16 blocks in, so next to a biome it leaves alone (a
 *       backport's cherry grove, pale garden, mangrove swamp ...) the neighbor's static oaks still grew beside its
 *       dynamic ones, and the backport's trees were cancelled where its biome decorated a chunk whose corner was
 *       Dynamic Trees'. Core re-answers the TREE, BIG_SHROOM and CACTUS events by the decorating biome
 *       ({@link DynamicTreesLink#decorate}).</li>
 *   <li>Data packs' worlds put their trees in while a chunk is made, with no event: they ask {@link #replacesTrees},
 *       {@link #replacesCactus} and {@link #replacesFungi} by the biome a tree stands in.</li>
 *   <li>A backport that places trees itself, outside those events, asks {@link #replacesTrees}.</li>
 *   <li>Structures' trees (villages, camps) are Dynamic Trees' where it grows that tree ({@link #grow}).</li>
 *   <li>Where Dynamic Trees has the tree but refuses the spot (its soil, no room), worldgen places nothing, as Dynamic
 *       Trees' own does: a caller asks {@link #has} first and places its static tree only where that is false.</li>
 *   <li>A backport's biome can get Dynamic Trees' trees with its own worldgen JSON ({@link #biomeData}).</li>
 * </ul>
 */
public final class DynamicTrees {

    public static final String MOD_ID = "dynamictrees";

    private static final List<ResourceLocation> BIOME_DATA = new ArrayList<ResourceLocation>();
    private static boolean linked;

    private DynamicTrees() {
    }

    /** Whether Dynamic Trees is installed and Core's link to it works. */
    public static boolean loaded() {
        return linked;
    }

    /** Core pre-init. */
    public static void preInit() {
        if (!ModIds.loaded(MOD_ID)) {
            return;
        }
        try {
            DynamicTreesLink.init(BIOME_DATA);
            linked = true;
            RetroFutureCore.LOGGER.info("Dynamic Trees is installed: the backports' trees step aside where it grows its own.");
        } catch (LinkageError | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Could not link to Dynamic Trees; static and dynamic trees may both generate.", e);
        }
    }

    /**
     * Adds a backport's Dynamic Trees worldgen JSON (Dynamic Trees' own format: {@code select} and {@code apply}
     * entries), read when Dynamic Trees fills its biome database, before the pack's
     * {@code config/dynamictrees/worldgen.json}, which still decides last. Pre-init; does nothing without Dynamic
     * Trees.
     *
     * @param json a resource, {@code new ResourceLocation(modid, "worldgen/dynamictrees.json")} for
     *             {@code assets/<modid>/worldgen/dynamictrees.json}
     */
    public static void biomeData(ResourceLocation json) {
        synchronized (BIOME_DATA) {
            BIOME_DATA.add(json);
        }
    }

    /**
     * @return whether Dynamic Trees grows its own trees in place of 1.12.2's in this biome of this world: its biome
     * database cancels 1.12.2's trees there ({@code cancelvanilla}) and the dimension is not blacklisted. False
     * without Dynamic Trees, on a client world, or when the link fails. A backport placing trees of its own outside
     * the TREE decoration event leaves them out where this is true.
     */
    public static boolean replacesTrees(World world, Biome biome) {
        if (!linked || world == null || world.isRemote || biome == null) {
            return false;
        }
        try {
            return DynamicTreesLink.replacesTrees(world, biome);
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    /** {@link #replacesTrees(World, Biome)} for the biome at a block. */
    public static boolean replacesTrees(World world, BlockPos pos) {
        return linked && world != null && !world.isRemote && replacesTrees(world, world.getBiome(pos));
    }

    /**
     * @return whether Dynamic Trees grows its own cacti in place of 1.12.2's at a block: it replaces the trees there
     * and its {@code vanillaCactusWorldGen} is off
     */
    public static boolean replacesCactus(World world, BlockPos pos) {
        return linked && world != null && replacesCactus(world, world.getBiome(pos));
    }

    /**
     * @return whether Dynamic Trees - Backport grows this biome's huge fungi itself, on every floor of the crimson and
     * warped forests of a Nether Dynamic Trees grows trees in
     */
    public static boolean replacesFungi(World world, Biome biome) {
        if (!linked || world == null || world.isRemote || biome == null || biome.getRegistryName() == null
                || world.provider.getDimensionType() != DimensionType.NETHER) {
            return false;
        }
        String name = biome.getRegistryName().toString();
        String wood = name.equals("retrofuturecore:crimson_forest") ? "crimson" : name.equals("retrofuturecore:warped_forest") ? "warped" : null;
        try {
            // Its first versions grew them where Nether Update Backport's stood, and none where that placed none.
            return wood != null && FungusForests.THERE && DynamicTreesLink.active(world) && DynamicTreesLink.has("dtbackport:" + wood);
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    private static final class FungusForests {
        static final boolean THERE = there();

        private static boolean there() {
            try {
                Class.forName("com.canoestudio.dtbackport.FungusForests", false, DynamicTrees.class.getClassLoader());
                return true;
            } catch (ClassNotFoundException | LinkageError e) {
                return false;
            }
        }
    }

    /** {@link #replacesCactus(World, BlockPos)} for a biome. */
    public static boolean replacesCactus(World world, Biome biome) {
        if (!replacesTrees(world, biome)) {
            return false;
        }
        try {
            return !DynamicTreesLink.vanillaCactus();
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    /**
     * Grows Dynamic Trees' version of one of today's vanilla trees where a structure places it (a village's or a
     * camp's tree), when Dynamic Trees replaces trees in the biome there and has that tree. The caller places its own
     * tree when this returns false.
     *
     * @param pos     where the sapling would stand; the tree roots in the block below
     * @param feature today's configured feature, with or without namespace and {@code _checked}/{@code _bees_*}:
     *                oak, fancy_oak, birch, super_birch, spruce, pine, mega_spruce, mega_pine, jungle_tree,
     *                mega_jungle_tree, acacia, dark_oak (1.12.2's {@code normal_tree}, {@code savanna_tree},
     *                {@code spruce_tree}, {@code pine_tree} too); or another mod's Dynamic Trees species by its
     *                full name ({@code dtbackport:cherry}), grown wherever Dynamic Trees is active in the
     *                dimension, so a backport's own decoration keeps its trees' places
     * @return true if a dynamic tree was grown; false also where Dynamic Trees has the tree but refuses this spot (its
     *         soil, or no room), which {@link #has} tells apart
     */
    public static boolean grow(World world, BlockPos pos, Random random, String feature) {
        String species = taken(world, pos, feature);
        if (species == null) {
            return false;
        }
        GROWING.set(GROWING.get() + 1);
        try {
            return DynamicTreesLink.grow(world, pos, random, species, radius(feature, random));
        } catch (LinkageError | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Dynamic Trees could not grow {} at {}; the static tree is placed.", species, pos, e);
            return false;
        } finally {
            GROWING.set(GROWING.get() - 1);
        }
    }

    /**
     * Whether Dynamic Trees takes this tree here: {@link #grow} would try it (Dynamic Trees has the species, registered
     * and valid, and grows it at this spot: anywhere it runs in the dimension for an add-on's species, where it
     * replaces the biome's trees for one of today's vanilla trees). Worldgen that gets true places no static tree when
     * {@code grow} returns false: Dynamic Trees refused the spot (its soil, no room for the trunk), and its own worldgen
     * leaves a refused spot empty. A sapling's growth (bone meal) still falls back to the static tree.
     *
     * <pre>
     * if (DynamicTrees.has(world, pos, "dtbackport:cherry")) {
     *     DynamicTrees.grow(world, pos, random, "dtbackport:cherry");
     * } else {
     *     staticCherry(world, random, pos);
     * }</pre>
     *
     * Since 1.5.0.
     *
     * @param feature as for {@link #grow}
     */
    public static boolean has(World world, BlockPos pos, String feature) {
        return taken(world, pos, feature) != null;
    }

    /** The species {@link #grow} grows for this tree here, or null where Dynamic Trees does not take it. */
    private static String taken(World world, BlockPos pos, String feature) {
        if (!linked || world == null || world.isRemote || pos == null || feature == null) {
            return null;
        }
        String species = species(feature);
        if (species == null) {
            return null;
        }
        // A backport's own tree (an add-on's species, "modid:name") grows wherever Dynamic Trees runs in the dimension:
        // the backport's biome keeps its decoration, and only its trees become dynamic.
        boolean addOn = species.indexOf(':') >= 0;
        try {
            if (addOn ? !DynamicTreesLink.active(world) : !replacesTrees(world, pos)) {
                return null;
            }
            return DynamicTreesLink.has(species) ? species : null;
        } catch (LinkageError | RuntimeException e) {
            return null;
        }
    }

    private static final ThreadLocal<Integer> GROWING = ThreadLocal.withInitial(() -> 0);

    /**
     * Whether this thread is inside {@link #grow}: a tree being grown now was asked for by a backport's own decoration
     * (which decorates it itself), not placed by Dynamic Trees' biome worldgen. Since 1.5.0.
     */
    public static boolean growing() {
        return GROWING.get() > 0;
    }

    /**
     * The TREE, BIG_SHROOM or CACTUS decoration's result by the biome that decorates the chunk: DENY where Dynamic
     * Trees replaces that biome's trees; a DENY lifted where it does not but replaces the corner biome's (its own
     * handler's answer); otherwise unchanged.
     */
    public static Event.Result decide(boolean cornerReplaced, boolean decoratingReplaced, Event.Result current) {
        if (decoratingReplaced) {
            return Event.Result.DENY;
        }
        return current == Event.Result.DENY && cornerReplaced ? Event.Result.DEFAULT : current;
    }

    /** Dynamic Trees' species for one of today's vanilla tree features, or null where it has none. */
    public static String species(String feature) {
        String f = feature.toLowerCase(Locale.ROOT);
        int colon = f.indexOf(':');
        if (colon > 0 && !f.startsWith("minecraft:")) {
            return f;
        }
        if (colon >= 0) {
            f = f.substring(colon + 1);
        }
        f = f.replace("_checked", "").replaceAll("_bees(_\\d+)?$", "").replace("_on_snow", "");
        switch (f) {
            case "oak":
            case "fancy_oak":
            case "normal_tree":
                return "oak";
            case "birch":
                return "birch";
            case "super_birch":
                return "tallbirch";
            case "spruce":
            case "pine":
            case "spruce_tree":
            case "pine_tree":
                return "spruce";
            case "mega_spruce":
            case "mega_pine":
                return "megaspruce";
            case "jungle_tree":
            case "jungle":
                return "jungle";
            case "mega_jungle_tree":
                return "megajungle";
            case "acacia":
            case "savanna_tree":
                return "acacia";
            case "dark_oak":
                return "darkoak";
            default:
                return null;
        }
    }

    /** Dynamic Trees sizes a tree by the radius of the circle it grows in (2 to 8): fancy and mega trees larger. */
    private static int radius(String feature, Random random) {
        String f = feature.toLowerCase(Locale.ROOT);
        if (f.indexOf(':') > 0 && !f.startsWith("minecraft:") && !f.startsWith("dynamictrees:")) {
            return 8; // an add-on's tree: the leaf map's full width, its own shape decides how much it uses
        }
        if (f.contains("fancy") || f.contains("mega") || f.contains("dark_oak")) {
            return 6 + random.nextInt(3);
        }
        return 4 + random.nextInt(3);
    }

    // ------------------------------------------------------------------
    // Hydration (1..7) and outer leaves, for add-ons that port 1.20 leaves onto Dynamic Trees 1.12.
    //
    // Dynamic Trees 1.12 stores hydration in a 2 bit property, so the block only knows 1..4, while the 1.20 leaves
    // (and the add-ons modeled on them) work with 1..7. The signal means the same thing in both: leaves close to a
    // branch are well hydrated, leaves on the outside are not. These methods widen it to the 1.20 scale by also
    // measuring the distance to the nearest branch, so an add-on's hydration thresholds can be carried over as-is.
    // ------------------------------------------------------------------

    /** The widest hydration the 1.20 leaves know; the canopy radius of a species decides which levels are the outside. */
    public static final int MAX_HYDRATION = 7;

    /**
     * Registers a block as the outer leaves (the "fur" grown around Better End trees).
     *
     * @param block  the outer leaves block
     * @param states gives the state of that block for a side; {@code null} leaves the side bare
     */
    public static void outerLeaves(net.minecraft.block.Block block,
                                   java.util.function.Function<net.minecraft.util.EnumFacing, net.minecraft.block.state.IBlockState> states) {
        if (!linked || block == null || states == null) {
            return;
        }
        try {
            DynamicTreesLink.registerOuterLeaves(block, states);
        } catch (LinkageError | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Could not register {} as outer leaves.", block.getRegistryName(), e);
        }
    }

    public static boolean isOuterLeaves(net.minecraft.block.state.IBlockState state) {
        if (!linked || state == null) {
            return false;
        }
        try {
            return DynamicTreesLink.isOuterLeaves(state);
        } catch (LinkageError | RuntimeException e) {
            return false;
        }
    }

    /**
     * @return the hydration of the dynamic leaves at this position on the 1.20 scale (1..7),
     * or 0 when the position does not hold dynamic leaves
     */
    public static int hydration(World world, BlockPos pos) {
        if (!linked || world == null || world.isRemote || pos == null) {
            return 0;
        }
        try {
            return DynamicTreesLink.hydration(world, pos);
        } catch (LinkageError | RuntimeException e) {
            return 0;
        }
    }

    /** Widens a Dynamic Trees 1.12 hydration value (1..4) onto the 1.20 scale (1..7). */
    public static int hydration(int stored) {
        int clamped = stored < 1 ? 1 : (stored > 4 ? 4 : stored);
        return clamped * 2 - 1;
    }

    /** @return the hydration at or below which the leaves are the outer ones, for a leaves' smother value */
    public static int outerHydration(int smotherLeavesMax) {
        int radius = smotherLeavesMax < 1 ? 1 : (smotherLeavesMax > MAX_HYDRATION ? MAX_HYDRATION : smotherLeavesMax);
        return MAX_HYDRATION + 1 - radius;
    }

    /**
     * Grows the outer leaves around a leaf according to its hydration, the 1.20 behaviour: only the leaves on the
     * outside of the canopy carry them.
     *
     * @param smotherLeavesMax the leaves' smother value, which is also their canopy radius in the 1.20 model
     * @return 0 when nothing happened, 1 when outer leaves were placed
     */
    public static int updateOuterLeaves(World world, BlockPos pos, int smotherLeavesMax) {
        if (!linked || world == null || world.isRemote || pos == null) {
            return 0;
        }
        try {
            return DynamicTreesLink.updateOuterLeaves(world, pos, smotherLeavesMax);
        } catch (LinkageError | RuntimeException e) {
            return 0;
        }
    }
}
