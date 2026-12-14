package com.canoestudio.retrofuturecore.waterlog.builtin;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public final class WaterHooks {

    public static final IBlockState WATER = Blocks.WATER.getDefaultState();

    static final float SURFACE = 1.0F - BlockLiquid.getLiquidHeightPercent(0);

    private WaterHooks() {
    }

    // ---- P106: the fluid view (BlockLiquid, BlockDynamicLiquid, BlockFluidRenderer and a few water checks) ----

    public static IBlockState view(IBlockAccess access, BlockPos pos) {
        IBlockState state = access.getBlockState(pos);
        if (!BuiltinWater.active() || state.getMaterial() == Material.WATER || !Holders.holds(state.getBlock())) {
            return state;
        }
        return BuiltinWater.kept(access, pos) ? WATER : state;
    }

    private static final java.util.Map<World, java.util.Map<Long, Long>> SPONGE_REFUSED =
            new java.util.WeakHashMap<World, java.util.Map<Long, Long>>();

    public static IBlockState spongeView(IBlockAccess access, BlockPos pos) {
        IBlockState state = access.getBlockState(pos);
        if (!BuiltinWater.active() || state.getMaterial() == Material.WATER || !Holders.holds(state.getBlock())
                || !BuiltinWater.kept(access, pos)) {
            return state;
        }
        if (access instanceof World && !((World) access).isRemote) {
            World world = (World) access;
            long now = world.getTotalWorldTime();
            synchronized (SPONGE_REFUSED) {
                java.util.Map<Long, Long> refused = SPONGE_REFUSED.get(world);
                Long at = refused == null ? null : refused.get(pos.toLong());
                if (at != null && at == now) {
                    return state;
                }
            }
            if (!com.canoestudio.retrofuturecore.waterlog.WaterloggingEvent.drain(world, pos, state,
                    com.canoestudio.retrofuturecore.waterlog.WaterloggingEvent.Cause.SPONGE, null)) {
                synchronized (SPONGE_REFUSED) {
                    java.util.Map<Long, Long> refused = SPONGE_REFUSED.get(world);
                    if (refused == null) {
                        refused = new java.util.HashMap<Long, Long>();
                        SPONGE_REFUSED.put(world, refused);
                    }
                    if (refused.size() > 4096) {
                        refused.values().removeIf(t -> t != now);
                    }
                    refused.put(pos.toLong(), now);
                }
                return state;
            }
        }
        return WATER;
    }

    public static IBlockState view(IBlockAccess access, BlockPos pos, IBlockState fluid) {
        return fluid == null || fluid.getMaterial() == Material.WATER ? view(access, pos) : access.getBlockState(pos);
    }

    public static IBlockState view(IBlockAccess access, BlockPos pos, Material fluid) {
        return fluid == null || fluid == Material.WATER ? view(access, pos) : access.getBlockState(pos);
    }

    public static IBlockState view(IBlockAccess access, BlockPos pos, Block liquid) {
        IBlockState state = access.getBlockState(pos);
        if (!BuiltinWater.active() || liquid.getDefaultState().getMaterial() != Material.WATER
                || state.getMaterial() == Material.WATER || !Holders.holds(state.getBlock())) {
            return state;
        }
        if (!BuiltinWater.kept(access, pos)) {
            return state;
        }
        BlockPos at = LIQUID_AT.get().peek();
        if (at != null && access instanceof World) {
            EnumFacing toward = adjacent(pos, at);
            if (toward != null && !WaterTicks.passes((World) access, pos, state, toward)) {
                // 26.3: water does not cross a face the block closes (canPassThroughWall), either way.
                return state;
            }
        }
        return WATER;
    }

    private static final ThreadLocal<java.util.ArrayDeque<BlockPos>> LIQUID_AT =
            ThreadLocal.withInitial(java.util.ArrayDeque::new);

    public static void enterLiquid(BlockPos pos) {
        LIQUID_AT.get().push(pos);
    }

    public static void leaveLiquid() {
        java.util.ArrayDeque<BlockPos> stack = LIQUID_AT.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
    }

    @javax.annotation.Nullable
    static EnumFacing adjacent(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dy = to.getY() - from.getY();
        int dz = to.getZ() - from.getZ();
        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) {
            return null;
        }
        return EnumFacing.getFacingFromVector(dx, dy, dz);
    }

    public static boolean waterlogged(IBlockAccess access, BlockPos pos, IBlockState state) {
        return BuiltinWater.active() && state.getMaterial() != Material.WATER && Holders.holds(state.getBlock())
                && BuiltinWater.kept(access, pos);
    }

    // ---- P107: World.setBlockState ----

    private static final class Pending {
        final World world;
        final BlockPos pos;
        final boolean water;
        final int flags;

        Pending(World world, BlockPos pos, boolean water, int flags) {
            this.world = world;
            this.pos = pos;
            this.water = water;
            this.flags = flags;
        }
    }

    private static final List<Pending> PENDING = new ArrayList<Pending>();
    private static volatile int pendingCount;

    public static IBlockState beforeSet(World world, BlockPos pos, IBlockState state, int flags) {
        if (!BuiltinWater.active() || state == null || !ChunkWater.inRange(pos.getY())) {
            return state;
        }
        boolean holder = Holders.holds(state.getBlock());
        if (holder && !world.isRemote && !Holders.wetInWorldGen(state.getBlock()) && Population.active()) {
            // World generation places blocks as 26.3's features do, with their own state: a block that is not ours
            // (stairs, slabs, fences, leaves of a structure or tree built in the sea) replaces the water, as one placed
            // without waterlogged=true does. Only a player's placement works out the water from where it goes.
            holder = false;
        }
        // A loaded chunk's store, from the world's index (no chunk or capability lookup): a block that cannot hold
        // water, set where no water is kept, is all most calls are.
        ChunkWater store = WaterStore.of(world, pos);
        if (store != null && !holder && store.size() == 0) {
            return state;
        }
        if (store == null) {
            store = setStore(world, pos);
            if (store == null) {
                return state;
            }
        }
        boolean had = store.has(pos);
        if (!had && !holder) {
            return state;
        }
        if (had) {
            if ((flags & BuiltinWater.DRY) == 0 && holder && Holders.canHold(state, world, pos)) {
                if (!world.isRemote) {
                    // The holder changed state, maybe with no neighbor update (a trapdoor opens with block flag 2):
                    // its water looks again for the faces it may now flow out of, as 26.3's water ticks on a shape change.
                    WaterTicks.schedule(world, pos);
                    if (world.getBlockState(pos) != state) {
                        recheckNeighborWater(world, pos, state);
                    }
                }
                return state;
            }
            store.set(pos, false);
            pend(world, pos, false, flags);
            if (world.captureBlockSnapshots && !world.isRemote) {
                // A placement Forge may undo: its BlockSnapshot carries no water, so remember it for the restore.
                synchronized (SNAPSHOT_DRY) {
                    SNAPSHOT_DRY.add(new Pending(world, pos.toImmutable(), true, flags));
                    snapshotCount = SNAPSHOT_DRY.size();
                }
            }
            if (!world.isRemote && (flags & BuiltinWater.DRY) == 0 && state.getMaterial() == Material.AIR
                    && !Population.active()) {
                // Air set by world generation is air, as a feature's setBlock of air is (no destroyBlock leaving water).
                return ((flags & 1) != 0 ? Blocks.FLOWING_WATER : Blocks.WATER).getDefaultState();
            }
            return state;
        }
        if (world.isRemote || (flags & BuiltinWater.DRY) != 0 || world.provider.doesWaterVaporize()) {
            return state;
        }
        if (snapshotCount > 0 && world.restoringBlockSnapshots && takeSnapshot(world, pos) && Holders.canHold(state, world, pos)) {
            store.set(pos, true);
            pend(world, pos, true, flags);
            return state;
        }
        if (carriedCount > 0 && takeCarried(world, pos) && Holders.canHold(state, world, pos)) {
            store.set(pos, true);
            pend(world, pos, true, flags);
            return state;
        }
        IBlockState old = world.getBlockState(pos);
        if (BuiltinWater.isSource(old) && Holders.canHold(state, world, pos)) {
            store.set(pos, true);
            pend(world, pos, true, flags);
        }
        return state;
    }

    private static void recheckNeighborWater(World world, BlockPos pos, IBlockState state) {
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (EnumFacing side : EnumFacing.VALUES) {
            next.setPos(pos.getX() + side.getXOffset(), pos.getY() + side.getYOffset(), pos.getZ() + side.getZOffset());
            if (!world.isBlockLoaded(next)) {
                continue;
            }
            IBlockState there = world.getBlockState(next);
            if (there.getMaterial() != Material.WATER || !(there.getBlock() instanceof net.minecraft.block.BlockLiquid)
                    || there.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0) {
                continue;
            }
            BlockPos at = next.toImmutable();
            if (there.getBlock() instanceof net.minecraft.block.BlockStaticLiquid) {
                there.neighborChanged(world, at, state.getBlock(), pos);
            } else {
                world.scheduleUpdate(at, there.getBlock(), there.getBlock().tickRate(world));
            }
        }
    }

    @javax.annotation.Nullable
    private static ChunkWater setStore(World world, BlockPos pos) {
        if (world.isRemote) {
            return BuiltinWater.store(world, pos);
        }
        if (world.isOutsideBuildHeight(pos) || world.getWorldInfo().getTerrainType() == net.minecraft.world.WorldType.DEBUG_ALL_BLOCK_STATES) {
            return null;
        }
        return WaterStore.of(world.getChunk(pos));
    }

    private static final List<Pending> SNAPSHOT_DRY = new ArrayList<Pending>();
    private static volatile int snapshotCount;

    private static boolean takeSnapshot(World world, BlockPos pos) {
        synchronized (SNAPSHOT_DRY) {
            for (int i = 0; i < SNAPSHOT_DRY.size(); i++) {
                Pending p = SNAPSHOT_DRY.get(i);
                if (p.world == world && p.pos.equals(pos)) {
                    SNAPSHOT_DRY.remove(i);
                    snapshotCount = SNAPSHOT_DRY.size();
                    return true;
                }
            }
            return false;
        }
    }

    private static void pend(World world, BlockPos pos, boolean water, int flags) {
        synchronized (PENDING) {
            PENDING.add(new Pending(world, pos.toImmutable(), water, flags));
            pendingCount = PENDING.size();
        }
    }

    public static void afterSet(World world, BlockPos pos) {
        if (pendingCount == 0) {
            return;
        }
        List<Pending> run = null;
        synchronized (PENDING) {
            for (int i = 0; i < PENDING.size(); i++) {
                Pending p = PENDING.get(i);
                if (p.world == world && p.pos.equals(pos)) {
                    if (run == null) {
                        run = new ArrayList<Pending>(1);
                    }
                    run.add(p);
                    PENDING.remove(i--);
                }
            }
            pendingCount = PENDING.size();
        }
        if (run != null) {
            for (Pending p : run) {
                done(p);
            }
        }
    }

    static void flush(World world) {
        if (snapshotCount > 0) {
            synchronized (SNAPSHOT_DRY) {
                SNAPSHOT_DRY.removeIf(p -> p.world == world);
                snapshotCount = SNAPSHOT_DRY.size();
            }
        }
        if (carriedCount > 0 && !world.isRemote) {
            expireCarried(world, false);
        }
        if (pendingCount == 0) {
            return;
        }
        List<Pending> run = new ArrayList<Pending>();
        synchronized (PENDING) {
            for (int i = 0; i < PENDING.size(); i++) {
                if (PENDING.get(i).world == world) {
                    run.add(PENDING.remove(i--));
                }
            }
            pendingCount = PENDING.size();
        }
        for (Pending p : run) {
            done(p);
        }
    }

    private static void done(Pending p) {
        World world = p.world;
        if (!world.isRemote) {
            WaterNetwork.sendChange(world, p.pos, p.water);
            if (!world.isAreaLoaded(p.pos, 17, false)) {
                // setBlockState's own light check was skipped (area not loaded, as while chunks generate), and kept
                // water can change the block's light (a sea pickle glows only with it): check it once the area is in.
                com.canoestudio.retrofuturecore.light.LateLight.later(world, p.pos);
            }
        } else {
            world.markBlockRangeForRenderUpdate(p.pos, p.pos);
        }
        IBlockState now = world.getBlockState(p.pos);
        if (now.getBlock() instanceof Waterloggable) {
            ((Waterloggable) now.getBlock()).onWaterChanged(world, p.pos, now, p.water);
        }
        if (p.water && (p.flags & 1) != 0 && !world.isRemote) {
            WaterTicks.schedule(world, p.pos);
        }
    }

    // ---- P116: flow; P117: light ----

    public static int blocksFlow(Block liquid, IBlockState state) {
        return BuiltinWater.active() && liquid.getDefaultState().getMaterial() == Material.WATER && Holders.holds(state.getBlock()) ? 1 : -1;
    }

    private static int waterOpacity() {
        return WATER.getLightOpacity();
    }

    public static int lightOpacity(IBlockState state, IBlockAccess access, BlockPos pos) {
        int opacity = state.getLightOpacity(access, pos);
        if (!BuiltinWater.active() || !Holders.holds(state.getBlock())) {
            return opacity;
        }
        int water = waterOpacity();
        return opacity < water && WaterStore.has(access, pos) ? water : opacity;
    }

    public static int chunkOpacity(int opacity, net.minecraft.world.chunk.Chunk chunk, int x, int y, int z) {
        if (!BuiltinWater.active() || opacity >= waterOpacity()) {
            return opacity;
        }
        // The light engine walks one chunk's column at a time: the last chunk's store, without its capability lookup.
        Object[] hit = chunkWater;
        ChunkWater store;
        if (hit[0] == chunk) {
            store = (ChunkWater) hit[1];
        } else {
            store = WaterStore.of(chunk);
            chunkWater = new Object[] {chunk, store};
        }
        if (store == null || store.size() == 0 || !store.has((chunk.x << 4) + x, y, (chunk.z << 4) + z)) {
            return opacity;
        }
        return Holders.holds(chunk.getBlockState(x, y, z).getBlock()) ? waterOpacity() : opacity;
    }

    // ---- P115: pathfinding ----

    public static IBlockState pathView(IBlockAccess access, BlockPos pos) {
        IBlockState state = access.getBlockState(pos);
        if (BuiltinWater.active() && state.getMaterial() != Material.WATER && Holders.holds(state.getBlock())
                && pathHas(access, pos) && state.getCollisionBoundingBox(access, pos) == Block.NULL_AABB) {
            return WATER;
        }
        return state;
    }

    private static final Object[] NO_PATH_WORLD = new Object[2];
    private static final Object[] NO_CHUNK_WATER = new Object[2];

    private static volatile Object[] pathWorld = NO_PATH_WORLD;

    private static volatile Object[] chunkWater = NO_CHUNK_WATER;

    private static boolean pathHas(IBlockAccess access, BlockPos pos) {
        World world;
        if (access instanceof World) {
            world = (World) access;
        } else {
            Object[] hit = pathWorld;
            if (hit[0] == access) {
                world = (World) hit[1];
            } else {
                world = WaterStore.worldOf(access);
                pathWorld = new Object[] {access, world};
            }
        }
        ChunkWater water = world == null ? null : WaterStore.of(world, pos);
        return water != null && water.has(pos);
    }

    // ---- P113: sponges; P114: pistons ----

    private static final BuiltinWater BACKEND = new BuiltinWater();

    public static boolean spongeSet(World world, BlockPos pos, IBlockState state, int flags) {
        IBlockState here = world.getBlockState(pos);
        if (waterlogged(world, pos, here)) {
            if (Holders.required(here)) {
                here.getBlock().dropBlockAsItem(world, pos, here, 0);
                return world.setBlockState(pos, state, flags | BuiltinWater.DRY);
            }
            return BACKEND.setWater(world, pos, false, flags);
        }
        return world.setBlockState(pos, state, flags);
    }

    private static final ThreadLocal<boolean[]> CARRYING = ThreadLocal.withInitial(() -> new boolean[1]);
    private static final java.util.Map<World, java.util.Map<BlockPos, Long>> CARRIED =
            new java.util.WeakHashMap<World, java.util.Map<BlockPos, Long>>();
    private static volatile int carriedCount;

    private static final long CARRY_TICKS = 3;

    public static boolean pistonSet(World world, BlockPos pos, IBlockState state, int flags) {
        if (!BuiltinWater.active()) {
            return world.setBlockState(pos, state, flags);
        }
        boolean[] carrying = CARRYING.get();
        if (state.getMaterial() == Material.AIR && flags == 2 && waterlogged(world, pos, world.getBlockState(pos))) {
            carrying[0] = true;
            return world.setBlockState(pos, state, flags | BuiltinWater.DRY);
        }
        if (carrying[0] && state.getBlock() == Blocks.PISTON_EXTENSION) {
            carrying[0] = false;
            if (!world.isRemote) {
                synchronized (CARRIED) {
                    CARRIED.computeIfAbsent(world, w -> new java.util.HashMap<BlockPos, Long>())
                            .put(pos.toImmutable(), world.getTotalWorldTime());
                    carriedCount = countCarried();
                }
            }
        }
        return world.setBlockState(pos, state, flags);
    }

    private static boolean takeCarried(World world, BlockPos pos) {
        synchronized (CARRIED) {
            java.util.Map<BlockPos, Long> map = CARRIED.get(world);
            Long at = map == null ? null : map.remove(pos);
            if (at == null) {
                return false;
            }
            carriedCount = countCarried();
            return world.getTotalWorldTime() - at <= CARRY_TICKS;
        }
    }

    private static void expireCarried(World world, boolean all) {
        synchronized (CARRIED) {
            java.util.Map<BlockPos, Long> map = CARRIED.get(world);
            if (map == null) {
                return;
            }
            if (all) {
                CARRIED.remove(world);
            } else {
                long now = world.getTotalWorldTime();
                map.values().removeIf(at -> now - at > CARRY_TICKS);
                if (map.isEmpty()) {
                    CARRIED.remove(world);
                }
            }
            carriedCount = countCarried();
        }
    }

    private static int countCarried() {
        int n = 0;
        for (java.util.Map<BlockPos, Long> map : CARRIED.values()) {
            n += map.size();
        }
        return n;
    }

    static void unload(World world) {
        if (carriedCount > 0) {
            expireCarried(world, true);
        }
        pathWorld = NO_PATH_WORLD;
        chunkWater = NO_CHUNK_WATER;
    }

    // ---- P108: Forge's Block water questions (entities, boats, the camera) ----

    public static Boolean entityInside(Block self, IBlockAccess world, BlockPos pos, Material material, double y, boolean head) {
        if (material != Material.WATER || !BuiltinWater.active() || !Holders.holds(self) || !BuiltinWater.kept(world, pos)) {
            return null;
        }
        if (head) {
            // ForgeHooks.isInsideOfMaterial for a source: eyes below the top of the block.
            return y < pos.getY() + 1.0 ? Boolean.TRUE : Boolean.FALSE;
        }
        return y >= pos.getY() + height(world, pos) ? Boolean.TRUE : Boolean.FALSE;
    }

    public static Boolean boxInside(Block self, World world, BlockPos pos, AxisAlignedBB box, Material material) {
        if (material != Material.WATER || !BuiltinWater.active() || !Holders.holds(self) || !BuiltinWater.kept(world, pos)) {
            return null;
        }
        return Boolean.TRUE;
    }

    public static Boolean boxInsideLiquid(Block self, World world, BlockPos pos, AxisAlignedBB box) {
        if (!BuiltinWater.active() || !Holders.holds(self) || !BuiltinWater.kept(world, pos)) {
            return null;
        }
        return Boolean.TRUE;
    }

    public static Float liquidHeight(Block self, World world, BlockPos pos, Material material) {
        if (material != Material.WATER || !BuiltinWater.active() || !Holders.holds(self) || !BuiltinWater.kept(world, pos)) {
            return null;
        }
        return height(world, pos);
    }

    public static Vec3d acceleration(Block self, World world, BlockPos pos, Entity entity, Vec3d motion) {
        if (!BuiltinWater.active() || !Holders.holds(self) || !BuiltinWater.kept(world, pos)) {
            return null;
        }
        return Blocks.WATER.modifyAcceleration(world, pos, entity, motion);
    }

    public static IBlockState viewpoint(Block self, IBlockState state, IBlockAccess world, BlockPos pos, Vec3d viewpoint) {
        if (!BuiltinWater.active() || !Holders.holds(self) || !BuiltinWater.kept(world, pos)) {
            return null;
        }
        return viewpoint.y < pos.getY() + height(world, pos) ? WATER : null;
    }

    static float height(IBlockAccess world, BlockPos pos) {
        return view(world, pos.up()).getMaterial() == Material.WATER ? 1.0F : SURFACE;
    }

    // ---- P109: canRenderInLayer (client; here so the patched Block names no client class) ----

    static final ThreadLocal<boolean[]> OWN = ThreadLocal.withInitial(() -> new boolean[1]);

    public static int extraLayer(Object self, IBlockState state, BlockRenderLayer layer) {
        if (layer != BlockRenderLayer.TRANSLUCENT || !BuiltinWater.active() || !(self instanceof Block)
                || !Holders.holds((Block) self)) {
            return -1;
        }
        boolean[] own = OWN.get();
        return own[0] ? -1 : 1;
    }

    public static boolean ownTranslucent(IBlockState state) {
        boolean[] own = OWN.get();
        boolean was = own[0];
        own[0] = true;
        try {
            return state.getBlock().canRenderInLayer(state, BlockRenderLayer.TRANSLUCENT);
        } finally {
            own[0] = was;
        }
    }
}
