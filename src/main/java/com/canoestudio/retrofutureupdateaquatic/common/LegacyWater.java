package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class LegacyWater {

    public static final String TAG = RetroFutureUpdateAquatic.MOD_ID + ":waterMoved";

    private static final int ALWAYS = 15;

    private static final Map<Block, Integer> RULES = Collections.synchronizedMap(new LinkedHashMap<Block, Integer>());

    private static final Map<World, Map<ChunkPos, List<BlockPos>>> PENDING = new WeakHashMap<World, Map<ChunkPos, List<BlockPos>>>();

    private LegacyWater() {
    }

    public static void always(Block block) {
        RULES.put(block, ALWAYS);
    }

    public static void whenBit(Block block, int bit) {
        RULES.put(block, bit);
    }

    private static Map<Integer, Integer> byId() {
        Map<Integer, Integer> out = new HashMap<Integer, Integer>();
        synchronized (RULES) {
            for (Map.Entry<Block, Integer> e : RULES.entrySet()) {
                out.put(Block.getIdFromBlock(e.getKey()), e.getValue());
            }
        }
        return out;
    }

    public static List<BlockPos> find(NBTTagCompound level, int chunkX, int chunkZ) {
        List<BlockPos> out = new ArrayList<BlockPos>();
        Map<Integer, Integer> rules = byId();
        if (rules.isEmpty()) {
            return out;
        }
        NBTTagList sections = level.getTagList("Sections", 10);
        for (int s = 0; s < sections.tagCount(); s++) {
            NBTTagCompound section = sections.getCompoundTagAt(s);
            byte[] blocks = section.getByteArray("Blocks");
            byte[] data = section.getByteArray("Data");
            byte[] add = section.hasKey("Add", 7) ? section.getByteArray("Add") : null;
            if (blocks.length != 4096 || data.length != 2048) {
                continue;
            }
            int baseY = (section.getByte("Y") & 255) << 4;
            for (int i = 0; i < 4096; i++) {
                int id = blocks[i] & 255;
                if (add != null) {
                    id |= ((add[i >> 1] >> ((i & 1) << 2)) & 15) << 8;
                }
                Integer rule = rules.get(id);
                if (rule == null) {
                    continue;
                }
                int meta = (data[i >> 1] >> ((i & 1) << 2)) & 15;
                if (rule == ALWAYS || (meta & rule) != 0) {
                    out.add(new BlockPos(chunkX << 4 | (i & 15), baseY | (i >> 8), chunkZ << 4 | ((i >> 4) & 15)));
                }
            }
        }
        return out;
    }

    private static Map<ChunkPos, List<BlockPos>> pending(World world) {
        synchronized (PENDING) {
            Map<ChunkPos, List<BlockPos>> map = PENDING.get(world);
            if (map == null) {
                map = new LinkedHashMap<ChunkPos, List<BlockPos>>();
                PENDING.put(world, map);
            }
            return map;
        }
    }

    public static void queue(World world, BlockPos pos) {
        Map<ChunkPos, List<BlockPos>> map = pending(world);
        synchronized (PENDING) {
            ChunkPos chunk = new ChunkPos(pos);
            List<BlockPos> list = map.get(chunk);
            if (list == null) {
                list = new ArrayList<BlockPos>();
                map.put(chunk, list);
            }
            list.add(pos.toImmutable());
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkDataEvent.Load event) {
        World world = event.getWorld();
        if (world == null || world.isRemote || !Waterlogging.isAvailable()) {
            return;
        }
        NBTTagCompound level = event.getData().getCompoundTag("Level");
        if (level.getBoolean(TAG)) {
            return;
        }
        Chunk chunk = event.getChunk();
        List<BlockPos> found = find(level, chunk.x, chunk.z);
        if (found.isEmpty()) {
            return;
        }
        Map<ChunkPos, List<BlockPos>> map = pending(world);
        synchronized (PENDING) {
            map.put(chunk.getPos(), found);
        }
    }

    @SubscribeEvent
    public static void onChunkSave(ChunkDataEvent.Save event) {
        World world = event.getWorld();
        if (world == null || world.isRemote || !Waterlogging.isAvailable()) {
            // Without Fluidlogged API the blocks are the water themselves: saved unmarked, so they get their
            // water once it is installed.
            return;
        }
        Map<ChunkPos, List<BlockPos>> map = pending(world);
        synchronized (PENDING) {
            if (map.containsKey(event.getChunk().getPos())) {
                // Not given its water yet: saved unmarked, so its next load finds them again.
                return;
            }
        }
        event.getData().getCompoundTag("Level").setBoolean(TAG, true);
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.world instanceof WorldServer) {
            run((WorldServer) event.world);
        }
    }

    public static int run(WorldServer world) {
        Map<ChunkPos, List<BlockPos>> work;
        Map<ChunkPos, List<BlockPos>> map = pending(world);
        synchronized (PENDING) {
            if (map.isEmpty()) {
                return 0;
            }
            work = new LinkedHashMap<ChunkPos, List<BlockPos>>(map);
            map.clear();
        }
        int given = 0;
        for (Map.Entry<ChunkPos, List<BlockPos>> e : work.entrySet()) {
            Chunk chunk = world.getChunkProvider().getLoadedChunk(e.getKey().x, e.getKey().z);
            if (chunk == null) {
                continue;
            }
            for (BlockPos pos : e.getValue()) {
                if (RULES.containsKey(world.getBlockState(pos).getBlock()) && !Waterlogging.hasWater(world, pos)
                        && Waterlogging.setWater(world, pos, true, 2)) {
                    given++;
                }
            }
            chunk.markDirty();
        }
        if (given > 0) {
            RetroFutureUpdateAquatic.LOGGER.debug("Gave water back to {} blocks saved before waterlogging.", given);
        }
        return given;
    }
}
