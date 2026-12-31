package com.canoestudio.retrofuturevillageandpillage.village.modern;

import com.canoestudio.retrofuturecore.structure.TreePaths;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;

import net.minecraft.block.BlockBush;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.template.TemplateManager;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * One placed element of a 1.14 village: 1.14's {@code AbstractVillagePiece}.
 *
 * <h2>Placing</h2>
 * Each chunk places the part of the piece inside it, as 1.14 does. A rigid piece goes exactly where
 * the layout put it. A terrain-matching piece - a street - is laid onto the ground block by block,
 * 1.14's {@code GravityStructureProcessor(WORLD_SURFACE_WG, -1)}: each column one below the surface,
 * so the path replaces the grass rather than sitting on it.
 *
 * <h2>Standing in for 1.14's terrain shaping</h2>
 * 1.14 also bends the terrain itself around a village as it generates, cutting hills back from
 * houses and building ground up under them. 1.12.2's generator cannot be told to, so a rigid piece
 * does the same with blocks: the template's air above floor level clears whatever terrain is inside
 * the building's footprint, and the column under each foundation block is filled down to solid
 * ground with the biome's own filler. Without either, a house on a slope is half buried on one side
 * and standing on stilts on the other.
 */
public class ModernVillagePiece extends StructureComponent
        implements com.canoestudio.retrofuturecore.structure.TerrainAdaptation.AdaptingPiece {

    /** How deep a foundation is filled before giving up, for a house on the edge of a cliff. */
    private static final int MAX_FOUNDATION = 24;

    private String poolName;
    private int elementIndex;
    private BlockPos pos;
    private int groundLevelDelta;
    private Rotation rotation;
    private Layout layout = Layout.V1_14;
    /** 26.3's jigsaw junctions, three ints each (see {@link #junctions}); none in a piece laid out otherwise. */
    private int[] junctions = new int[0];

    /** For loading from disk. */
    /** @return the 1.14 pool this piece was drawn from, e.g. {@code village/plains/streets} */
    String poolName() {
        return this.poolName;
    }

    public ModernVillagePiece() {
    }

    ModernVillagePiece(ModernPools.Element element, BlockPos pos, int groundLevelDelta, Rotation rotation,
                       StructureBoundingBox box, Layout layout) {
        super(0);
        this.layout = layout;
        this.poolName = element.pool.name;
        this.elementIndex = element.index;
        this.pos = pos;
        this.groundLevelDelta = groundLevelDelta;
        this.rotation = rotation;
        this.boundingBox = box;
    }

    ModernPools.Element element() {
        ModernPools.Pool pool = ModernPools.get(this.poolName, this.layout);
        if (pool == null || this.elementIndex < 0 || this.elementIndex >= pool.distinct.size()) {
            return new ModernPools.EmptyElement();
        }
        return pool.distinct.get(this.elementIndex);
    }

    BlockPos pos() {
        return this.pos;
    }

    Rotation rotation() {
        return this.rotation;
    }

    @Override
    public int groundLevelDelta() {
        return this.groundLevelDelta;
    }

    /** For a 1.18 terrain's beardifier (RetroFutureCore's TerrainAdaptation): rigid pieces get a beard of their own. */
    @Override
    public boolean rigid() {
        return element().projection == ModernPools.Projection.RIGID;
    }

    /** Where a joint met the ground; the 1.18 terrain is shaped around these too. Kept for 26.3's layout alone. */
    @Override
    public int[] junctions() {
        return this.junctions;
    }

    void addJunction(int x, int groundY, int z) {
        int n = this.junctions.length;
        this.junctions = java.util.Arrays.copyOf(this.junctions, n + 3);
        this.junctions[n] = x;
        this.junctions[n + 1] = groundY;
        this.junctions[n + 2] = z;
    }

    @Override
    public void offset(int x, int y, int z) {
        super.offset(x, y, z);
        this.pos = this.pos.add(x, y, z);
    }

    @Override
    protected void writeStructureToNBT(NBTTagCompound tag) {
        tag.setString("Pool", this.poolName);
        tag.setInteger("Element", this.elementIndex);
        tag.setInteger("PosX", this.pos.getX());
        tag.setInteger("PosY", this.pos.getY());
        tag.setInteger("PosZ", this.pos.getZ());
        tag.setInteger("GroundLevelDelta", this.groundLevelDelta);
        tag.setString("Rotation", this.rotation.name());
        this.layout.write(tag);
        if (this.junctions.length > 0) {
            tag.setIntArray("Junctions", this.junctions);
        }
    }

    @Override
    protected void readStructureFromNBT(NBTTagCompound tag, TemplateManager templates) {
        this.poolName = tag.getString("Pool");
        this.elementIndex = tag.getInteger("Element");
        this.pos = new BlockPos(tag.getInteger("PosX"), tag.getInteger("PosY"), tag.getInteger("PosZ"));
        this.groundLevelDelta = tag.getInteger("GroundLevelDelta");
        try {
            this.rotation = Rotation.valueOf(tag.getString("Rotation"));
        } catch (IllegalArgumentException e) {
            this.rotation = Rotation.NONE;
        }
        this.layout = Layout.read(tag);
        this.junctions = tag.getIntArray("Junctions");
    }

    @Override
    public boolean addComponentParts(World world, Random random, StructureBoundingBox area) {
        // The full height range, whatever the world's: Forge hands a structure each chunk clipped to
        // y 1 and up, and Farmer's Future Delight places structures inside a scope clipped to 0-255,
        // while 1.14 terrain can put a village above or below either. See WorldHeights.
        try (AutoCloseable scope = WorldHeights.enterFullHeight()) {
            StructureBoundingBox full = new StructureBoundingBox(area.minX, WorldHeights.minY(world), area.minZ,
                    area.maxX, WorldHeights.maxYExclusive(world) - 1, area.maxZ);
            // Forge drops nothing while it restores block snapshots: a plant the piece clears or cuts in two
            // (another mod's double flower) does not pop off as an item, as 1.14's structures drop nothing.
            boolean quiet = world.restoringBlockSnapshots;
            world.restoringBlockSnapshots = true;
            try {
                place(element(), world, random, full);
            } finally {
                world.restoringBlockSnapshots = quiet;
            }
        } catch (Exception e) {
            // A broken piece must never take the chunk down with it.
            RetroFutureVillageAndPillage.LOGGER.warn("Could not place village piece {} #{}.", this.poolName, this.elementIndex, e);
        }
        return true;
    }

    private void place(ModernPools.Element element, World world, Random random, StructureBoundingBox area) {
        if (element instanceof ModernPools.SingleElement) {
            placeTemplate((ModernPools.SingleElement) element, world, random, area);
        } else if (element instanceof ModernPools.FeatureElement) {
            if (area.isVecInside(this.pos)) {
                BlockPos ground = new BlockPos(this.pos.getX(), surface(world, this.pos.getX(), this.pos.getZ()), this.pos.getZ());
                VillageFeatures.place(((ModernPools.FeatureElement) element).feature, world, random, ground);
            }
        } else if (element instanceof ModernPools.ListElement) {
            for (ModernPools.Element sub : ((ModernPools.ListElement) element).elements) {
                place(sub, world, random, area);
            }
        }
    }

    private void placeTemplate(ModernPools.SingleElement element, World world, Random random, StructureBoundingBox area) {
        ModernTemplate template = element.template(this.layout);
        boolean rigid = element.projection == ModernPools.Projection.RIGID;
        int floor = this.boundingBox.minY + this.groundLevelDelta;
        Set<Long> foundation = new HashSet<Long>();
        // A rigid piece's cells, and its water, across all its chunks: see holdWater.
        Set<Long> own = rigid ? new HashSet<Long>() : null;
        List<BlockPos> water = rigid ? new ArrayList<BlockPos>() : null;

        for (ModernTemplate.BlockEntry block : template.blocks) {
            BlockPos rel = ModernTemplate.transform(block.pos, this.rotation);
            int x = this.pos.getX() + rel.getX();
            int z = this.pos.getZ() + rel.getZ();
            if (rigid) {
                BlockPos cell = this.pos.add(rel);
                own.add(cell.toLong());
                IBlockState planned = template.palette[block.state].state();
                if (planned != null && planned.getMaterial() == Material.WATER
                        && planned.getBlock() instanceof net.minecraft.block.BlockLiquid) {
                    water.add(cell);
                }
            }
            if (x < area.minX || x > area.maxX || z < area.minZ || z > area.maxZ) {
                continue;
            }
            int y = rigid ? this.pos.getY() + rel.getY() : ground(world, x, z) - 1 + rel.getY();
            BlockPos at = new BlockPos(x, y, z);
            if (!area.isVecInside(at)) {
                continue;
            }

            ModernTemplate.PaletteEntry entry = template.palette[block.state];
            IBlockState state = entry.state();

            if (state != null && state.getBlock() == Blocks.AIR) {
                // 1.14 places no template air at all (BlockIgnoreStructureProcessor.AIR_AND_STRUCTURE_BLOCK)
                // and shapes the terrain instead. The air above a rigid piece's floor stands in for that.
                if (rigid && y >= floor) {
                    clear(world, at);
                }
                continue;
            }

            // 1.18.2 runs a terrain-matching piece's processors before it drops the block onto the ground (its
            // GravityProcessor comes last), so their rolls and their world tests are at the piece's own height.
            BlockPos ruleAt = this.layout.modern() && !rigid ? new BlockPos(x, this.pos.getY() + rel.getY(), z) : at;
            if (!ModernPools.keeps(element, ruleAt, this.layout.modern())) {
                continue;
            }
            state = ModernPools.process(element.processors, entry, state, world, ruleAt, this.layout.modern());
            if (state == null) {
                continue;
            }
            state = state.withRotation(this.rotation);
            if (state.getBlock() instanceof net.minecraft.block.BlockTorch || state.getBlock() == Blocks.GRASS_PATH) {
                // A path too: 1.12.2's onBlockAdded turns a path with a solid block above into dirt, with a block
                // update that turns the next one, and so on. A street under a well took the well's whole path ring
                // with it. 1.14 and later check a path only when a neighbor changes in the world, not in worldgen.
                setWithoutSupportCheck(world, at, state);
                List<BlockPos> paths = PATHS.get();
                if (!rigid && paths != null && state.getBlock() == Blocks.GRASS_PATH) {
                    if (this.layout.modern() || !TreePaths.tree(world.getBlockState(at.up()))) {
                        paths.add(at);
                    }
                    TreePaths.placed(world, x >> 4, z >> 4);
                }
            } else if ("true".equals(entry.sourceProps.getString("waterlogged"))) {
                // 1.14's waterlogged block (the savanna fisher cottage's fence posts in its pool): with its
                // water through Fluidlogged API, else dry as 1.12.2 can only have it.
                com.canoestudio.retrofuturecore.waterlog.Waterlogging.placeWithWater(world, at, state, 2);
            } else {
                world.setBlockState(at, state, 2);
            }

            if (block.nbt != null) {
                applyTileEntity(world, at, block.nbt, random);
            }

            if (rigid && block.pos.getY() == 0 && state.getMaterial().isSolid()) {
                foundation.add(at.toLong());
            }
            if (!rigid) {
                clearPlantsAbove(world, at);
            }
        }

        for (Long packed : foundation) {
            fillBelow(world, BlockPos.fromLong(packed));
        }
        if (rigid) {
            StructureBoundingBox box = templateBox(own);
            for (BlockPos at : water) {
                holdWater(world, at, box, area);
            }
        }

        if (rigid) {
            for (ModernTemplate.EntityEntry entity : template.entities) {
                BlockPos rel = ModernTemplate.transform(entity.block, this.rotation);
                BlockPos at = this.pos.add(rel);
                if (area.isVecInside(at)) {
                    spawn(world, entity, random);
                }
            }
        }
    }

    /**
     * The rigid pieces' boxes of the structure whose pieces are being placed on this thread, set by its start
     * ({@link #placing}). See {@link #ground}.
     */
    private static final ThreadLocal<List<StructureBoundingBox>> RIGID_BOXES = new ThreadLocal<List<StructureBoundingBox>>();

    /**
     * The street paths placed by {@link #placing} that a tree may cover. Today the village's own trees and the chunk's,
     * which grow after it, make the paths right under their leaves and logs dirt. In 1.18's terrain the chunk's trees
     * stand already, so a path laid under one becomes dirt here; elsewhere Core does it once they have grown.
     */
    private static final ThreadLocal<List<BlockPos>> PATHS = new ThreadLocal<List<BlockPos>>();

    private static boolean inside(List<StructureBoundingBox> boxes, BlockPos at) {
        for (StructureBoundingBox box : boxes) {
            if (box.isVecInside(at)) {
                return true;
            }
        }
        return false;
    }

    /** @return the rigid pieces' boxes among a structure's pieces, for {@link #placing} */
    static List<StructureBoundingBox> rigidBoxes(List<StructureComponent> components) {
        List<StructureBoundingBox> boxes = new ArrayList<StructureBoundingBox>();
        for (StructureComponent c : components) {
            if (c instanceof ModernVillagePiece && ((ModernVillagePiece) c).rigid()) {
                boxes.add(c.getBoundingBox());
            }
        }
        return boxes;
    }

    /**
     * Runs a structure start's placement with its rigid pieces' boxes known to {@link #ground}.
     *
     * @param boxes from {@link #rigidBoxes}
     */
    static void placing(World world, List<StructureBoundingBox> boxes, Runnable place) {
        List<StructureBoundingBox> outer = RIGID_BOXES.get();
        List<BlockPos> outerPaths = PATHS.get();
        List<BlockPos> paths = new ArrayList<BlockPos>();
        RIGID_BOXES.set(boxes);
        PATHS.set(paths);
        try {
            place.run();
            for (BlockPos path : paths) {
                if (world.getBlockState(path).getBlock() == Blocks.GRASS_PATH && TreePaths.tree(world.getBlockState(path.up()))
                        && !inside(boxes, path.up())) {
                    TreePaths.turn(world, path);
                }
            }
        } finally {
            PATHS.set(outerPaths);
            RIGID_BOXES.set(outer);
        }
    }

    /**
     * Where a terrain-matching piece's column stands: {@link #surface}, looking past the structure's own rigid pieces.
     *
     * <p>1.14 and later drop a street onto {@code WORLD_SURFACE_WG}. While structures are placed, that heightmap still
     * holds the terrain as generated, so a street that the layout puts under a building (the jigsaw check only keeps
     * boxes apart, and a street's box sits below the building's) goes into the ground under it, out of sight. Read
     * from the chunk as it stands, the ground there is the building itself: a street under a well was laid over its
     * rim and its roof.
     */
    static int ground(World world, int x, int z) {
        List<StructureBoundingBox> all = RIGID_BOXES.get();
        if (all == null || all.isEmpty()) {
            return surface(world, x, z);
        }
        List<StructureBoundingBox> here = new ArrayList<StructureBoundingBox>();
        for (StructureBoundingBox b : all) {
            if (x >= b.minX && x <= b.maxX && z >= b.minZ && z <= b.maxZ) {
                here.add(b);
            }
        }
        return here.isEmpty() ? surface(world, x, z) : surface(world, x, z, here);
    }

    /**
     * 1.14's surface: one above the highest block that is solid or liquid, ignoring leaves and plants.
     *
     * <p>Not {@code World.getTopSolidOrLiquidBlock}: despite its name 1.12.2's version only stops at
     * blocks that block movement, so it looks straight through water to the sea floor. A street laid
     * with it runs along the bottom of a lake instead of becoming 1.14's plank bridge across it.
     */
    static int surface(World world, int x, int z) {
        return surface(world, x, z, java.util.Collections.<StructureBoundingBox>emptyList());
    }

    /** {@link #surface}, not counting blocks inside {@code skip} (boxes over this column). */
    private static int surface(World world, int x, int z, List<StructureBoundingBox> skip) {
        if (world instanceof com.canoestudio.retrofuturecore.structure.DecorationRegion) {
            // The chunk is being decorated: today's WORLD_SURFACE_WG itself, with nothing built in it.
            return ((com.canoestudio.retrofuturecore.structure.DecorationRegion) world).ground("WORLD_SURFACE_WG", x, z);
        }
        net.minecraft.world.chunk.Chunk chunk = world.getChunk(x >> 4, z >> 4);
        int bottom = WorldHeights.minY(world);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, WorldHeights.topOfFilledSections(world, chunk), z);
        scan:
        while (at.getY() >= bottom) {
            for (StructureBoundingBox b : skip) {
                if (at.getY() >= b.minY && at.getY() <= b.maxY) {
                    at.setY(b.minY - 1);
                    continue scan;
                }
            }
            IBlockState state = chunk.getBlockState(at);
            Material m = state.getMaterial();
            if ((m.blocksMovement() || m.isLiquid()) && !state.getBlock().isLeaves(state, world, at)
                    && !state.getBlock().isFoliage(world, at) && m != Material.WOOD) {
                return at.getY() + 1;
            }
            at.setY(at.getY() - 1);
        }
        return bottom;
    }

    /**
     * Places a torch without 1.12.2's placement check.
     *
     * <p>{@code BlockTorch.onBlockAdded} drops a torch on the spot if the block it is fixed to is not
     * there yet. A building is placed one chunk at a time, so a torch on a wall that falls in the
     * neighbouring chunk always arrives first and always dropped - every lamp and wall torch on a
     * chunk edge came off as an item. 1.14's torches only check when a neighbour changes, which is
     * what writing straight into the chunk gives: the wall arrives later without disturbing it.
     */
    private static void setWithoutSupportCheck(World world, BlockPos at, IBlockState state) {
        if (world instanceof com.canoestudio.retrofuturecore.structure.DecorationRegion) {
            world.setBlockState(at, state, 2);
            return;
        }
        net.minecraft.world.chunk.Chunk chunk = world.getChunk(at);
        net.minecraft.world.chunk.storage.ExtendedBlockStorage[] storage = chunk.getBlockStorageArray();
        // Which slot holds this height is the world's business: Farmer's Future Delight files y -64
        // to -1 after 255, not before 0.
        int section = WorldHeights.storageIndex(world, at.getY());
        if (section < 0 || section >= storage.length) {
            return;
        }
        if (storage[section] == net.minecraft.world.chunk.Chunk.NULL_BLOCK_STORAGE) {
            storage[section] = new net.minecraft.world.chunk.storage.ExtendedBlockStorage(at.getY() >> 4 << 4,
                    world.provider.hasSkyLight());
        }
        storage[section].set(at.getX() & 15, at.getY() & 15, at.getZ() & 15, state);
        chunk.markDirty();
        world.checkLight(at);
    }

    private static void clear(World world, BlockPos at) {
        if (asToday(world)) {
            return;
        }
        IBlockState existing = world.getBlockState(at);
        // Water is left alone: emptying a cell beside a lake lets the lake in.
        if (existing.getMaterial() != Material.AIR && !existing.getMaterial().isLiquid()) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
        }
    }

    /** A path laid through long grass should not have grass standing on it. */
    private static void clearPlantsAbove(World world, BlockPos at) {
        if (asToday(world)) {
            return;
        }
        for (int i = 1; i <= 2; i++) {
            BlockPos above = at.up(i);
            IBlockState state = world.getBlockState(above);
            if (state.getBlock() instanceof BlockBush || state.getMaterial() == Material.VINE) {
                world.setBlockState(above, Blocks.AIR.getDefaultState(), 2);
            } else {
                break;
            }
        }
    }

    /**
     * A rigid piece's water (a farm's channel, a pool) kept in place. 1.14's farms set their water in the bottom
     * layer with nothing under it, and the foundation only goes under solid blocks, so on a slope the channel hung
     * over the drop with only air below, or had another piece's crops beside it. 1.12.2's still water stays put only
     * until a neighbor changes (a farmer harvests the crop next to it, a player walks up), then runs out down the
     * hill. Here the ground under it is filled as under a house, and a cell beside it outside the piece and
     * that water would flow into (air, a crop, a plant) gets the foundation's filler. Nothing inside the piece's box is
     * ever touched, listed in its template or not: the plains fountain's water falls through open cells its template
     * leaves out, and filling those buried it in dirt. Water over water or a lake needs nothing.
     *
     * <p>The water's cells and the piece's box are known in every chunk the piece crosses, so a neighbor cell in
     * this chunk is held even when the water itself is in the chunk next door.
     */
    private static void holdWater(World world, BlockPos water, StructureBoundingBox own, StructureBoundingBox area) {
        if (asToday(world)) {
            return;
        }
        BlockPos below = water.down();
        if (area.isVecInside(water) && area.isVecInside(below) && !own.isVecInside(below)
                && !holdsWater(world.getBlockState(below))) {
            fillBelow(world, water);
        }
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            BlockPos next = water.offset(side);
            if (area.isVecInside(next) && !own.isVecInside(next) && !holdsWater(world.getBlockState(next))) {
                world.setBlockState(next, filler(world, next), 2);
            }
        }
    }

    /** The box around a piece's cells. */
    private static StructureBoundingBox templateBox(Set<Long> cells) {
        StructureBoundingBox box = StructureBoundingBox.getNewBoundingBox();
        for (Long cell : cells) {
            BlockPos at = BlockPos.fromLong(cell);
            box.expandTo(new StructureBoundingBox(at, at));
        }
        return box;
    }

    /** Whether water beside this stays put: other water, or a block 1.12.2's water cannot flow into. */
    private static boolean holdsWater(IBlockState state) {
        Material m = state.getMaterial();
        return m.isLiquid() || m.blocksMovement();
    }

    /** Whether the ground follows the village and nothing grows on it yet, so that its blocks are all there is to place. */
    private static boolean asToday(World world) {
        return world instanceof com.canoestudio.retrofuturecore.structure.DecorationRegion;
    }

    private static IBlockState filler(World world, BlockPos at) {
        IBlockState filler = world.getBiome(at).fillerBlock;
        if (filler.getBlock() == Blocks.SAND) {
            // Sand would fall straight back out from under a house; 1.12.2 puts sandstone under its
            // own sand for the same reason.
            filler = Blocks.SANDSTONE.getDefaultState();
        } else if (filler.getMaterial() == Material.AIR || filler.getBlock() instanceof net.minecraft.block.BlockFalling) {
            filler = Blocks.DIRT.getDefaultState();
        }
        return filler;
    }

    private static void fillBelow(World world, BlockPos foundation) {
        if (asToday(world)) {
            return;
        }
        IBlockState filler = filler(world, foundation);
        BlockPos at = foundation.down();
        int bottom = WorldHeights.minY(world);
        for (int i = 0; i < MAX_FOUNDATION && at.getY() > bottom; i++) {
            IBlockState existing = world.getBlockState(at);
            Material m = existing.getMaterial();
            if (m.isSolid() && m != Material.LEAVES && m != Material.PLANTS && m != Material.WOOD) {
                return;
            }
            world.setBlockState(at, filler, 2);
            at = at.down();
        }
    }

    private void applyTileEntity(World world, BlockPos at, NBTTagCompound extra, Random random) {
        TileEntity te = world.getTileEntity(at);
        if (te == null) {
            return;
        }
        NBTTagCompound tag = te.writeToNBT(new NBTTagCompound());
        tag.merge(extra);
        if (tag.hasKey("LootTable")) {
            tag.setLong("LootTableSeed", random.nextLong());
        }
        tag.setInteger("x", at.getX());
        tag.setInteger("y", at.getY());
        tag.setInteger("z", at.getZ());
        te.readFromNBT(tag);
        te.rotate(this.rotation);
        te.markDirty();
    }

    // ---------------------------------------------------------------------------------------------
    // Entities
    // ---------------------------------------------------------------------------------------------

    private void spawn(World world, ModernTemplate.EntityEntry entry, Random random) {
        double rx = entry.x;
        double rz = entry.z;
        double x;
        double z;
        // 1.14's Template.transformedVec3d. Unlike block positions, an entity's position rotates
        // about the far corner of its block, hence the 1.
        switch (this.rotation) {
            case CLOCKWISE_90:
                x = 1.0D - rz;
                z = rx;
                break;
            case CLOCKWISE_180:
                x = 1.0D - rx;
                z = 1.0D - rz;
                break;
            case COUNTERCLOCKWISE_90:
                x = rz;
                z = 1.0D - rx;
                break;
            default:
                x = rx;
                z = rz;
        }
        double wx = this.pos.getX() + x;
        double wy = this.pos.getY() + entry.y;
        double wz = this.pos.getZ() + z;

        NBTTagCompound tag = entry.tag;
        String kind = tag.getString("kind");
        Entity entity = create(world, kind, tag, random);
        if (entity == null) {
            return;
        }
        float yaw = tag.getFloat("yaw");
        entity.setLocationAndAngles(wx, wy, wz, yaw, 0.0F);
        entity.rotationYaw = entity.getRotatedYaw(this.rotation);
        if (entity instanceof EntityLiving) {
            ((EntityLiving) entity).rotationYawHead = entity.rotationYaw;
            ((EntityLiving) entity).renderYawOffset = entity.rotationYaw;
        }
        world.spawnEntity(entity);
    }

    private static Entity create(World world, String kind, NBTTagCompound tag, Random random) {
        if ("villager".equals(kind) || "nitwit".equals(kind)) {
            // 1.14's village villagers are unemployed or nitwits, never pre-employed. Building the
            // villager the way 1.12.2's own village pieces do and then dropping the trades it was
            // handed leaves it exactly where this mod's job system expects a newcomer to be: no
            // trades, no experience, so it is set unemployed - or, with the nitwit profession, made
            // a nitwit - and goes looking for a workstation.
            EntityVillager villager = new EntityVillager(world, "nitwit".equals(kind) ? 5 : 0);
            villager.finalizeMobSpawn(world.getDifficultyForLocation(new BlockPos(villager)), null, false);
            VillagerAccess.clearBuyingList(villager);
            if (tag.getBoolean("baby")) {
                villager.setGrowingAge(-24000);
            }
            return villager;
        }
        if ("zombie_villager".equals(kind)) {
            EntityZombieVillager zombie = new EntityZombieVillager(world);
            zombie.enablePersistence();
            return zombie;
        }
        if ("iron_golem".equals(kind)) {
            return new EntityIronGolem(world);
        }
        if ("cow".equals(kind)) {
            return new EntityCow(world);
        }
        if ("pig".equals(kind)) {
            return new EntityPig(world);
        }
        if ("sheep".equals(kind)) {
            EntitySheep sheep = new EntitySheep(world);
            sheep.setFleeceColor(EnumDyeColor.byMetadata(tag.getByte("color") & 15));
            return sheep;
        }
        if ("horse".equals(kind)) {
            EntityHorse horse = new EntityHorse(world);
            NBTTagCompound data = horse.writeToNBT(new NBTTagCompound());
            data.setInteger("Variant", tag.getInteger("variant"));
            horse.readFromNBT(data);
            return horse;
        }
        if ("cat".equals(kind)) {
            // The village's own cat (1.14's cat_* pieces), or nothing with cats off.
            return com.canoestudio.retrofuturevillageandpillage.cat.EntityCat.fromTemplate(world, tag.getInteger("variant"));
        }
        if ("armor_stand".equals(kind)) {
            EntityArmorStand stand = new EntityArmorStand(world);
            NBTTagList armour = tag.getTagList("armor", 8);
            EntityEquipmentSlot[] slots = {EntityEquipmentSlot.FEET, EntityEquipmentSlot.LEGS,
                    EntityEquipmentSlot.CHEST, EntityEquipmentSlot.HEAD};
            for (int i = 0; i < armour.tagCount() && i < slots.length; i++) {
                String id = armour.getStringTagAt(i);
                if (!id.isEmpty()) {
                    Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
                    if (item != null) {
                        stand.setItemStackToSlot(slots[i], new ItemStack(item));
                    }
                }
            }
            return stand;
        }
        return null;
    }
}
