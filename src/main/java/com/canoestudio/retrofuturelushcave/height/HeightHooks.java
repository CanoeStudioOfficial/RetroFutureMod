package com.canoestudio.retrofuturelushcave.height;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.SPacketBlockChange;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.server.management.PlayerChunkMap;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.WorldInfo;

import javax.annotation.Nullable;
import java.io.File;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class HeightHooks {

    public static final String SECTIONS = RetroFutureLushCave.MOD_ID + ":Sections";
    public static final String DATA_FILE = RetroFutureLushCave.MOD_ID + "_height.dat";

    private static final Map<PlayerChunkMapEntry, Set<BlockPos>> OUTSIDE = new WeakHashMap<PlayerChunkMapEntry, Set<BlockPos>>();

    private HeightHooks() {
    }

    // ---------------------------------------------------------------------------------------------
    // Which worlds
    // ---------------------------------------------------------------------------------------------

    public static int surfaceHeight(int height) {
        return height < 0 ? 0 : height;
    }

    public static void worldConstructed(World world) {
        if (!world.isRemote && world.provider != null && world.provider.getDimension() == 0 && world.getWorldInfo() != null) {
            // A Farmer's Future Delight world opened without it is converted first (its own 1.18 world becomes ours).
            File ffdDir = worldDirectory(world.getSaveHandler());
            if (ffdDir != null) {
                // What changes in this old world as it opens (logged), and the whole world zipped first, once.
                com.canoestudio.retrofuturelushcave.upgrade.LoadChanges.atLoad(ffdDir, world.getWorldInfo());
                com.canoestudio.retrofuturelushcave.upgrade.ffd.FfdConversion.worldConstructed(world, ffdDir, world.getWorldInfo());
            }
            // The 1.12.2 overrides (docs/CAVE_OVERRIDE.md): the caves choice, and a new Default world made as ours.
            if (ffdDir != null) {
                com.canoestudio.retrofuturelushcave.caves.CaveOverride.worldConstructed(world, ffdDir, world.getWorldInfo());
            }
        }
        if (!HeightContent.allowed() || world.provider == null) {
            if (!world.isRemote && world.provider != null && world.provider.getDimension() == 0) {
                com.canoestudio.retrofuturelushcave.upgrade.AutoUpgrade.heightOff(worldDirectory(world.getSaveHandler()));
            }
            return;
        }
        WorldInfo info = world.getWorldInfo();
        if (info == null) {
            return;
        }
        if (world.provider.getDimension() != 0) {
            // Another dimension: only the ones in height.dimensions (or saved extended), under their own terrain.
            if (world.isRemote) {
                if (HeightDimensions.clientExtended(world.provider.getDimension())) {
                    extend(world);
                }
                return;
            }
            File saveDir = worldDirectory(world.getSaveHandler());
            if (saveDir != null) {
                HeightDimensions.serverWorldConstructed(world, saveDir);
            }
            return;
        }
        boolean ours = info.getTerrainType() == HeightContent.worldType();
        if (world.isRemote) {
            // The server's overworld of another mod's type, extended: it said so when the connection started.
            if (ours || serverOverworldExtended) {
                extend(world);
            }
            return;
        }
        File dir = worldDirectory(world.getSaveHandler());
        if (dir == null) {
            if (ours) {
                extend(world);
            }
            return;
        }
        // An old world marked for the upgrade to y -64..319 switches now (it becomes a Caves & Cliffs world).
        com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.worldConstructed(world, dir, info);
        ours = info.getTerrainType() == HeightContent.worldType();
        File file = new File(new File(dir, "data"), DATA_FILE);
        int min;
        int max;
        NBTTagCompound saved = read(file);
        if (saved != null && saved.hasKey("MinY") && saved.hasKey("MaxY")) {
            min = saved.getInteger("MinY");
            max = saved.getInteger("MaxY");
        } else {
            // A new world of another mod's type (RTG, OTG) in height.otherWorldTypes: extended under its own terrain.
            boolean other = !ours && com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.of(world) == null
                    && com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.hybridType(info.getTerrainType())
                    && !hasRegions(dir);
            min = ours || other ? HeightLayout.EXTENDED_MIN_Y : 0;
            max = ours || other ? HeightLayout.EXTENDED_MAX_Y : 256;
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("MinY", min);
            tag.setInteger("MaxY", max);
            write(file, tag);
            if (other) {
                com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.startHybrid(world, dir);
            }
        }
        com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade up =
                com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade.of(world);
        boolean hybrid = up != null && up.hybrid();
        boolean extended = min == HeightLayout.EXTENDED_MIN_Y && max == HeightLayout.EXTENDED_MAX_Y;
        if (extended && (ours || hybrid)) {
            extend(world);
            if (Heights.isExtended(world)) {
                RetroFutureLushCave.LOGGER.info("Extended height: this world runs from y {} to {}.", min, max - 1);
            }
        } else if (extended || ours) {
            // A world whose saved height and world type disagree (an edited level.dat): it keeps 0-255, since the
            // clients decide from the world type.
            RetroFutureLushCave.LOGGER.warn("Extended height: {} says y {}..{} but the world type is {}; the world keeps y 0-255.",
                    file, min, max - 1, info.getTerrainType().getName());
        }
    }

    public static volatile boolean serverOverworldExtended;

    public static boolean hasRegions(File dir) {
        String[] files = new File(dir, "region").list();
        if (files != null) {
            for (String f : files) {
                if (f.endsWith(".mca")) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean extendClient(World world) {
        if (!world.isRemote || Heights.isExtended(world) || !HeightContent.allowed()) {
            return false;
        }
        int dim = world.provider.getDimension();
        if (dim == 0 ? !serverOverworldExtended : !HeightDimensions.clientExtended(dim)) {
            return false;
        }
        extend(world);
        return Heights.isExtended(world);
    }

    @Nullable
    private static String overridden;
    private static boolean probed;

    private static void extend(World world) {
        ((HeightWorld) world).retrofuturelushcave$setHeight(HeightLayout.EXTENDED_MIN_Y, HeightLayout.EXTENDED_MAX_Y);
        if (!probed) {
            probed = true;
            overridden = probe(world);
            String stellar = com.canoestudio.retrofuturelushcave.height.asm.StellarCoreCompat.version();
            if (overridden != null && stellar != null) {
                RetroFutureLushCave.LOGGER.error("Extended height is OFF: {}. StellarCore {} is installed (adapting its "
                        + "World checks: {}), so the world keeps y 0-255. Set B:WorldBlockPosJudgement=false in "
                        + "config/stellar_core.cfg.", overridden, stellar,
                        com.canoestudio.retrofuturelushcave.height.asm.StellarCoreCompat.result());
            } else if (overridden != null) {
                RetroFutureLushCave.LOGGER.error("Extended height is OFF: {}. Another mod replaces that method after this "
                        + "mod's patch (a mixin @Overwrite), so the world keeps y 0-255.", overridden);
            }
        }
        if (overridden != null) {
            ((HeightWorld) world).retrofuturelushcave$setHeight(0, 256);
        }
    }

    @Nullable
    private static String probe(World world) {
        int[][] cases = {{-65, 1}, {-64, 0}, {319, 0}, {320, 1}};
        for (int[] c : cases) {
            BlockPos pos = new BlockPos(0, c[0], 0);
            boolean outside = c[1] == 1;
            if (world.isOutsideBuildHeight(pos) != outside) {
                return "World.isOutsideBuildHeight(y " + c[0] + ") answers " + !outside;
            }
            if (world.isValid(pos) == outside) {
                return "World.isValid(y " + c[0] + ") answers " + outside;
            }
        }
        return null;
    }

    @Nullable
    public static String overridden() {
        return overridden;
    }

    @Nullable
    public static File saveDirectory(World world) {
        return worldDirectory(world.getSaveHandler());
    }

    public static void readChunk(World world, NBTTagCompound level) {
        if (com.canoestudio.retrofuturelushcave.upgrade.ffd.FfdConversion.lazyActive()) {
            com.canoestudio.retrofuturelushcave.upgrade.ffd.FfdConversion.readChunk(world, saveDirectory(world), level);
        }
    }

    @Nullable
    private static File worldDirectory(@Nullable ISaveHandler handler) {
        try {
            return handler == null ? null : handler.getWorldDirectory();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    static NBTTagCompound readData(File file) {
        return read(file);
    }

    @Nullable
    private static NBTTagCompound read(File file) {
        if (!file.isFile()) {
            return null;
        }
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(file);
            try {
                return CompressedStreamTools.readCompressed(in);
            } finally {
                in.close();
            }
        } catch (Exception e) {
            RetroFutureLushCave.LOGGER.error("Extended height: could not read {}.", file, e);
            return null;
        }
    }

    static void writeData(File file, NBTTagCompound tag) {
        write(file, tag);
    }

    private static void write(File file, NBTTagCompound tag) {
        try {
            file.getParentFile().mkdirs();
            java.io.FileOutputStream out = new java.io.FileOutputStream(file);
            try {
                CompressedStreamTools.writeCompressed(tag, out);
            } finally {
                out.close();
            }
        } catch (Exception e) {
            RetroFutureLushCave.LOGGER.error("Extended height: could not write {}.", file, e);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Saving
    // ---------------------------------------------------------------------------------------------

    public static ExtendedBlockStorage[] vanillaSections(Chunk chunk) {
        ExtendedBlockStorage[] all = chunk.getBlockStorageArray();
        return all.length == HeightLayout.VANILLA_SECTIONS ? all : Arrays.copyOf(all, HeightLayout.VANILLA_SECTIONS);
    }

    public static void writeSections(Chunk chunk, World world, NBTTagCompound level) {
        ExtendedBlockStorage[] all = chunk.getBlockStorageArray();
        if (all.length <= HeightLayout.VANILLA_SECTIONS) {
            return;
        }
        boolean sky = world.provider.hasSkyLight();
        NBTTagList list = new NBTTagList();
        for (int slot = HeightLayout.VANILLA_SECTIONS; slot < all.length; slot++) {
            ExtendedBlockStorage section = all[slot];
            if (section == Chunk.NULL_BLOCK_STORAGE) {
                continue;
            }
            list.appendTag(writeSection(section, sky));
        }
        level.setTag(SECTIONS, list);
    }

    static NBTTagCompound writeSection(ExtendedBlockStorage section, boolean sky) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("Y", (byte) (section.getYLocation() >> 4));
        byte[] blocks = new byte[4096];
        NibbleArray data = new NibbleArray();
        NibbleArray add = section.getData().getDataForNBT(blocks, data);
        tag.setByteArray("Blocks", blocks);
        tag.setByteArray("Data", data.getData());
        if (add != null) {
            tag.setByteArray("Add", add.getData());
        }
        IdsCompat.writePalette(section.getData(), tag);
        tag.setByteArray("BlockLight", section.getBlockLight().getData());
        tag.setByteArray("SkyLight", sky ? section.getSkyLight().getData() : new byte[section.getBlockLight().getData().length]);
        return tag;
    }

    public static void readSections(Chunk chunk, NBTTagCompound level) {
        ExtendedBlockStorage[] all = chunk.getBlockStorageArray();
        if (all.length <= HeightLayout.VANILLA_SECTIONS || !level.hasKey(SECTIONS, 9)) {
            return;
        }
        boolean sky = chunk.getWorld().provider.hasSkyLight();
        NBTTagList list = level.getTagList(SECTIONS, 10);
        NBTTagList lost = null;
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            int y = tag.getByte("Y");
            int slot = HeightLayout.sectionSlot(y);
            if (slot < HeightLayout.VANILLA_SECTIONS || slot >= all.length) {
                continue;
            }
            if (IdsCompat.paletteLost(level, tag)) {
                // Written by 1.1.5 or older under Roughly Enough IDs: palette indices without their palette. Decoding
                // them would make up blocks (and nulls); the section stays empty and its tag is kept aside.
                if (lost == null) {
                    lost = new NBTTagList();
                }
                lost.appendTag(tag.copy());
                continue;
            }
            all[slot] = readSection(tag, y, sky);
        }
        if (lost != null) {
            IdsCompat.keepLost(chunk, lost);
        }
    }

    static ExtendedBlockStorage readSection(NBTTagCompound tag, int y, boolean sky) {
        ExtendedBlockStorage section = new ExtendedBlockStorage(y << 4, sky);
        NibbleArray data = new NibbleArray(tag.getByteArray("Data"));
        NibbleArray add = tag.hasKey("Add", 7) ? new NibbleArray(tag.getByteArray("Add")) : null;
        IdsCompat.readPalette(section.getData(), tag);
        section.getData().setDataFromNBT(tag.getByteArray("Blocks"), data, add);
        section.setBlockLight(new NibbleArray(tag.getByteArray("BlockLight")));
        if (sky) {
            section.setSkyLight(new NibbleArray(tag.getByteArray("SkyLight")));
        }
        section.recalculateRefCounts();
        return section;
    }

    // ---------------------------------------------------------------------------------------------
    // Sending
    // ---------------------------------------------------------------------------------------------

    public static int chunkPacketFilter(int filter, Chunk chunk) {
        return filter == 65535 ? fullChunkFilter(chunk) : filter;
    }

    public static int fullChunkFilter(Chunk chunk) {
        int sections = chunk.getBlockStorageArray().length;
        return sections <= HeightLayout.VANILLA_SECTIONS ? 65535 : (1 << sections) - 1;
    }

    public static void blockChangedOutside(PlayerChunkMapEntry entry, PlayerChunkMap map, boolean sent, int x, int y, int z) {
        if (!sent) {
            return;
        }
        Set<BlockPos> pending = OUTSIDE.get(entry);
        if (pending == null) {
            pending = new LinkedHashSet<BlockPos>();
            OUTSIDE.put(entry, pending);
        }
        ChunkPos pos = entry.getPos();
        pending.add(new BlockPos((pos.x << 4) + x, y, (pos.z << 4) + z));
        map.entryChanged(entry);
    }

    public static void flushOutside(PlayerChunkMapEntry entry) {
        if (OUTSIDE.isEmpty()) {
            return;
        }
        Set<BlockPos> pending = OUTSIDE.remove(entry);
        Chunk chunk = entry.getChunk();
        if (pending == null || chunk == null || !entry.isSentToPlayers()) {
            return;
        }
        World world = chunk.getWorld();
        for (BlockPos pos : pending) {
            entry.sendPacket(new SPacketBlockChange(world, pos));
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock().hasTileEntity(state)) {
                TileEntity te = world.getTileEntity(pos);
                SPacketUpdateTileEntity update = te == null ? null : te.getUpdatePacket();
                if (update != null) {
                    entry.sendPacket(update);
                }
            }
        }
        sentOutside += pending.size();
    }

    public static volatile long sentOutside;

    // ---------------------------------------------------------------------------------------------
    // Celeritas
    // ---------------------------------------------------------------------------------------------

    @Nullable
    public static ExtendedBlockStorage sectionAt(World world, int x, int sectionY, int z) {
        Chunk chunk = world.getChunk(x, z);
        return chunk == null ? null : sectionAt(chunk, sectionY);
    }

    @Nullable
    public static ExtendedBlockStorage sectionAt(Chunk chunk, int sectionY) {
        ExtendedBlockStorage[] all = chunk.getBlockStorageArray();
        int slot = HeightLayout.sectionSlot(sectionY);
        return slot < all.length ? all[slot] : null;
    }

    @Nullable
    public static ExtendedBlockStorage sectionAt(ExtendedBlockStorage[] sections, int sectionY) {
        int slot = HeightLayout.sectionSlot(sectionY);
        return slot < sections.length ? sections[slot] : null;
    }
}
