package com.canoestudio.retrofuturecore.shared;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

public class BlockSeaPickle extends Block implements Waterloggable, IGrowable {

    public static final PropertyInteger PICKLES = PropertyInteger.create("pickles", 1, 4);

    public static final PropertyBool WATERLOGGED = PropertyBool.create("waterlogged");

    static final ResourceLocation[] CORAL_BLOCKS = {
            new ResourceLocation("retrofutureupdateaquatic", "tube_coral_block"),
            new ResourceLocation("retrofutureupdateaquatic", "brain_coral_block"),
            new ResourceLocation("retrofutureupdateaquatic", "bubble_coral_block"),
            new ResourceLocation("retrofutureupdateaquatic", "fire_coral_block"),
            new ResourceLocation("retrofutureupdateaquatic", "horn_coral_block"),
    };

    static final Material MATERIAL = new Material(MapColor.GREEN) {
        {
            this.setNoPushMobility();
        }

        @Override
        public boolean isSolid() {
            return false;
        }

        @Override
        public boolean blocksLight() {
            return false;
        }

        @Override
        public boolean isOpaque() {
            return false;
        }
    };

    private static final AxisAlignedBB[] SHAPES = {
            new AxisAlignedBB(6 / 16.0, 0, 6 / 16.0, 10 / 16.0, 6 / 16.0, 10 / 16.0),
            new AxisAlignedBB(3 / 16.0, 0, 3 / 16.0, 13 / 16.0, 6 / 16.0, 13 / 16.0),
            new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 6 / 16.0, 14 / 16.0),
            new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 7 / 16.0, 14 / 16.0),
    };

    public BlockSeaPickle() {
        super(MATERIAL, MapColor.GREEN);
        this.setHardness(0.0F);
        this.setSoundType(SoundType.SLIME);
        this.setDefaultState(this.blockState.getBaseState().withProperty(PICKLES, 1).withProperty(WATERLOGGED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, new IProperty[] {PICKLES, WATERLOGGED});
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(PICKLES, (meta & 3) + 1).withProperty(WATERLOGGED, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(PICKLES) - 1) | (state.getValue(WATERLOGGED) ? 4 : 0);
    }

    // ------------------------------------------------------------------------------------------
    // Water
    // ------------------------------------------------------------------------------------------

    static boolean isWet(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(WATERLOGGED) || Waterlogging.hasWater(world, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY,
                                            float hitZ, int meta, EntityLivingBase placer) {
        if (!Waterlogging.isAvailable()) {
            boolean wet = world.getBlockState(pos).getMaterial() == Material.WATER || waterNextTo(world, pos);
            return this.getDefaultState().withProperty(WATERLOGGED, wet);
        }
        return this.getDefaultState();
    }

    static boolean waterNextTo(IBlockAccess world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.values()) {
            if (side != EnumFacing.DOWN && world.getBlockState(pos.offset(side)).getMaterial() == Material.WATER) {
                return true;
            }
        }
        return false;
    }

    private static void followWaterNextTo(World world, BlockPos pos, IBlockState state, boolean keepWet) {
        if (world.isRemote) {
            return;
        }
        boolean wet = waterNextTo(world, pos) || (keepWet && state.getValue(WATERLOGGED));
        if (wet != state.getValue(WATERLOGGED)) {
            world.setBlockState(pos, state.withProperty(WATERLOGGED, wet), 2);
        }
    }

    static IBlockState moveStoredWater(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote || !state.getValue(WATERLOGGED) || !Waterlogging.isAvailable()) {
            // Without Fluidlogged API the flag is the pickle's only water: it stays.
            return state;
        }
        IBlockState dry = state.withProperty(WATERLOGGED, false);
        world.setBlockState(pos, dry, 2);
        Waterlogging.setWater(world, pos, true, 3);
        world.checkLight(pos);
        return dry;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        // Placed while chunks generate, its light check is skipped (area not loaded); it glows once it has water.
        com.canoestudio.retrofuturecore.light.LateLight.laterIfSkipped(world, pos);
        if (!Waterlogging.isAvailable()) {
            followWaterNextTo(world, pos, state, true);
            return;
        }
        moveStoredWater(world, pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos from) {
        if (world.isRemote) {
            return;
        }
        if (!canStayOn(world, pos.down())) {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
            return;
        }
        if (!Waterlogging.isAvailable()) {
            followWaterNextTo(world, pos, state, false);
            return;
        }
        moveStoredWater(world, pos, state);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        moveStoredWater(world, pos, state);
    }

    @Override
    public void onWaterChanged(World world, BlockPos pos, IBlockState state, boolean hasWater) {
        world.checkLight(pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(WATERLOGGED, isWet(state, world, pos));
    }

    // ------------------------------------------------------------------------------------------
    // Placing and adding
    // ------------------------------------------------------------------------------------------

    @SuppressWarnings("deprecation")
    static boolean canStayOn(World world, BlockPos below) {
        IBlockState state = world.getBlockState(below);
        return state.getCollisionBoundingBox(world, below) != NULL_AABB;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && canStayOn(world, pos.down());
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.isEmpty() || held.getItem() != Item.getItemFromBlock(this) || state.getValue(PICKLES) >= 4) {
            return false;
        }
        if (!world.isRemote) {
            IBlockState now = moveStoredWater(world, pos, state);
            world.setBlockState(pos, now.withProperty(PICKLES, now.getValue(PICKLES) + 1), 3);
            world.checkLight(pos);
            SoundType sound = this.getSoundType(state, world, pos, player);
            world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                    (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------
    // Light, shape, drops
    // ------------------------------------------------------------------------------------------

    static int light(int pickles) {
        return 3 + 3 * pickles;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getLightValue(IBlockState state) {
        return state.getValue(WATERLOGGED) ? light(state.getValue(PICKLES)) : 0;
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (world instanceof net.minecraft.world.World && !((net.minecraft.world.World) world).isBlockLoaded(pos)) {
            // A chunk still being generated (a lighting engine asking while it lights it): reading the world here would
            // generate that chunk again, and again, until the stack overflows.
            return getLightValue(state);
        }
        IBlockState here = world.getBlockState(pos);
        if (here.getBlock() != this) {
            return getLightValue(state);
        }
        return isWet(here, world, pos) ? light(here.getValue(PICKLES)) : 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPES[state.getValue(PICKLES) - 1];
    }

    @Nullable
    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public int quantityDropped(IBlockState state, int fortune, Random random) {
        return state.getValue(PICKLES);
    }

    // ------------------------------------------------------------------------------------------
    // Bone meal, from current Java's SeaPickleBlock
    // ------------------------------------------------------------------------------------------

    static boolean isCoralBlock(IBlockState state) {
        ResourceLocation name = state.getBlock().getRegistryName();
        if (name == null) {
            return false;
        }
        for (ResourceLocation coral : CORAL_BLOCKS) {
            if (coral.equals(name)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return isWet(state, world, pos) && isCoralBlock(world.getBlockState(pos.down()));
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random rand, BlockPos pos, IBlockState state) {
        int width = 1;
        int offset = 0;
        int x0 = pos.getX() - 2;
        int step = 0;
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < width; dz++) {
                int top = 2 + pos.getY() - 1;
                for (int y = top - 2; y < top; y++) {
                    BlockPos at = new BlockPos(x0 + dx, y, pos.getZ() - offset + dz);
                    if (rand.nextInt(6) == 0 && isWaterBlock(world.getBlockState(at))
                            && isCoralBlock(world.getBlockState(at.down()))) {
                        IBlockState more = this.getDefaultState().withProperty(PICKLES, rand.nextInt(4) + 1);
                        if (Waterlogging.isAvailable()) {
                            Waterlogging.placeWithWater(world, at, more, 3);
                        } else {
                            // It replaces a water block, so it is in water.
                            world.setBlockState(at, more.withProperty(WATERLOGGED, true), 3);
                        }
                    }
                }
            }
            if (step < 2) {
                width += 2;
                offset++;
            } else {
                width -= 2;
                offset--;
            }
            step++;
        }
        IBlockState now = moveStoredWater(world, pos, world.getBlockState(pos));
        if (now.getBlock() == this) {
            world.setBlockState(pos, now.withProperty(PICKLES, 4), 2);
            world.checkLight(pos);
        }
    }

    static boolean isWaterBlock(IBlockState state) {
        return state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER;
    }
}
