package com.canoestudio.retrofutureupdateaquatic.conduit;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;
import com.canoestudio.retrofutureupdateaquatic.common.BlockUnderwater;
import com.canoestudio.retrofutureupdateaquatic.common.PseudoWater;
import com.canoestudio.retrofutureupdateaquatic.common.PseudoWaterBlock;

import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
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

public class BlockConduit extends Block implements Waterloggable, PseudoWaterBlock {

    private static final AxisAlignedBB BOX = new AxisAlignedBB(5 / 16.0, 5 / 16.0, 5 / 16.0, 11 / 16.0, 11 / 16.0, 11 / 16.0);

    private final boolean pseudoWater;

    public BlockConduit() {
        super(PseudoWater.active() ? Material.WATER : Material.GLASS, MapColor.DIAMOND);
        this.pseudoWater = PseudoWater.isPseudoWater(this);
        this.setDefaultState(PseudoWater.withWater(PseudoWater.base(this.blockState.getBaseState()), false));
        // 1.12.2 keeps hardness * 5 as resistance and reports a fifth of it: 3, as 1.14's.
        this.setHardness(3.0F);
        this.setLightLevel(1.0F);
    }

    // ------------------------------------------------------------------------------------------
    // Without Fluidlogged API: water in its own space when waterlogged
    // ------------------------------------------------------------------------------------------

    @Override
    public boolean isPseudoWater() {
        return this.pseudoWater;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return PseudoWater.container(this, true);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return PseudoWater.fromBit(this.getDefaultState(), meta, 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return PseudoWater.waterloggedBit(state, 1);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ,
                                            int meta, EntityLivingBase placer) {
        IBlockState state = super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer);
        return this.pseudoWater ? PseudoWater.withWater(state, BlockUnderwater.plainWaterSource(world, pos)) : state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Material getMaterial(IBlockState state) {
        return this.pseudoWater ? PseudoWater.material(state, Material.GLASS) : super.getMaterial(state);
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

    // ------------------------------------------------------------------------------------------
    // Tile entity
    // ------------------------------------------------------------------------------------------

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityConduit();
    }

    // ------------------------------------------------------------------------------------------
    // Drops
    // ------------------------------------------------------------------------------------------

    @Override
    public Item getItemDropped(IBlockState state, java.util.Random rand, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public boolean canDropFromExplosion(Explosion explosion) {
        return false;
    }

    @Override
    public void onBlockExploded(World world, BlockPos pos, Explosion explosion) {
        if (!world.isRemote) {
            spawnAsEntity(world, pos, new ItemStack(this));
        }
        if (this.pseudoWater) {
            PseudoWater.exploded(this, world, pos, explosion);
            return;
        }
        super.onBlockExploded(world, pos, explosion);
    }

    // ------------------------------------------------------------------------------------------
    // Shape and movement
    // ------------------------------------------------------------------------------------------

    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return BOX;
    }

    @Override
    @SuppressWarnings("deprecation")
    @Nullable
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return BOX;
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

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }
}
