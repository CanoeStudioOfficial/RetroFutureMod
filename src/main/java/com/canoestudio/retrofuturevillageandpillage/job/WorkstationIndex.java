package com.canoestudio.retrofuturevillageandpillage.job;

import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class WorkstationIndex {

    private static final long REBUILD_AFTER = 12000L;

    private static final class Entry {

        final List<BlockPos> workstations;
        final List<BlockPos> beds;
        final List<BlockPos> bells;
        final long builtAt;

        Entry(List<BlockPos> workstations, List<BlockPos> beds, long builtAt) {
            this(workstations, beds, new ArrayList<BlockPos>(), builtAt);
        }

        Entry(List<BlockPos> workstations, List<BlockPos> beds, List<BlockPos> bells, long builtAt) {
            this.workstations = workstations;
            this.beds = beds;
            this.bells = bells;
            this.builtAt = builtAt;
        }

        List<BlockPos> of(boolean bed) {
            return bed ? this.beds : this.workstations;
        }

        Entry with(boolean bed, List<BlockPos> replacement) {
            return bed
                    ? new Entry(this.workstations, replacement, this.bells, this.builtAt)
                    : new Entry(replacement, this.beds, this.bells, this.builtAt);
        }
    }

    private static final Map<Integer, Map<Long, Entry>> WORLDS = new HashMap<Integer, Map<Long, Entry>>();

    private WorkstationIndex() {
    }

    private static Map<Long, Entry> chunksIn(World world) {
        int dimension = world.provider.getDimension();
        Map<Long, Entry> chunks = WORLDS.get(dimension);

        if (chunks == null) {
            chunks = new HashMap<Long, Entry>();
            WORLDS.put(dimension, chunks);
        }

        return chunks;
    }

    public static List<BlockPos> workstationsIn(World world, int chunkX, int chunkZ) {
        return in(world, chunkX, chunkZ, false);
    }

    public static List<BlockPos> bedsIn(World world, int chunkX, int chunkZ) {
        return in(world, chunkX, chunkZ, true);
    }

    public static List<BlockPos> bellsIn(World world, int chunkX, int chunkZ) {
        Entry entry = entry(world, chunkX, chunkZ);
        return entry == null ? Collections.<BlockPos>emptyList() : entry.bells;
    }

    private static List<BlockPos> in(World world, int chunkX, int chunkZ, boolean bed) {
        Entry entry = entry(world, chunkX, chunkZ);
        return entry == null ? Collections.<BlockPos>emptyList() : entry.of(bed);
    }

    @Nullable
    private static Entry entry(World world, int chunkX, int chunkZ) {
        Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
        if (chunk == null) {
            return null;
        }

        Map<Long, Entry> chunks = chunksIn(world);
        long key = ChunkPos.asLong(chunkX, chunkZ);
        Entry entry = chunks.get(key);
        long now = world.getTotalWorldTime();

        if (entry != null && now - entry.builtAt < REBUILD_AFTER) {
            return entry;
        }

        // Both kinds come out of one pass. Reading a chunk is the expensive part and it is the same
        // read either way, so scanning twice to answer two questions would be paying double.
        entry = scan(chunk, now);
        chunks.put(key, entry);
        return entry;
    }

    private static Entry scan(Chunk chunk, long now) {
        List<BlockPos> found = new ArrayList<BlockPos>();
        List<BlockPos> beds = new ArrayList<BlockPos>();
        List<BlockPos> bells = new ArrayList<BlockPos>();
        int baseX = chunk.x << 4;
        int baseZ = chunk.z << 4;

        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();

        for (int index = 0; index < sections.length; index++) {
            ExtendedBlockStorage section = sections[index];
            if (section == Chunk.NULL_BLOCK_STORAGE) {
                continue;
            }

            // The section knows its own height. Its slot only matches y / 16 in vanilla's layout:
            // Farmer's Future Delight files y below 0 after 255, and Cave Biomes API shifts every slot.
            int baseY = section.getYLocation();

            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        IBlockState state = section.get(x, y, z);

                        if (JobSiteRegistry.isWorkstation(state.getBlock())) {
                            found.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
                        } else if (isBedHead(state)) {
                            beds.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
                        } else if (isBell(state)) {
                            bells.add(new BlockPos(baseX + x, baseY + y, baseZ + z));
                        }
                    }
                }
            }
        }

        return new Entry(found, beds, bells, now);
    }

    static boolean isBell(IBlockState state) {
        net.minecraft.util.ResourceLocation name = state.getBlock().getRegistryName();
        return name != null && "bell".equals(name.getPath())
                && ("retrofuturevillageandpillage".equals(name.getNamespace()) || "futuremc".equals(name.getNamespace()));
    }

    static boolean isBedHead(IBlockState state) {
        return state.getBlock() instanceof BlockBed
                && state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD;
    }

    @Nullable
    static BlockPos bedHeadOf(IBlockState state, BlockPos pos) {
        if (!(state.getBlock() instanceof BlockBed)) {
            return null;
        }

        return state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD
                ? pos
                : pos.offset(state.getValue(BlockBed.FACING));
    }

    private static void forget(World world, int chunkX, int chunkZ) {
        chunksIn(world).remove(ChunkPos.asLong(chunkX, chunkZ));
    }

    private static void apply(World world, BlockPos pos, boolean present, boolean bed) {
        Map<Long, Entry> chunks = chunksIn(world);
        long key = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);

        Entry entry = chunks.get(key);
        if (entry == null || entry.of(bed).contains(pos) == present) {
            // Nothing cached to correct, or it already says the right thing.
            return;
        }

        List<BlockPos> updated = new ArrayList<BlockPos>(entry.of(bed));

        if (present) {
            updated.add(pos);
        } else {
            updated.remove(pos);
        }

        chunks.put(key, entry.with(bed, updated));
    }

    public static void invalidateAll() {
        WORLDS.clear();
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            forget(event.getWorld(), event.getChunk().x, event.getChunk().z);
        }
    }

    @SubscribeEvent
    public static void onPopulated(PopulateChunkEvent.Post event) {
        World world = event.getWorld();
        if (world.isRemote) {
            return;
        }

        int x = event.getChunkX();
        int z = event.getChunkZ();
        forget(world, x, z);
        forget(world, x + 1, z);
        forget(world, x, z + 1);
        forget(world, x + 1, z + 1);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            WORLDS.remove(event.getWorld().provider.getDimension());
        }
    }

    private static void forget(World world, BlockPos pos) {
        chunksIn(world).remove(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockPlaced(BlockEvent.PlaceEvent event) {
        if (event.getWorld().isRemote) {
            return;
        }

        IBlockState placed = event.getPlacedBlock();

        BlockPos bedHead = bedHeadOf(placed, event.getPos());

        if (bedHead != null) {
            apply(event.getWorld(), bedHead, true, true);
        } else if (JobSiteRegistry.isWorkstation(placed.getBlock())) {
            apply(event.getWorld(), event.getPos(), true, false);
            JobSiteClaims.onWorkstationPlaced(event.getWorld(), event.getPos());
        } else if (isBell(placed)) {
            forget(event.getWorld(), event.getPos());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (event.getWorld().isRemote) {
            return;
        }

        IBlockState broken = event.getState();

        BlockPos bedHead = bedHeadOf(broken, event.getPos());

        if (bedHead != null) {
            apply(event.getWorld(), bedHead, false, true);
            if (!event.isCanceled()) {
                PoiTickets.releaseBlock(PoiTickets.Kind.HOME, event.getWorld(), bedHead);
            }
        } else if (JobSiteRegistry.isWorkstation(broken.getBlock())) {
            apply(event.getWorld(), event.getPos(), false, false);
            JobSiteClaims.onWorkstationBroken(event.getWorld(), event.getPos());
        } else if (isBell(broken)) {
            forget(event.getWorld(), event.getPos());
        }
    }
}
