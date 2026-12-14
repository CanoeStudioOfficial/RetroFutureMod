package com.canoestudio.retrofuturetrailsandtales.camel;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.MapGenStructureData;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class CamelVillages {

    static final String VP_START = "VBP_ModernVillage";
    static final String VP_PIECE = "VBP_ModernPiece";
    static final String VP_POOLS = "/assets/villagerbackport/structures/village/pools.json";
    static final String TOWN_CENTERS = "village/desert/town_centers";
    private static final String[] STRUCTURE_NAMES = {"Village", "OTGVillage"};

    private static final Map<String, Object[]> JIGSAWS = new HashMap<String, Object[]>();

    static {
        JIGSAWS.put("village/desert/town_centers/desert_meeting_point_1", new Object[] {new BlockPos(8, 0, 4), EnumFacing.SOUTH});
        JIGSAWS.put("village/desert/town_centers/desert_meeting_point_2", new Object[] {new BlockPos(6, 0, 1), EnumFacing.WEST});
        JIGSAWS.put("village/desert/town_centers/desert_meeting_point_3", new Object[] {new BlockPos(7, 0, 8), EnumFacing.NORTH});
    }

    @Nullable
    private static List<String> townCenters;

    @SubscribeEvent
    public void populate(PopulateChunkEvent.Post event) {
        // A camel is part of its village, as a villager is: in superflat it comes with the preset's villages
        // (1.12's flat generator never spawns animals at generation, but its villages do get their villagers).
        if (!event.getWorld().isRemote && CamelContent.enabled()
                && FlatWorlds.structure(event.getWorld(), Structures.VILLAGE)) {
            spawnInChunk(event.getWorld(), event.getChunkX(), event.getChunkZ());
        }
    }

    public static final class Spot {
        public final Vec3d pos;
        public final float yaw;
        final BlockPos anchor;

        Spot(Vec3d pos, float yaw) {
            this(pos, yaw, new BlockPos(pos));
        }

        Spot(Vec3d pos, float yaw, BlockPos anchor) {
            this.pos = pos;
            this.yaw = yaw;
            this.anchor = anchor;
        }
    }

    public static void spawnInChunk(World world, int chunkX, int chunkZ) {
        int x0 = (chunkX << 4) + 8;
        int z0 = (chunkZ << 4) + 8;
        for (Spot spot : spotsNear(world, chunkX, chunkZ)) {
            int x = spot.anchor.getX();
            int z = spot.anchor.getZ();
            if (x >= x0 && x <= x0 + 15 && z >= z0 && z <= z0 + 15) {
                spawn(world, spot);
            }
        }
    }

    private static final Map<MapStorage, Set<String>> NO_FILE = new WeakHashMap<MapStorage, Set<String>>();
    private static java.lang.reflect.Field loadedData;

    @Nullable
    @SuppressWarnings("unchecked")
    static MapGenStructureData structureData(World world, String name) {
        MapStorage storage = world.getPerWorldStorage();
        Set<String> absent = NO_FILE.get(storage);
        if (absent != null && absent.contains(name)) {
            try {
                if (loadedData == null) {
                    loadedData = ObfuscationReflectionHelper.findField(MapStorage.class, "field_75749_b");
                }
                WorldSavedData d = ((Map<String, WorldSavedData>) loadedData.get(storage)).get(name);
                return d instanceof MapGenStructureData ? (MapGenStructureData) d : null;
            } catch (ReflectiveOperationException | RuntimeException e) {
                absent.remove(name);
            }
        }
        MapGenStructureData data = (MapGenStructureData) storage.getOrLoadData(MapGenStructureData.class, name);
        if (data == null) {
            if (absent == null) {
                absent = new HashSet<String>();
                NO_FILE.put(storage, absent);
            }
            absent.add(name);
        }
        return data;
    }

    static List<Spot> spotsNear(World world, int chunkX, int chunkZ) {
        List<Spot> spots = new ArrayList<Spot>();
        for (String name : STRUCTURE_NAMES) {
            MapGenStructureData data;
            try {
                data = structureData(world, name);
            } catch (RuntimeException e) {
                continue;
            }
            if (data == null) {
                continue;
            }
            NBTTagCompound features = data.getTagCompound();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    String key = MapGenStructureData.formatChunkCoords(chunkX + dx, chunkZ + dz);
                    if (features.hasKey(key, Constants.NBT.TAG_COMPOUND)) {
                        Spot spot = spotOf(world, features.getCompoundTag(key));
                        if (spot != null) {
                            spots.add(spot);
                        }
                    }
                }
            }
        }
        return spots;
    }

    @Nullable
    static Spot spotOf(World world, NBTTagCompound start) {
        String id = start.getString("id");
        NBTTagList children = start.getTagList("Children", Constants.NBT.TAG_COMPOUND);
        if (VP_START.equals(id)) {
            for (int i = 0; i < children.tagCount(); i++) {
                NBTTagCompound piece = children.getCompoundTagAt(i);
                if (VP_PIECE.equals(piece.getString("id")) && TOWN_CENTERS.equals(piece.getString("Pool"))) {
                    return modernSpot(piece);
                }
            }
            return null;
        }
        if ("Village".equals(id) && start.getBoolean("Valid")) {
            for (int i = 0; i < children.tagCount(); i++) {
                NBTTagCompound piece = children.getCompoundTagAt(i);
                if ("ViStart".equals(piece.getString("id"))) {
                    return piece.getByte("Type") == 1 && !piece.getBoolean("Zombie") ? wellSpot(world, piece) : null;
                }
            }
        }
        return null;
    }

    @Nullable
    public static Spot modernSpot(NBTTagCompound piece) {
        List<String> centers = townCenters();
        int element = piece.getInteger("Element");
        if (element < 0 || element >= centers.size()) {
            return null;
        }
        Object[] jigsaw = JIGSAWS.get(centers.get(element));
        if (jigsaw == null) {
            return null;
        }
        Rotation rotation;
        try {
            rotation = Rotation.valueOf(piece.getString("Rotation"));
        } catch (IllegalArgumentException e) {
            return null;
        }
        BlockPos origin = new BlockPos(piece.getInteger("PosX"), piece.getInteger("PosY"), piece.getInteger("PosZ"));
        BlockPos rel = transform((BlockPos) jigsaw[0], rotation);
        BlockPos camelPiece = origin.add(rel).up();
        EnumFacing top = rotation.rotate((EnumFacing) jigsaw[1]);
        double x;
        double z;
        switch (top) {
            case EAST:
                x = 1.0D;
                z = 0.0D;
                break;
            case SOUTH:
                x = 1.0D;
                z = 1.0D;
                break;
            case WEST:
                x = 0.0D;
                z = 1.0D;
                break;
            default:
                x = 0.0D;
                z = 0.0D;
        }
        return new Spot(new Vec3d(camelPiece.getX() + x, camelPiece.getY(), camelPiece.getZ() + z), top.getHorizontalAngle() - 180.0F);
    }

    static BlockPos transform(BlockPos pos, Rotation rotation) {
        switch (rotation) {
            case CLOCKWISE_90:
                return new BlockPos(-pos.getZ(), pos.getY(), pos.getX());
            case CLOCKWISE_180:
                return new BlockPos(-pos.getX(), pos.getY(), -pos.getZ());
            case COUNTERCLOCKWISE_90:
                return new BlockPos(pos.getZ(), pos.getY(), -pos.getX());
            default:
                return pos;
        }
    }

    @Nullable
    static Spot wellSpot(World world, NBTTagCompound piece) {
        if (piece.getInteger("HPos") < 0) {
            return null;
        }
        int[] bb = piece.getIntArray("BB");
        if (bb.length != 6) {
            return null;
        }
        StructureBoundingBox box = new StructureBoundingBox(bb);
        double[][] corners = {{box.minX, box.minZ}, {box.maxX + 1, box.minZ}, {box.maxX + 1, box.maxZ + 1}, {box.minX, box.maxZ + 1}};
        BlockPos anchor = new BlockPos(box.minX + 2, 0, box.minZ + 2);
        Spot first = null;
        for (double[] c : corners) {
            BlockPos column = new BlockPos(c[0] - 0.5D, 0, c[1] - 0.5D);
            if (!world.isBlockLoaded(column)) {
                continue;
            }
            int y = world.getHeight(column.getX(), column.getZ());
            Spot spot = new Spot(new Vec3d(c[0], y, c[1]), 0.0F, anchor);
            if (first == null) {
                first = spot;
            }
            double half = EntityCamel.WIDTH / 2.0D;
            AxisAlignedBB aabb = new AxisAlignedBB(c[0] - half, y, c[1] - half, c[0] + half, y + EntityCamel.HEIGHT, c[1] + half);
            if (!world.collidesWithAnyBlock(aabb)) {
                return spot;
            }
        }
        return first;
    }

    private static void spawn(World world, Spot spot) {
        EntityCamel camel = new EntityCamel(world);
        camel.setLocationAndAngles(spot.pos.x, spot.pos.y, spot.pos.z, spot.yaw, 0.0F);
        camel.rotationYawHead = spot.yaw;
        camel.renderYawOffset = spot.yaw;
        camel.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(camel)), null);
        world.spawnEntity(camel);
    }

    public static synchronized List<String> townCenters() {
        if (townCenters != null) {
            return townCenters;
        }
        List<String> names = new ArrayList<String>();
        try (InputStream in = CamelVillages.class.getResourceAsStream(VP_POOLS)) {
            if (in != null) {
                JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject pool = root.getAsJsonObject(TOWN_CENTERS);
                JsonArray elements = pool == null ? null : pool.getAsJsonArray("elements");
                if (elements != null) {
                    for (JsonElement e : elements) {
                        JsonObject element = e.getAsJsonObject().getAsJsonObject("element");
                        names.add(element != null && element.has("location") ? element.get("location").getAsString() : "");
                    }
                }
            }
        } catch (Exception e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Could not read Village & Pillage's village pools; its desert villages get no camels.", e);
            names.clear();
        }
        townCenters = names;
        return names;
    }
}
