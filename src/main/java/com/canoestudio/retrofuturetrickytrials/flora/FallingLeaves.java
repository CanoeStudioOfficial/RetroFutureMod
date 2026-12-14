package com.canoestudio.retrofuturetrickytrials.flora;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.palegarden.BlockPaleOakLeaves;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class FallingLeaves {

    public static final float CHANCE = 0.01F;

    public static final int AZALEA = 0x70922D;

    private static final Set<ResourceLocation> OWN_PARTICLES = new HashSet<ResourceLocation>(Arrays.asList(
            new ResourceLocation("retrofuturetrailsandtales", "cherry_leaves"),
            new ResourceLocation("retrofuturegamedrops", "red_poplar_leaves"),
            new ResourceLocation("retrofuturegamedrops", "orange_poplar_leaves"),
            new ResourceLocation("retrofuturegamedrops", "yellow_poplar_leaves")));

    private static final Set<ResourceLocation> AZALEA_LEAVES = new HashSet<ResourceLocation>(Arrays.asList(
            new ResourceLocation("retrofuturelushcave", "azalea_leaves"),
            new ResourceLocation("retrofuturelushcave", "flowering_azalea_leaves")));

    private static final Map<IBlockState, IBlockState> SOURCES = new ConcurrentHashMap<IBlockState, IBlockState>();
    private static final IBlockState NONE = Blocks.AIR.getDefaultState();

    private static boolean dtLooked;
    private static Class<?> dtLeaves;
    private static Method dtProperties;
    private static Method dtPrimitive;

    private FallingLeaves() {
    }

    public static boolean on() {
        return FloraContent.enabled() && ModConfig.flora.fallingLeaves;
    }

    public static IBlockState source(IBlockState state) {
        if (!(state.getBlock() instanceof BlockLeaves)) {
            return null;
        }
        // Block states are singletons; the answer for one never changes, and this runs for every leaves block the
        // client's ambient loop picks (about 1300 blocks a tick).
        IBlockState known = SOURCES.get(state);
        if (known == null) {
            IBlockState found = judge(state);
            known = found == null ? NONE : found;
            SOURCES.put(state, known);
        }
        return known == NONE ? null : known;
    }

    private static IBlockState judge(IBlockState state) {
        IBlockState source = primitive(state);
        Block block = source.getBlock();
        if (!(block instanceof BlockLeaves) || block instanceof BlockPaleOakLeaves) {
            return null;
        }
        if (block == Blocks.LEAVES && source.getValue(BlockOldLeaf.VARIANT) == BlockPlanks.EnumType.SPRUCE) {
            return null;
        }
        ResourceLocation id = block.getRegistryName();
        if (id != null && OWN_PARTICLES.contains(id)) {
            return null;
        }
        return source;
    }

    public static Integer fixedColor(IBlockState source) {
        ResourceLocation id = source.getBlock().getRegistryName();
        return id != null && AZALEA_LEAVES.contains(id) ? Integer.valueOf(AZALEA) : null;
    }

    static IBlockState primitive(IBlockState state) {
        if (!dtLooked) {
            dtLooked = true;
            try {
                dtLeaves = Class.forName("com.ferreusveritas.dynamictrees.blocks.BlockDynamicLeaves", false,
                        FallingLeaves.class.getClassLoader());
                dtProperties = dtLeaves.getMethod("getProperties", IBlockState.class);
                dtPrimitive = Class.forName("com.ferreusveritas.dynamictrees.api.treedata.ILeavesProperties", false,
                        FallingLeaves.class.getClassLoader()).getMethod("getPrimitiveLeaves");
            } catch (ClassNotFoundException e) {
                dtLeaves = null;
            } catch (ReflectiveOperationException | LinkageError e) {
                RetroFutureTrickyTrials.LOGGER.warn("Falling leaves: Dynamic Trees' leaves API not found; dynamic leaves count as tinted.", e);
                dtLeaves = null;
            }
        }
        if (dtLeaves == null || !dtLeaves.isInstance(state.getBlock())) {
            return state;
        }
        try {
            Object properties = dtProperties.invoke(state.getBlock(), state);
            Object primitive = properties == null ? null : dtPrimitive.invoke(properties);
            return primitive instanceof IBlockState ? (IBlockState) primitive : state;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return state;
        }
    }
}
