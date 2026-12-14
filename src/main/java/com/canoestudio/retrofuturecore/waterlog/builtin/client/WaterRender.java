package com.canoestudio.retrofuturecore.waterlog.builtin.client;

import com.canoestudio.retrofuturecore.waterlog.builtin.BuiltinWater;
import com.canoestudio.retrofuturecore.waterlog.builtin.ChunkWater;
import com.canoestudio.retrofuturecore.waterlog.builtin.Holders;
import com.canoestudio.retrofuturecore.waterlog.builtin.WaterHooks;
import com.canoestudio.retrofuturecore.waterlog.builtin.WaterNetwork;
import com.canoestudio.retrofuturecore.waterlog.builtin.WaterStore;

import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

public final class WaterRender {

    private static final ThreadLocal<boolean[]> INSIDE = ThreadLocal.withInitial(() -> new boolean[1]);

    private WaterRender() {
    }

    public static void init() {
        WaterStore.setClientWorld(WaterRender::clientWorld);
        WaterNetwork.setClient(WaterRender::receive);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Connect());
    }

    public static final class Connect {
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public void connect(net.minecraftforge.fml.common.network.FMLNetworkEvent.ClientConnectedToServerEvent event) {
            WaterNetwork.forgetServer();
        }
    }

    private static World clientWorld() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.isCallingFromMinecraftThread() || Thread.currentThread().getName().startsWith("Chunk Batcher")) {
            return mc.world;
        }
        return null;
    }

    private static void receive(final IMessage message) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> apply(message));
    }

    private static java.lang.reflect.Method heightMap;

    private static void rebuildHeightMap(Chunk chunk) {
        try {
            if (heightMap == null) {
                heightMap = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findMethod(Chunk.class, "func_76590_a", void.class);
            }
            heightMap.invoke(chunk);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Leaves the heightmap as the chunk packet built it.
        }
    }

    private static void apply(IMessage message) {
        WorldClient world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        if (message instanceof WaterNetwork.ChunkData) {
            WaterNetwork.ChunkData data = (WaterNetwork.ChunkData) message;
            Chunk chunk = world.getChunkProvider().getLoadedChunk(data.chunkX, data.chunkZ);
            ChunkWater water = chunk == null ? null : WaterStore.of(chunk);
            if (water != null) {
                data.applyTo(water);
                // The chunk packet built the heightmap before its water arrived: seagrass at the surface read as
                // see-through. Build it again now that kept water dims light there.
                rebuildHeightMap(chunk);
                int x = data.chunkX << 4;
                int z = data.chunkZ << 4;
                world.markBlockRangeForRenderUpdate(x, ChunkWater.MIN_Y, z, x + 15, ChunkWater.MAX_Y - 1, z + 15);
            }
        } else if (message instanceof WaterNetwork.Change) {
            WaterNetwork.Change change = (WaterNetwork.Change) message;
            BlockPos pos = BlockPos.fromLong(change.pos);
            Chunk chunk = world.getChunkProvider().getLoadedChunk(pos.getX() >> 4, pos.getZ() >> 4);
            ChunkWater water = chunk == null ? null : WaterStore.of(chunk);
            if (water != null && water.set(pos, change.water)) {
                world.markBlockRangeForRenderUpdate(pos.add(-1, -1, -1), pos.add(1, 1, 1));
            }
        }
    }

    public static int renderBlock(BlockRendererDispatcher dispatcher, IBlockState state, BlockPos pos, IBlockAccess world,
                                  BufferBuilder buffer) {
        if (!BuiltinWater.activeClient() || MinecraftForgeClient.getRenderLayer() != BlockRenderLayer.TRANSLUCENT
                || !Holders.holds(state.getBlock())) {
            return -1;
        }
        boolean[] inside = INSIDE.get();
        if (inside[0]) {
            return -1;
        }
        inside[0] = true;
        try {
            boolean drew = false;
            if (WaterStore.has(world, pos)) {
                drew = dispatcher.renderBlock(WaterHooks.WATER, pos, world, buffer);
            }
            if (WaterHooks.ownTranslucent(state) && state.getRenderType() != EnumBlockRenderType.INVISIBLE) {
                drew |= dispatcher.renderBlock(state, pos, world, buffer);
            }
            return drew ? 1 : 0;
        } finally {
            inside[0] = false;
        }
    }

    public static int liquidSide(IBlockState water, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (side != EnumFacing.UP && occludedByNeighbor(world, pos.offset(side), side)) {
            return 0;
        }
        if (!BuiltinWater.activeClient()) {
            return -1;
        }
        IBlockState here = world.getBlockState(pos);
        if (WaterHooks.waterlogged(world, pos, here) && occludesOwnWater(here, world, pos, side)) {
            return 0;
        }
        BlockPos next = pos.offset(side);
        if (water.getMaterial() == WaterHooks.WATER.getMaterial() && WaterHooks.waterlogged(world, next, world.getBlockState(next))) {
            return 0;
        }
        return -1;
    }

    static boolean occludedByNeighbor(IBlockAccess world, BlockPos next, EnumFacing side) {
        IBlockState there = world.getBlockState(next);
        if (there.getMaterial().isLiquid() || there.getBlock().getRenderLayer() != BlockRenderLayer.SOLID
                || there.getBlock() instanceof net.minecraft.block.BlockLeaves) {
            return false;
        }
        return there.getBlockFaceShape(world, next, side.getOpposite()) == BlockFaceShape.SOLID;
    }

    static boolean occludesOwnWater(IBlockState here, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (here.getBlock() instanceof net.minecraft.block.BlockLeaves) {
            return false;
        }
        return here.getBlockFaceShape(world, pos, side) == BlockFaceShape.SOLID;
    }

    public static EnumBlockRenderType renderType(IBlockState state) {
        EnumBlockRenderType type = state.getRenderType();
        if (type == EnumBlockRenderType.INVISIBLE && BuiltinWater.activeClient()
                && MinecraftForgeClient.getRenderLayer() == BlockRenderLayer.TRANSLUCENT && Holders.holds(state.getBlock())) {
            return EnumBlockRenderType.MODEL;
        }
        return type;
    }
}
