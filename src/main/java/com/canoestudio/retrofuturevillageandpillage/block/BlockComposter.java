package com.canoestudio.retrofuturevillageandpillage.block;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A composter: a bin you can stand in, rather than a solid block.
 *
 * <h2>Why this is its own class</h2>
 * Every other workstation collides as either a full cube or one box. A composter is neither - it is
 * open at the top, so its collision is four walls and a floor with a hole in the middle. One
 * bounding box cannot describe that, and {@code getBoundingBox} only returns one.
 *
 * <p>1.14 expresses it as a subtraction: the whole cube minus an inner box from
 * {@code (2, 2, 2)} to {@code (14, 16, 14)}. 1.12.2 has no shape algebra, so the same result is
 * built the other way round, by listing the five pieces that are left.
 *
 * <p>The outline drawn when you look at it stays a full cube, which is what 1.14 does too and what
 * makes the block feel solid to aim at even though you can step inside it.
 */
public class BlockComposter extends BlockWorkstation {

    /** Wall thickness and floor height, in sixteenths, matching 1.14's inner box. */
    private static final double THICKNESS = 2.0D / 16.0D;

    private static final AxisAlignedBB NORTH_WALL = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, THICKNESS);
    private static final AxisAlignedBB SOUTH_WALL = new AxisAlignedBB(0.0D, 0.0D, 1.0D - THICKNESS, 1.0D, 1.0D, 1.0D);
    private static final AxisAlignedBB WEST_WALL = new AxisAlignedBB(0.0D, 0.0D, 0.0D, THICKNESS, 1.0D, 1.0D);
    private static final AxisAlignedBB EAST_WALL = new AxisAlignedBB(1.0D - THICKNESS, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);

    /**
     * How full the composter is. Levels 1 to 7 are compost piling up; 8 means it has finished and is
     * holding bone meal, which is what makes the ready state visible before you take it.
     */
    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 8);

    /** The level at which composting is done and bone meal can be collected. */
    public static final int READY = 8;

    /** 1.14's full bin: takes nothing more, and turns {@link #READY} after {@link #FINISH_TICKS}. */
    public static final int FULL = 7;

    /** 1.14's 20 ticks from full to ready. */
    private static final int FINISH_TICKS = 20;

    /** The block event that carries 1.14's level event 1500 (fill particles) to clients. */
    private static final int EVENT_FILL = 1;

    public BlockComposter(Material material, SoundType sound, float hardness) {
        super(material, sound, hardness, true);
        setLightOpacity(0);
        setDefaultState(this.blockState.getBaseState().withProperty(LEVEL, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, LEVEL);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(LEVEL, Math.min(meta, READY));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(LEVEL);
    }

    /**
     * Feed it, or empty it - 1.14's {@code ComposterBlock.use}.
     *
     * <p>A compostable goes in while the level is below 7; at 7 the bin is full and takes nothing (the click still
     * counts, so nothing is placed) until it finishes, a second later. A finished composter gives up its bone meal
     * whatever is held.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        int level = state.getValue(LEVEL);
        ItemStack held = player.getHeldItem(hand);

        if (level < READY && Compostables.chanceFor(held) > 0.0F) {
            if (level < FULL && !world.isRemote) {
                boolean grew = insert(world, pos, state, held);
                fillEffects(world, pos, grew);
                if (!player.capabilities.isCreativeMode) {
                    held.shrink(1);
                }
            }
            return true;
        }
        if (level == READY) {
            harvest(world, pos, state);
            return true;
        }
        return false;
    }

    /**
     * Takes the bone meal and empties the bin: 1.14's item, popped from a random spot in the top of the block, and
     * its empty sound.
     */
    private void harvest(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            EntityItem item = new EntityItem(world,
                    pos.getX() + world.rand.nextFloat() * 0.7F + 0.15F,
                    pos.getY() + world.rand.nextFloat() * 0.7F + 0.060000002F + 0.6D,
                    pos.getZ() + world.rand.nextFloat() * 0.7F + 0.15F, new ItemStack(Items.DYE, 1, 15));
            item.setDefaultPickupDelay();
            world.spawnEntity(item);
            world.setBlockState(pos, state.withProperty(LEVEL, 0), 3);
        }

        world.playSound(null, pos, ModSounds.composterEmpty, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    /**
     * 1.14's {@code addItem}: one item in, which raises the level if the bin is empty or the item's chance comes up.
     * Reaching 7 fills it, and it finishes a second later ({@link #updateTick}).
     *
     * @return true if the level rose
     */
    private static boolean insert(World world, BlockPos pos, IBlockState state, ItemStack stack) {
        int level = state.getValue(LEVEL);
        float chance = Compostables.chanceFor(stack);
        if ((level != 0 || chance <= 0.0F) && !(world.rand.nextDouble() < chance)) {
            return false;
        }
        int next = level + 1;
        world.setBlockState(pos, state.withProperty(LEVEL, next), 3);
        if (next == FULL) {
            world.scheduleUpdate(pos, state.getBlock(), FINISH_TICKS);
        }
        return true;
    }

    /** 1.14's {@code tick}: a full composter finishes, with its ready sound. */
    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, java.util.Random rand) {
        if (state.getValue(LEVEL) == FULL) {
            world.setBlockState(pos, state.withProperty(LEVEL, READY), 3);
            world.playSound(null, pos, ModSounds.composterReady, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
    }

    /** 1.14's {@code onPlace}: a full composter placed (or moved) still finishes. */
    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (state.getValue(LEVEL) == FULL) {
            world.scheduleUpdate(pos, this, FINISH_TICKS);
        }
    }

    /**
     * 1.14's level event 1500: the fill sound - the success one when the level rose - and, on every client nearby,
     * {@link com.canoestudio.retrofuturevillageandpillage.client.ComposterParticles}' glints, sent as a block event.
     */
    public static void fillEffects(World world, BlockPos pos, boolean success) {
        world.playSound(null, pos, success ? ModSounds.composterFillSuccess : ModSounds.composterFill,
                SoundCategory.BLOCKS, 1.0F, 1.0F);
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockComposter) {
            world.addBlockEvent(pos, state.getBlock(), EVENT_FILL, success ? 1 : 0);
        }
    }

    @Override
    public boolean eventReceived(IBlockState state, World world, BlockPos pos, int id, int param) {
        if (id != EVENT_FILL) {
            return super.eventReceived(state, world, pos, id, param);
        }
        if (world.isRemote) {
            com.canoestudio.retrofuturevillageandpillage.client.ComposterParticles.fill(world, pos, floorHeight(state));
        }
        return true;
    }

    /**
     * Empties a full composter without dropping anything, for when a hopper takes the bone meal.
     */
    public static void empty(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) == READY) {
            world.setBlockState(pos, state.withProperty(LEVEL, 0), 3);
        }
    }

    /**
     * Composts one item pushed in by a hopper or a dropper: 1.14's {@code InputContainer}, effects and all.
     *
     * <p>Shares the chance roll with the right-click path, so a hopper is neither faster nor slower
     * than doing it by hand - only tidier.
     */
    public static void compostFromHopper(World world, BlockPos pos, ItemStack stack) {
        compostOne(world, pos, stack, true);
    }

    /**
     * Composts one of this item without using it up - the caller does that, since a hopper and a
     * villager hold their items differently. Nothing goes in once the bin is full (level 7).
     *
     * @param effects whether to play the fill sound and particles now; a villager composting a handful plays them
     *                once ({@link #fillEffects})
     * @return true if the level rose
     */
    public static boolean compostOne(World world, BlockPos pos, ItemStack stack, boolean effects) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockComposter) || state.getValue(LEVEL) >= FULL
                || Compostables.chanceFor(stack) <= 0.0F) {
            return false;
        }
        boolean grew = insert(world, pos, state, stack);
        if (effects) {
            fillEffects(world, pos, grew);
        }
        return grew;
    }

    /** @return true if the composter here takes no more: full (finishing) or ready */
    public static boolean isFull(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) >= FULL;
    }

    /** @return true if the block here is a composter with bone meal ready */
    public static boolean isReady(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) == READY;
    }

    /** Empties a finished composter, the bone meal landing on top as when a player takes it. */
    public static void takeBoneMeal(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockComposter && state.getValue(LEVEL) == READY) {
            ((BlockComposter) state.getBlock()).harvest(world, pos, state);
        }
    }

    // A tile entity purely so hoppers have an IInventory to talk to - see TileEntityComposter.
    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityComposter();
    }

    /**
     * @return how strongly a comparator reads it, which is simply how full it is.
     */
    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return state.getValue(LEVEL);
    }

    /**
     * Adds each solid piece separately, which is what lets an entity occupy the middle.
     *
     * <p>The default implementation offers a single box and would seal the block. Listing the pieces
     * means the hollow is genuinely empty as far as collision is concerned.
     *
     * <h2>The floor rises with the compost</h2>
     * As in the game, the inside floor sits at 2/16 when empty and climbs 2/16 with each level, so a
     * nearly full composter is barely a dip and a finished one is solid.
     *
     * <h2>Except for villagers</h2>
     * Villagers treat it as solid. Their pathfinding counts the rim of a composter as somewhere to
     * walk, a farmer goes to its composter every few seconds during work hours, and one that stepped
     * on the rim dropped into the hole and could not find a way out again.
     */
    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> collidingBoxes, @Nullable Entity entity,
                                      boolean isActualState) {
        double floor = floorHeight(state);

        if (entity instanceof net.minecraft.entity.passive.EntityVillager || floor >= 1.0D) {
            addCollisionBoxToList(pos, entityBox, collidingBoxes, FULL_BLOCK_AABB);
            return;
        }

        addCollisionBoxToList(pos, entityBox, collidingBoxes,
                new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, floor, 1.0D));
        addCollisionBoxToList(pos, entityBox, collidingBoxes, NORTH_WALL);
        addCollisionBoxToList(pos, entityBox, collidingBoxes, SOUTH_WALL);
        addCollisionBoxToList(pos, entityBox, collidingBoxes, WEST_WALL);
        addCollisionBoxToList(pos, entityBox, collidingBoxes, EAST_WALL);
    }

    /** The game's inside floor: 2/16 when empty, then 1 + 2 per level, in sixteenths, up to full. */
    private static double floorHeight(IBlockState state) {
        int level = state.getValue(LEVEL);
        return Math.min(16, Math.max(2, 1 + level * 2)) / 16.0D;
    }

    /** The aiming outline stays a full cube, as it is in 1.14. */
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    /**
     * The sides are solid enough to support a torch, but the top is not - it is open.
     */
    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return face == EnumFacing.UP ? BlockFaceShape.UNDEFINED : BlockFaceShape.SOLID;
    }
}
