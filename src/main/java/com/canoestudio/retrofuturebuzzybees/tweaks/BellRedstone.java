package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;
import com.canoestudio.retrofuturebuzzybees.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureBuzzyBees.MOD_ID)
public final class BellRedstone {

    private static final ResourceLocation BELL = new ResourceLocation("retrofuturevillageandpillage", "bell");
    private static final Map<World, Set<BlockPos>> POWERED = Collections.synchronizedMap(new WeakHashMap<World, Set<BlockPos>>());
    private static Method ring;
    private static boolean looked;
    private static int rings;

    private BellRedstone() {
    }

    @SubscribeEvent
    public static void notify(BlockEvent.NeighborNotifyEvent event) {
        World world = event.getWorld();
        if (!Tweaks.on() || !ModConfig.tweaks.bellRedstone || world.isRemote) {
            return;
        }
        Block bell = bell();
        if (bell == null) {
            return;
        }
        net.minecraft.world.chunk.Chunk chunk = world.getChunk(event.getPos());
        for (EnumFacing side : event.getNotifiedSides()) {
            BlockPos pos = event.getPos().offset(side);
            if (near(world, chunk, pos).getBlock() == bell) {
                check(world, pos);
            }
        }
        if (event.getState().getBlock() == bell) {
            check(world, event.getPos());
        }
    }

    /**
     * The block at a position next to a change: read from the changed block's chunk when it is in it (no second
     * chunk lookup; the same state {@code World.getBlockState} gives after its height check).
     */
    private static net.minecraft.block.state.IBlockState near(World world, net.minecraft.world.chunk.Chunk chunk,
            BlockPos pos) {
        if (pos.getX() >> 4 == chunk.x && pos.getZ() >> 4 == chunk.z && !world.isOutsideBuildHeight(pos)) {
            return chunk.getBlockState(pos);
        }
        return world.getBlockState(pos);
    }

    /**
     * The bell block, found once the registries are done (every block change asks; comparing registry names each
     * time cost), or null when no mod registers it.
     */
    private static Block bell() {
        if (!bellLooked) {
            Block b = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(BELL);
            bell = b == null || b == net.minecraft.init.Blocks.AIR ? null : b;
            bellLooked = true;
        }
        return bell;
    }

    private static Block bell;
    private static boolean bellLooked;

    public static int rings() {
        return rings;
    }

    public static boolean check(World world, BlockPos pos) {
        boolean powered = world.isBlockPowered(pos);
        Set<BlockPos> set = POWERED.get(world);
        if (set == null) {
            set = new HashSet<BlockPos>();
            POWERED.put(world, set);
        }
        boolean was = set.contains(pos);
        if (powered == was) {
            return false;
        }
        if (powered) {
            set.add(pos.toImmutable());
            return ring(world, pos);
        }
        set.remove(pos);
        return false;
    }

    private static boolean ring(World world, BlockPos pos) {
        Block block = world.getBlockState(pos).getBlock();
        if (!looked) {
            looked = true;
            try {
                ring = block.getClass().getMethod("ringByVillager", World.class, BlockPos.class);
            } catch (NoSuchMethodException e) {
                RetroFutureBuzzyBees.LOGGER.warn("The bell has no ring method; bells will not ring on redstone.");
            }
        }
        if (ring == null || !ring.getDeclaringClass().isInstance(block)) {
            return false;
        }
        try {
            ring.invoke(block, world, pos);
            rings++;
            return true;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
