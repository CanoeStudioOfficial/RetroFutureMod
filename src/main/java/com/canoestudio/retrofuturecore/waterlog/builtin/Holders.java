package com.canoestudio.retrofuturecore.waterlog.builtin;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.IFluidBlock;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.versioning.ArtifactVersion;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

public final class Holders {

    static final Class<?>[] VANILLA_WET = {
            BlockStairs.class, BlockSlab.class, BlockWall.class, BlockFence.class, BlockPane.class,
            BlockTrapDoor.class, BlockSign.class, BlockChest.class, BlockEnderChest.class, BlockLadder.class,
            BlockRailBase.class, BlockLeaves.class,
    };

    static final Class<?>[] VANILLA_DRY = {
            BlockDoor.class, BlockFenceGate.class, BlockButton.class, BlockBasePressurePlate.class, BlockAnvil.class,
            BlockBanner.class, BlockBeacon.class, BlockBrewingStand.class, BlockDaylightDetector.class,
            BlockDragonEgg.class, BlockEndPortalFrame.class, BlockEnchantmentTable.class, BlockEndRod.class,
            BlockFlowerPot.class, BlockLever.class, BlockPistonBase.class, BlockPistonExtension.class,
            BlockRedstoneDiode.class, BlockRedstoneTorch.class, BlockRedstoneWire.class, BlockSkull.class,
            BlockTripWireHook.class, BlockTripWire.class, BlockHopper.class, BlockMobSpawner.class,
    };

    private static final Map<Block, Boolean> CACHE = new ConcurrentHashMap<Block, Boolean>();
    private static final Map<String, Boolean> FAMILY = new ConcurrentHashMap<String, Boolean>();
    private static final List<Predicate<Block>> EXTRA = new CopyOnWriteArrayList<Predicate<Block>>();

    private Holders() {
    }

    public static void allow(Predicate<Block> rule) {
        EXTRA.add(rule);
        CACHE.clear();
    }

    public static void reset() {
        CACHE.clear();
    }

    public static boolean holds(Block block) {
        int generation = com.canoestudio.retrofuturecore.tag.Tags.generation();
        if (generation != cacheGeneration) {
            CACHE.clear();
            cacheGeneration = generation;
        }
        Boolean known = CACHE.get(block);
        if (known == null) {
            known = decide(block);
            CACHE.put(block, known);
        }
        return known;
    }

    public static final String TAG = "retrofuturecore:waterloggable";
    public static final String NEVER_TAG = "retrofuturecore:never_waterloggable";

    private static volatile int cacheGeneration = -1;

    private static boolean tagged(String tag, Block block) {
        com.canoestudio.retrofuturecore.tag.BlockTag t = com.canoestudio.retrofuturecore.tag.Tags.block(tag);
        return t != null && t.exists() && t.contains(block);
    }

    private static boolean decide(Block block) {
        if (block instanceof BlockLiquid || block instanceof IFluidBlock || block == null) {
            return false;
        }
        if (block instanceof Waterloggable) {
            return true;
        }
        if (tagged(NEVER_TAG, block)) {
            return false;
        }
        if (tagged(TAG, block)) {
            return true;
        }
        if (isGroundRock(block)) {
            return true;
        }
        for (Predicate<Block> rule : EXTRA) {
            if (rule.test(block)) {
                return true;
            }
        }
        if (isFamily(block)) {
            return false;
        }
        if (isAny(block, VANILLA_WET)) {
            return true;
        }
        return CoreConfig.waterlogging.vanillaBlocks == CoreConfig.WaterloggingMode.ALWAYS && isAny(block, VANILLA_DRY);
    }

    public static boolean canHold(IBlockState state, IBlockAccess world, BlockPos pos) {
        Block block = state.getBlock();
        if (!holds(block)) {
            return false;
        }
        if (block instanceof Waterloggable) {
            return ((Waterloggable) block).canHoldWater(state, world, pos);
        }
        if (tagged(TAG, block)) {
            // A tag entry may name some states only (metadata), as Core's tag files allow.
            return com.canoestudio.retrofuturecore.tag.Tags.block(TAG).contains(state);
        }
        return !(block instanceof BlockSlab && ((BlockSlab) block).isDouble());
    }

    public static boolean acceptsFlowing(IBlockState state) {
        Block block = state.getBlock();
        return block instanceof Waterloggable && ((Waterloggable) block).acceptsFlowingWater(state);
    }

    public static boolean isGroundRock(Block block) {
        ResourceLocation name = block == null ? null : block.getRegistryName();
        return name != null && "notreepunching".equals(name.getNamespace()) && name.getPath().startsWith("loose_rock");
    }

    public static boolean wetInWorldGen(Block block) {
        return block instanceof Waterloggable || isGroundRock(block);
    }

    public static boolean required(IBlockState state) {
        Block block = state.getBlock();
        return block instanceof Waterloggable && ((Waterloggable) block).waterNeed(state) == Waterloggable.Need.REQUIRED;
    }

    private static boolean isAny(Block block, Class<?>[] classes) {
        for (Class<?> c : classes) {
            if (c.isInstance(block)) {
                return true;
            }
        }
        return false;
    }

    static boolean isFamily(Block block) {
        ResourceLocation name = block.getRegistryName();
        if (name == null) {
            return false;
        }
        String mod = name.getNamespace();
        Boolean known = FAMILY.get(mod);
        if (known == null) {
            known = requiresCore(mod);
            FAMILY.put(mod, known);
        }
        return known;
    }

    private static boolean requiresCore(String modId) {
        if (RetroFutureCore.MOD_ID.equals(modId)) {
            return true;
        }
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        if (mod == null) {
            return false;
        }
        for (ArtifactVersion v : mod.getRequirements()) {
            if (RetroFutureCore.MOD_ID.equals(v.getLabel())) {
                return true;
            }
        }
        for (ArtifactVersion v : mod.getDependencies()) {
            if (RetroFutureCore.MOD_ID.equals(v.getLabel())) {
                return true;
            }
        }
        return false;
    }
}
