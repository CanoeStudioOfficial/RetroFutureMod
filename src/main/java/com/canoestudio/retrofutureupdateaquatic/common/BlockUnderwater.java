package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLogic;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

public abstract class BlockUnderwater extends Block implements Waterloggable, PseudoWaterBlock {

    public static final Material OCEAN_PLANT = new MaterialLogic(MapColor.WATER) {
        {
            this.setNoPushMobility();
        }
    };

    public static final Material SEA_GRASS = new MaterialLogic(MapColor.WATER) {
        {
            this.setNoPushMobility();
            this.setReplaceable();
        }
    };

    public static final Material BUBBLE_COLUMN = SEA_GRASS;

    private final boolean pseudoWater;

    private final Material dryMaterial;

    protected BlockUnderwater(Material material, MapColor color) {
        this(material, material, color);
    }

    protected BlockUnderwater(Material material, Material dryMaterial, MapColor color) {
        super(PseudoWater.active() ? Material.WATER : material, color);
        this.pseudoWater = PseudoWater.isPseudoWater(this);
        this.dryMaterial = dryMaterial;
    }

    @Override
    public final boolean isPseudoWater() {
        return this.pseudoWater;
    }

    protected boolean canBeDry() {
        return false;
    }

    protected BlockStateContainer container(IProperty<?>... own) {
        return PseudoWater.container(this, this.canBeDry(), own);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return this.container();
    }

    protected IBlockState baseState() {
        return PseudoWater.base(this.blockState.getBaseState());
    }

    // ------------------------------------------------------------------------------------------
    // Water
    // ------------------------------------------------------------------------------------------

    public static boolean fullWater(IBlockAccess world, BlockPos pos) {
        if (Waterlogging.hasWaterSource(world, pos)) {
            return true;
        }
        IBlockState state = world.getBlockState(pos);
        return (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER)
                && state.getValue(BlockLiquid.LEVEL) >= 8;
    }

    public static boolean plainWaterSource(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER)
                && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !this.pseudoWater && this.waterNeed(state) == Need.REQUIRED) {
            RequiredWater.check(world, pos);
        }
    }

    public static void breakLeavingWater(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockUnderwater && ((BlockUnderwater) state.getBlock()).pseudoWater) {
            PseudoWater.breakNaturally(world, pos, state);
            return;
        }
        world.destroyBlock(pos, true);
    }

    public static void removeLeavingWater(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockUnderwater && ((BlockUnderwater) state.getBlock()).pseudoWater) {
            world.setBlockState(pos, PseudoWater.leftBehind(state), 3);
            return;
        }
        world.setBlockToAir(pos);
    }

    public IBlockState placedIn(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.pseudoWater ? PseudoWater.withWater(state, plainWaterSource(world, pos)) : state;
    }

    public static IBlockState dry(IBlockState state) {
        return PseudoWater.withWater(state, false);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ,
                                            int meta, EntityLivingBase placer) {
        IBlockState state = super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer);
        return this.placedIn(state, world, pos);
    }

    // ------------------------------------------------------------------------------------------
    // Without Fluidlogged API: the block is the water
    // ------------------------------------------------------------------------------------------

    @Override
    @SuppressWarnings("deprecation")
    public Material getMaterial(IBlockState state) {
        return this.pseudoWater ? PseudoWater.material(state, this.dryMaterial) : super.getMaterial(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getLightOpacity(IBlockState state) {
        return this.pseudoWater ? PseudoWater.lightOpacity(state) : super.getLightOpacity(state);
    }

    @Override
    public int getLightOpacity(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.pseudoWater ? PseudoWater.lightOpacity(state) : super.getLightOpacity(state, world, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.pseudoWater ? PseudoWater.actualState(state, world, pos) : super.getActualState(state, world, pos);
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return !this.pseudoWater && super.isReplaceable(world, pos);
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        if (this.pseudoWater) {
            return PseudoWater.removedByPlayer(this, state, world, pos, player);
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    @Override
    public void onBlockExploded(World world, BlockPos pos, Explosion explosion) {
        if (this.pseudoWater) {
            PseudoWater.exploded(this, world, pos, explosion);
            return;
        }
        super.onBlockExploded(world, pos, explosion);
    }

    @Override
    @SuppressWarnings("deprecation")
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    // ------------------------------------------------------------------------------------------
    // Shape and drawing: a plant
    // ------------------------------------------------------------------------------------------

    @Override
    @SuppressWarnings("deprecation")
    @Nullable
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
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
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return this.pseudoWater ? BlockRenderLayer.TRANSLUCENT : BlockRenderLayer.CUTOUT;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        return this.pseudoWater ? com.canoestudio.retrofutureupdateaquatic.water.client.ShaderWater.pseudoWaterLayer(layer) : layer == this.getRenderLayer();
    }
}
