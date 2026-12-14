package com.canoestudio.retrofuturecore.waterlog.builtin;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.List;

public final class ChunkWater {

    public static final String EXTENDED = "retrofuturecore:extended";

    public static final int MIN_Y = -64;
    public static final int MAX_Y = 320;
    private static final int SECTIONS = (MAX_Y - MIN_Y) >> 4;

    final int chunkX;
    final int chunkZ;
    private final long[][] sections = new long[SECTIONS][];
    private final List<NBTTagCompound> kept = new ArrayList<NBTTagCompound>();
    private volatile int count;

    public ChunkWater(int chunkX, int chunkZ) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
    }

    public static boolean inRange(int y) {
        return y >= MIN_Y && y < MAX_Y;
    }

    private static int index(int x, int y, int z) {
        return (y & 15) << 8 | (z & 15) << 4 | (x & 15);
    }

    public boolean has(int x, int y, int z) {
        if (this.count == 0 || !inRange(y)) {
            return false;
        }
        long[] bits = this.sections[(y - MIN_Y) >> 4];
        if (bits == null) {
            return false;
        }
        int i = index(x, y, z);
        return (bits[i >> 6] & (1L << (i & 63))) != 0;
    }

    public boolean has(BlockPos pos) {
        return has(pos.getX(), pos.getY(), pos.getZ());
    }

    public boolean set(int x, int y, int z, boolean water) {
        if (!inRange(y)) {
            return false;
        }
        int s = (y - MIN_Y) >> 4;
        long[] bits = this.sections[s];
        if (bits == null) {
            if (!water) {
                return false;
            }
            bits = new long[64];
            this.sections[s] = bits;
        }
        int i = index(x, y, z);
        long mask = 1L << (i & 63);
        boolean had = (bits[i >> 6] & mask) != 0;
        if (had == water) {
            return false;
        }
        if (water) {
            bits[i >> 6] |= mask;
            this.count++;
        } else {
            bits[i >> 6] &= ~mask;
            this.count--;
        }
        return true;
    }

    public boolean set(BlockPos pos, boolean water) {
        return set(pos.getX(), pos.getY(), pos.getZ(), water);
    }

    public int size() {
        return this.count;
    }

    public void copyFrom(ChunkWater other) {
        for (int s = 0; s < SECTIONS; s++) {
            long[] bits = other.sections[s];
            this.sections[s] = bits == null ? null : bits.clone();
        }
        this.count = other.count;
    }

    public void clear() {
        for (int s = 0; s < SECTIONS; s++) {
            this.sections[s] = null;
        }
        this.count = 0;
    }

    public List<BlockPos> positions() {
        List<BlockPos> out = new ArrayList<BlockPos>(this.count);
        if (this.count == 0) {
            return out;
        }
        for (int s = 0; s < SECTIONS; s++) {
            long[] bits = this.sections[s];
            if (bits == null) {
                continue;
            }
            int baseY = MIN_Y + (s << 4);
            for (int w = 0; w < 64; w++) {
                long word = bits[w];
                while (word != 0) {
                    int b = Long.numberOfTrailingZeros(word);
                    word &= word - 1;
                    int i = w << 6 | b;
                    out.add(new BlockPos(this.chunkX << 4 | (i & 15), baseY + (i >> 8), this.chunkZ << 4 | (i >> 4 & 15)));
                }
            }
        }
        return out;
    }

    // ---- saving ----

    public NBTBase serialize() {
        NBTTagList inside = new NBTTagList();
        NBTTagList outside = new NBTTagList();
        String water = String.valueOf(Blocks.WATER.getRegistryName());
        for (BlockPos pos : positions()) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setLong("pos", pos.toLong());
            tag.setString("id", water);
            (pos.getY() >= 0 && pos.getY() < 256 ? inside : outside).appendTag(tag);
        }
        for (NBTTagCompound tag : this.kept) {
            long pos = tag.getTag("pos") instanceof NBTTagLong ? tag.getLong("pos") : 0L;
            int y = tag.getTag("pos") instanceof NBTTagLong ? BlockPos.fromLong(pos).getY() : 0;
            (y >= 0 && y < 256 ? inside : outside).appendTag(tag.copy());
        }
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setTag("data", inside);
        if (!outside.isEmpty()) {
            nbt.setTag(EXTENDED, outside);
        }
        nbt.setInteger("version", 2);
        return nbt;
    }

    public void deserialize(NBTBase nbtIn) {
        clear();
        this.kept.clear();
        this.unreadable = null;
        if (nbtIn instanceof NBTTagCompound) {
            NBTTagCompound nbt = (NBTTagCompound) nbtIn;
            if (nbt.hasKey(UNREADABLE, Constants.NBT.TAG_COMPOUND)) {
                this.unreadable = nbt.getCompoundTag(UNREADABLE).copy();
            }
            int version = nbt.getInteger("version");
            if (version != 1 && version != 2) {
                RetroFutureCore.LOGGER.warn("Chunk [{}, {}]: unknown Fluidlogged API data version {}; its water is kept "
                        + "for Fluidlogged API but not used.", this.chunkX, this.chunkZ, version);
                this.unreadable = nbt.copy();
                return;
            }
            read(nbt.getTagList("data", Constants.NBT.TAG_COMPOUND));
            read(nbt.getTagList(EXTENDED, Constants.NBT.TAG_COMPOUND));
        } else if (nbtIn instanceof NBTTagList) {
            // Fluidlogged API's oldest format: a list of {id, pos (long)}.
            read((NBTTagList) nbtIn);
        }
    }

    public static final String UNREADABLE = "retrofuturecore:unreadable";

    private NBTTagCompound unreadable;

    public NBTBase serializeForSave() {
        if (this.unreadable != null && this.count == 0 && this.kept.isEmpty()) {
            return this.unreadable.copy();
        }
        NBTBase out = serialize();
        if (this.unreadable != null) {
            ((NBTTagCompound) out).setTag(UNREADABLE, this.unreadable.copy());
        }
        return out;
    }

    private void read(NBTTagList list) {
        for (int n = 0; n < list.tagCount(); n++) {
            NBTBase base = list.get(n);
            if (!(base instanceof NBTTagCompound)) {
                continue;
            }
            NBTTagCompound tag = (NBTTagCompound) base;
            if (!tag.hasKey("id", Constants.NBT.TAG_STRING) || !tag.hasKey("pos", Constants.NBT.TAG_ANY_NUMERIC)) {
                continue;
            }
            NBTPrimitive posTag = (NBTPrimitive) tag.getTag("pos");
            int x;
            int y;
            int z;
            if (posTag instanceof NBTTagLong) {
                BlockPos pos = BlockPos.fromLong(posTag.getLong());
                x = pos.getX();
                y = pos.getY();
                z = pos.getZ();
            } else {
                // Fluidlogged API's own store: x in bits 0-3, z in 4-7, y (0-255) in 8-15.
                char c = (char) posTag.getInt();
                x = this.chunkX << 4 | c & 15;
                y = c >> 8;
                z = this.chunkZ << 4 | c >> 4 & 15;
            }
            Block block = Block.getBlockFromName(tag.getString("id"));
            boolean water = (block == Blocks.WATER || block == Blocks.FLOWING_WATER) && tag.getInteger("meta") == 0;
            if (water && inRange(y) && (x >> 4) == this.chunkX && (z >> 4) == this.chunkZ) {
                set(x, y, z, true);
            } else {
                NBTTagCompound copy = tag.copy();
                // Kept with a whole position, which Fluidlogged API reads at any height.
                copy.setLong("pos", new BlockPos(x, y, z).toLong());
                this.kept.add(copy);
            }
        }
    }

    public int sectionCount() {
        int n = 0;
        for (long[] bits : this.sections) {
            if (bits != null) {
                n++;
            }
        }
        return n;
    }

    public int keptCount() {
        return this.kept.size();
    }

    public List<NBTTagCompound> keptEntries() {
        List<NBTTagCompound> out = new java.util.ArrayList<NBTTagCompound>(this.kept.size());
        for (NBTTagCompound tag : this.kept) {
            out.add(tag.copy());
        }
        return out;
    }

    public void dropKept(BlockPos pos) {
        if (this.kept.isEmpty()) {
            return;
        }
        long p = pos.toLong();
        for (int i = this.kept.size() - 1; i >= 0; i--) {
            if (this.kept.get(i).getLong("pos") == p) {
                this.kept.remove(i);
            }
        }
    }
}
