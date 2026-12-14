package com.canoestudio.retrofuturecore.waterlog;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;

public final class Waterlogging {

    public static final String FLUIDLOGGED_API = "fluidlogged_api";

    public static final int REMOVE_WATER = 32;

    private static volatile WaterBackend backend;

    private Waterlogging() {
    }

    public static boolean isAvailable() {
        return backend() != WaterBackend.NONE;
    }

    private static WaterBackend backend() {
        WaterBackend b = backend;
        if (b == null) {
            synchronized (Waterlogging.class) {
                b = backend;
                if (b == null) {
                    if (Loader.isModLoaded(FLUIDLOGGED_API)) {
                        b = load("fluidlogged.FluidloggedWater");
                    } else if (com.canoestudio.retrofuturecore.CoreConfig.waterlogging.builtIn && !olderFamilyMod()) {
                        b = new com.canoestudio.retrofuturecore.waterlog.builtin.BuiltinWater();
                        com.canoestudio.retrofuturecore.waterlog.builtin.BuiltinWater.start();
                    } else {
                        b = WaterBackend.NONE;
                    }
                    backend = b;
                }
            }
        }
        return b;
    }

    private static final String[][] FLUIDLOGGED_ONLY = {
            {"retrofutureupdateaquatic", "RetroFuture Update Aquatic", "1.5.0"},
    };

    private static boolean olderFamilyMod() {
        java.util.Map<String, net.minecraftforge.fml.common.ModContainer> mods = Loader.instance().getIndexedModList();
        for (String[] gate : FLUIDLOGGED_ONLY) {
            net.minecraftforge.fml.common.ModContainer mod = mods.get(gate[0]);
            if (mod == null) {
                continue;
            }
            String version = mod.getVersion();
            if (version == null || version.isEmpty() || !Character.isDigit(version.charAt(0))) {
                continue;
            }
            if (new net.minecraftforge.fml.common.versioning.ComparableVersion(version)
                    .compareTo(new net.minecraftforge.fml.common.versioning.ComparableVersion(gate[2])) < 0) {
                RetroFutureCore.LOGGER.warn("RetroFutureCore's own waterlogging is off: {} {} expects Fluidlogged API whenever "
                        + "waterlogging is available and would crash without it. Update {} to {} or later.",
                        gate[1], version, gate[1], gate[2]);
                return true;
            }
        }
        return false;
    }

    private static WaterBackend load(String name) {
        try {
            return (WaterBackend) Class.forName(Waterlogging.class.getPackage().getName() + "." + name).newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("RetroFutureCore could not reach Fluidlogged API", e);
        }
    }

    public static boolean isFluidloggedApi() {
        return Loader.isModLoaded(FLUIDLOGGED_API);
    }

    public static boolean isBuiltIn() {
        return backend() instanceof com.canoestudio.retrofuturecore.waterlog.builtin.BuiltinWater;
    }

    public static IBlockState fluidOrReal(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial() != net.minecraft.block.material.Material.WATER && hasWaterSource(world, pos)
                && !(state.getBlock() instanceof net.minecraft.block.BlockLiquid)) {
            return net.minecraft.init.Blocks.WATER.getDefaultState();
        }
        return state;
    }

    public static boolean hasWater(IBlockAccess world, BlockPos pos) {
        return backend().hasWater(world, pos);
    }

    public static boolean hasWaterSource(IBlockAccess world, BlockPos pos) {
        return backend().hasWaterSource(world, pos);
    }

    public static boolean canHoldWater(IBlockState state, World world, BlockPos pos) {
        return backend().canHoldWater(state, world, pos);
    }

    public static boolean setWater(World world, BlockPos pos, boolean water, int flags) {
        return backend().setWater(world, pos, water, flags);
    }

    public static boolean placeKeepingWater(World world, BlockPos pos, IBlockState state, int flags) {
        return backend().placeKeepingWater(world, pos, state, flags);
    }

    public static boolean placeWithWater(World world, BlockPos pos, IBlockState state, int flags) {
        return backend().placeWithWater(world, pos, state, flags);
    }

    public static boolean placeDry(World world, BlockPos pos, IBlockState state, int flags) {
        return backend().placeDry(world, pos, state, flags);
    }

    public static void setWater(ChunkPrimer primer, int x, int y, int z, boolean water) {
        backend().setWater(primer, x, y, z, water);
    }

    public static void init() {
        if (!isFluidloggedApi()) {
            // The water channels and the login message, whatever the setting (server and client may differ).
            com.canoestudio.retrofuturecore.waterlog.builtin.WaterNetwork.init();
        }
        if (isBuiltIn()) {
            WaterlogMigration.listen();
        } else if (isAvailable()) {
            try {
                Class.forName(Waterlogging.class.getPackage().getName() + ".fluidlogged.WaterRules")
                        .getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("RetroFutureCore could not reach Fluidlogged API", e);
            }
            WaterlogMigration.listen();
        } else {
            RetroFutureCore.LOGGER.info("Waterlogging is off (no Fluidlogged API, and waterlogging.builtIn false or an older backport, see above): the backports' blocks will not hold water.");
            MinecraftForge.EVENT_BUS.register(new KeptWater());
        }
    }

    public static void migrateStoredProperty(Block block, IProperty<Boolean> waterlogged) {
        WaterlogMigration.register(block, waterlogged);
    }
}
