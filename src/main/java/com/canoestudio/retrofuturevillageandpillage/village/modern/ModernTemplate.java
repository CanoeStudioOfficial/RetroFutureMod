package com.canoestudio.retrofuturevillageandpillage.village.modern;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import com.google.common.base.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModernTemplate {

    private static final Map<String, ModernTemplate> CACHE = new HashMap<String, ModernTemplate>();
    private static final Map<String, ModernTemplate> CACHE_118 = new HashMap<String, ModernTemplate>();

    private static final String V118 = "v1_18/";

    private static final ModernTemplate EMPTY = new ModernTemplate("empty", new NBTTagCompound());

    final String location;
    final BlockPos size;
    final PaletteEntry[] palette;
    final List<BlockEntry> blocks = new ArrayList<BlockEntry>();
    final List<Jigsaw> jigsaws = new ArrayList<Jigsaw>();
    private List<Jigsaw> sortedJigsaws;
    final List<EntityEntry> entities = new ArrayList<EntityEntry>();

    static final class PaletteEntry {
        final String[] names;
        final NBTTagCompound props;
        final String source;
        final NBTTagCompound sourceProps;
        private IBlockState state;
        private boolean resolved;

        PaletteEntry(NBTTagCompound tag) {
            NBTTagList list = tag.getTagList("Names", 8);
            this.names = new String[list.tagCount()];
            for (int i = 0; i < this.names.length; i++) {
                this.names[i] = list.getStringTagAt(i);
            }
            this.props = tag.getCompoundTag("Props");
            this.source = tag.getString("Src");
            this.sourceProps = tag.getCompoundTag("SrcProps");

            // The structure files were converted before the bell knew how it hangs; 1.14's own
            // property is still beside the converted ones, and the names are the same.
            if ("minecraft:bell".equals(this.source) && this.sourceProps.hasKey("attachment")
                    && !this.props.hasKey("attachment")) {
                this.props.setString("attachment", this.sourceProps.getString("attachment"));
            }
            // Likewise the grindstone's face, from before it could hang on a wall.
            if ("minecraft:grindstone".equals(this.source) && this.sourceProps.hasKey("face")
                    && !this.props.hasKey("face")) {
                this.props.setString("face", this.sourceProps.getString("face"));
            }
            // The converter wrote 1.12.2's sandstone slab as variant=sand, its translation key; the
            // property value is "sandstone". "sand" does not parse, so the slab fell back to its
            // default, smooth stone, all over desert villages.
            if ("sand".equals(this.props.getString("variant")) && this.names.length > 0
                    && ("minecraft:stone_slab".equals(this.names[0]) || "minecraft:double_stone_slab".equals(this.names[0]))) {
                this.props.setString("variant", "sandstone");
            }
        }

        @Nullable
        IBlockState state() {
            if (!this.resolved) {
                IBlockState backport = BackportBlocks.resolve(this.source, this.sourceProps, this.props);
                this.state = backport != null ? backport : resolve(this.names, this.props);
                // With Future MC's blocks kept, its barrel, lantern or bell goes in place of this
                // mod's hidden one, keeping 1.14's own properties.
                if (this.state != null) {
                    java.util.Map<String, String> extra = new java.util.HashMap<String, String>();
                    for (String key : this.sourceProps.getKeySet()) {
                        extra.put(key, this.sourceProps.getString(key));
                    }
                    this.state = com.canoestudio.retrofuturevillageandpillage.compat.FutureMc.preferred(this.state, extra);
                }
                this.resolved = true;
            }
            return this.state;
        }

        boolean isAir() {
            IBlockState s = state();
            return s != null && s.getBlock() == Blocks.AIR;
        }
    }

    static final class BlockEntry {
        final BlockPos pos;
        final int state;
        @Nullable
        final NBTTagCompound nbt;

        BlockEntry(BlockPos pos, int state, @Nullable NBTTagCompound nbt) {
            this.pos = pos;
            this.state = state;
            this.nbt = nbt;
        }
    }

    static final class Jigsaw {
        final BlockPos pos;
        final EnumFacing facing;
        final String pool;
        final String name;
        final String target;
        @Nullable
        final EnumFacing top;
        final boolean rollable;

        Jigsaw(BlockPos pos, EnumFacing facing, String pool, String attachment) {
            this(pos, facing, pool, attachment, attachment, facing.getAxis().isHorizontal() ? EnumFacing.UP : null, "");
        }

        Jigsaw(BlockPos pos, EnumFacing facing, String pool, String name, String target, @Nullable EnumFacing top,
               String joint) {
            this.pos = pos;
            this.facing = facing;
            this.pool = pool;
            this.name = name;
            this.target = target;
            this.top = top;
            this.rollable = joint.isEmpty() ? !facing.getAxis().isHorizontal() : "rollable".equals(joint);
        }
    }

    static final class EntityEntry {
        final double x;
        final double y;
        final double z;
        final BlockPos block;
        final NBTTagCompound tag;

        EntityEntry(NBTTagCompound tag) {
            NBTTagList pos = tag.getTagList("pos", 6);
            this.x = pos.getDoubleAt(0);
            this.y = pos.getDoubleAt(1);
            this.z = pos.getDoubleAt(2);
            int[] b = tag.getIntArray("block");
            this.block = new BlockPos(b[0], b[1], b[2]);
            this.tag = tag;
        }
    }

    static final class PlacedJigsaw {
        final BlockPos pos;
        final EnumFacing facing;
        @Nullable
        final EnumFacing top;
        final Jigsaw source;

        PlacedJigsaw(BlockPos pos, EnumFacing facing, @Nullable EnumFacing top, Jigsaw source) {
            this.pos = pos;
            this.facing = facing;
            this.top = top;
            this.source = source;
        }

        boolean attachesTo(PlacedJigsaw other) {
            return this.facing == other.facing.getOpposite()
                    && (this.source.rollable || this.top == other.top)
                    && this.source.target.equals(other.source.name);
        }
    }

    private ModernTemplate(String location, NBTTagCompound tag) {
        this.location = location;
        int[] s = tag.getIntArray("size");
        this.size = s.length == 3 ? new BlockPos(s[0], s[1], s[2]) : new BlockPos(1, 1, 1);

        NBTTagList pal = tag.getTagList("palette", 10);
        this.palette = new PaletteEntry[pal.tagCount()];
        for (int i = 0; i < this.palette.length; i++) {
            this.palette[i] = new PaletteEntry(pal.getCompoundTagAt(i));
        }

        NBTTagList blockList = tag.getTagList("blocks", 10);
        for (int i = 0; i < blockList.tagCount(); i++) {
            NBTTagCompound b = blockList.getCompoundTagAt(i);
            int[] p = b.getIntArray("pos");
            this.blocks.add(new BlockEntry(new BlockPos(p[0], p[1], p[2]), b.getInteger("state"),
                    b.hasKey("nbt") ? b.getCompoundTag("nbt") : null));
        }

        NBTTagList jigsawList = tag.getTagList("jigsaws", 10);
        for (int i = 0; i < jigsawList.tagCount(); i++) {
            NBTTagCompound j = jigsawList.getCompoundTagAt(i);
            int[] p = j.getIntArray("pos");
            BlockPos pos = new BlockPos(p[0], p[1], p[2]);
            EnumFacing facing = EnumFacing.byName(j.getString("facing"));
            if (j.hasKey("target")) {
                this.jigsaws.add(new Jigsaw(pos, facing, j.getString("pool"), j.getString("name"), j.getString("target"),
                        EnumFacing.byName(j.getString("top")), j.getString("joint")));
            } else {
                this.jigsaws.add(new Jigsaw(pos, facing, j.getString("pool"), j.getString("attach")));
            }
        }

        NBTTagList entityList = tag.getTagList("entities", 10);
        for (int i = 0; i < entityList.tagCount(); i++) {
            this.entities.add(new EntityEntry(entityList.getCompoundTagAt(i)));
        }
    }

    public static synchronized ModernTemplate get(String location) {
        ModernTemplate template = CACHE.get(location);
        if (template == null) {
            template = load(location);
            CACHE.put(location, template);
        }
        return template;
    }

    public static synchronized ModernTemplate get(String location, boolean modern) {
        if (!modern) {
            return get(location);
        }
        ModernTemplate template = CACHE_118.get(location);
        if (template == null) {
            template = ModernTemplate.class.getResource(path(V118 + location)) != null ? load(V118 + location) : get(location);
            CACHE_118.put(location, template);
        }
        return template;
    }

    private static String path(String location) {
        return "/assets/" + RetroFutureVillageAndPillage.MOD_ID + "/structures/" + location + ".nbt";
    }

    private static ModernTemplate load(String location) {
        String path = path(location);
        InputStream in = ModernTemplate.class.getResourceAsStream(path);
        if (in == null) {
            RetroFutureVillageAndPillage.LOGGER.warn("Village structure {} is missing from the jar.", location);
            return EMPTY;
        }
        try {
            return new ModernTemplate(location, CompressedStreamTools.readCompressed(in));
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not read village structure {}.", location, e);
            return EMPTY;
        } finally {
            try {
                in.close();
            } catch (Exception ignored) {
                // Nothing useful to do.
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Placement geometry, matching 1.14's Template with no mirror and the pivot at the origin
    // ---------------------------------------------------------------------------------------------

    static BlockPos transform(BlockPos pos, Rotation rotation) {
        int x = pos.getX();
        int z = pos.getZ();
        switch (rotation) {
            case CLOCKWISE_90:
                return new BlockPos(-z, pos.getY(), x);
            case CLOCKWISE_180:
                return new BlockPos(-x, pos.getY(), -z);
            case COUNTERCLOCKWISE_90:
                return new BlockPos(z, pos.getY(), -x);
            default:
                return pos;
        }
    }

    StructureBoundingBox boundingBox(BlockPos at, Rotation rotation) {
        BlockPos a = transform(BlockPos.ORIGIN, rotation);
        BlockPos b = transform(new BlockPos(this.size.getX() - 1, this.size.getY() - 1, this.size.getZ() - 1), rotation);
        return new StructureBoundingBox(
                Math.min(a.getX(), b.getX()) + at.getX(), Math.min(a.getY(), b.getY()) + at.getY(),
                Math.min(a.getZ(), b.getZ()) + at.getZ(),
                Math.max(a.getX(), b.getX()) + at.getX(), Math.max(a.getY(), b.getY()) + at.getY(),
                Math.max(a.getZ(), b.getZ()) + at.getZ());
    }

    List<PlacedJigsaw> jigsaws(BlockPos at, Rotation rotation, java.util.Random random, boolean sorted) {
        List<Jigsaw> source = sorted ? sortedJigsaws() : this.jigsaws;
        List<PlacedJigsaw> out = new ArrayList<PlacedJigsaw>(source.size());
        for (Jigsaw j : source) {
            out.add(new PlacedJigsaw(transform(j.pos, rotation).add(at), rotation.rotate(j.facing),
                    j.top == null ? null : rotation.rotate(j.top), j));
        }
        if (random != null) {
            Collections.shuffle(out, random);
        }
        return out;
    }

    private synchronized List<Jigsaw> sortedJigsaws() {
        if (this.sortedJigsaws == null) {
            List<Jigsaw> sorted = new ArrayList<Jigsaw>(this.jigsaws);
            sorted.sort(java.util.Comparator.<Jigsaw>comparingInt(j -> j.pos.getY())
                    .thenComparingInt(j -> j.pos.getX()).thenComparingInt(j -> j.pos.getZ()));
            this.sortedJigsaws = sorted;
        }
        return this.sortedJigsaws;
    }

    // ---------------------------------------------------------------------------------------------
    // Block resolution
    // ---------------------------------------------------------------------------------------------

    @Nullable
    static IBlockState resolve(String[] names, NBTTagCompound props) {
        for (String name : names) {
            ResourceLocation id = new ResourceLocation(name);
            if (!ForgeRegistries.BLOCKS.containsKey(id)) {
                continue;
            }
            Block block = ForgeRegistries.BLOCKS.getValue(id);
            if (block == null) {
                continue;
            }
            IBlockState state = block.getDefaultState();
            for (String key : props.getKeySet()) {
                state = with(state, key, props.getString(key));
            }
            return state;
        }
        return null;
    }

    private static IBlockState with(IBlockState state, String name, String value) {
        IProperty<?> property = state.getBlock().getBlockState().getProperty(name);
        return property == null ? state : withValue(state, property, value);
    }

    private static <T extends Comparable<T>> IBlockState withValue(IBlockState state, IProperty<T> property, String value) {
        Optional<T> parsed = property.parseValue(value);
        return parsed.isPresent() ? state.withProperty(property, parsed.get()) : state;
    }
}
