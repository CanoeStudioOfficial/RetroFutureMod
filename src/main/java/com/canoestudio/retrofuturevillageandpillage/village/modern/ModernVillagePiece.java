package com.canoestudio.retrofuturevillageandpillage.village.modern;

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

public class ModernVillagePiece extends StructureComponent
        implements com.canoestudio.retrofuturecore.structure.TerrainAdaptation.AdaptingPiece {

    private static final int MAX_FOUNDATION = 24;

    private String poolName;
    private int elementIndex;
    private BlockPos pos;
    private int groundLevelDelta;
    private Rotation rotation;
    private boolean modern;

    String poolName() {
        return this.poolName;
    }

    public ModernVillagePiece() {
    }

    ModernVillagePiece(ModernPools.Element element, BlockPos pos, int groundLevelDelta, Rotation rotation,
                       StructureBoundingBox box, boolean modern) {
        super(0);
        this.modern = modern;
        this.poolName = element.pool.name;
        this.elementIndex = element.index;
        this.pos = pos;
        this.groundLevelDelta = groundLevelDelta;
        this.rotation = rotation;
        this.boundingBox = box;
    }

    ModernPools.Element element() {
        ModernPools.Pool pool = ModernPools.get(this.poolName);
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

    @Override
    public boolean rigid() {
        return element().projection == ModernPools.Projection.RIGID;
    }

    @Override
    public int[] junctions() {
        return new int[0];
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
        if (this.modern) {
            tag.setBoolean("Modern", true);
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
        this.modern = tag.getBoolean("Modern");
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
        ModernTemplate template = element.template(this.modern);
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
            BlockPos ruleAt = this.modern && !rigid ? new BlockPos(x, this.pos.getY() + rel.getY(), z) : at;
            if (!ModernPools.keeps(element, ruleAt, this.modern)) {
                continue;
            }
            state = ModernPools.process(element.processors, entry, state, world, ruleAt, this.modern);
            if (state == null) {
                continue;
            }
            state = state.withRotation(this.rotation);
            if (state.getBlock() instanceof net.minecraft.block.BlockTorch || state.getBlock() == Blocks.GRASS_PATH) {
                // A path too: 1.12.2's onBlockAdded turns a path with a solid block above into dirt, with a block
                // update that turns the next one, and so on. A street under a well took the well's whole path ring
                // with it. 1.14 and later check a path only when a neighbor changes in the world, not in worldgen.
                setWithoutSupportCheck(world, at, state);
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
            for (BlockPos at : water) {
                holdWater(world, at, own, area);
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

    private static final ThreadLocal<List<StructureBoundingBox>> RIGID_BOXES = new ThreadLocal<List<StructureBoundingBox>>();

    static List<StructureBoundingBox> rigidBoxes(List<StructureComponent> components) {
        List<StructureBoundingBox> boxes = new ArrayList<StructureBoundingBox>();
        for (StructureComponent c : components) {
            if (c instanceof ModernVillagePiece && ((ModernVillagePiece) c).rigid()) {
                boxes.add(c.getBoundingBox());
            }
        }
        return boxes;
    }

    static void placing(List<StructureBoundingBox> boxes, Runnable place) {
        List<StructureBoundingBox> outer = RIGID_BOXES.get();
        RIGID_BOXES.set(boxes);
        try {
            place.run();
        } finally {
            RIGID_BOXES.set(outer);
        }
    }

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

    static int surface(World world, int x, int z) {
        return surface(world, x, z, java.util.Collections.<StructureBoundingBox>emptyList());
    }

    private static int surface(World world, int x, int z, List<StructureBoundingBox> skip) {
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

    private static void setWithoutSupportCheck(World world, BlockPos at, IBlockState state) {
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
        IBlockState existing = world.getBlockState(at);
        // Water is left alone: emptying a cell beside a lake lets the lake in.
        if (existing.getMaterial() != Material.AIR && !existing.getMaterial().isLiquid()) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
        }
    }

    private static void clearPlantsAbove(World world, BlockPos at) {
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
     * hill. Here the ground under it is filled as under a house, and a cell beside it that the piece does not own and
     * that water would flow into (air, a crop, a plant) gets the foundation's filler. The piece's own cells are never
     * touched, so a pool left open by its template stays as it was; water over water or a lake needs nothing.
     *
     * <p>The water's cells and the piece's cells are known in every chunk the piece crosses, so a neighbor cell in
     * this chunk is held even when the water itself is in the chunk next door.
     */
    private static void holdWater(World world, BlockPos water, Set<Long> own, StructureBoundingBox area) {
        BlockPos below = water.down();
        if (area.isVecInside(water) && area.isVecInside(below) && !own.contains(below.toLong())
                && !holdsWater(world.getBlockState(below))) {
            fillBelow(world, water);
        }
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            BlockPos next = water.offset(side);
            if (area.isVecInside(next) && !own.contains(next.toLong()) && !holdsWater(world.getBlockState(next))) {
                world.setBlockState(next, filler(world, next), 2);
            }
        }
    }

    /** Whether water beside this stays put: other water, or a block 1.12.2's water cannot flow into. */
    private static boolean holdsWater(IBlockState state) {
        Material m = state.getMaterial();
        return m.isLiquid() || m.blocksMovement();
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
