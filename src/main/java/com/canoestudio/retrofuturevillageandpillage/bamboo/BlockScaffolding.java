package com.canoestudio.retrofuturevillageandpillage.bamboo;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Random;

public class BlockScaffolding extends Block implements Waterloggable {

    public static final PropertyInteger DISTANCE = PropertyInteger.create("distance", 0, 7);
    public static final PropertyBool BOTTOM = PropertyBool.create("bottom");

    public static final int MAX_DISTANCE = 7;

    private static final double EPSILON = 1.0E-5F;

    private static final AxisAlignedBB[] STABLE = {
            box(0, 14, 0, 16, 16, 16),
            box(0, 0, 0, 2, 16, 2),
            box(14, 0, 0, 16, 16, 2),
            box(0, 0, 14, 2, 16, 16),
            box(14, 0, 14, 16, 16, 16),
    };

    private static final AxisAlignedBB BOTTOM_FRAME = box(0, 0, 0, 16, 2, 16);

    private static final double CLIMB_SPEED = 0.2D;

    private static final double SNEAK_DESCENT = -0.15D / 0.98D + 0.08D;

    @Nullable
    private static final Field IS_JUMPING = jumpingField();

    static final Material MATERIAL = new Material(MapColor.SAND) {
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

        @Override
        public boolean getCanBurn() {
            return true;
        }
    };

    public BlockScaffolding() {
        super(MATERIAL);
        setHardness(0.0F);
        setLightOpacity(0);
        setDefaultState(blockState.getBaseState().withProperty(DISTANCE, MAX_DISTANCE).withProperty(BOTTOM, false));
    }

    private static AxisAlignedBB box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new AxisAlignedBB(x1 / 16D, y1 / 16D, z1 / 16D, x2 / 16D, y2 / 16D, z2 / 16D);
    }

    @Nullable
    private static Field jumpingField() {
        try {
            return ObfuscationReflectionHelper.findField(EntityLivingBase.class, "field_70703_bu");
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean isJumping(EntityLivingBase entity) {
        if (IS_JUMPING == null) {
            return false;
        }
        try {
            return IS_JUMPING.getBoolean(entity);
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    // ---- support ----------------------------------------------------------------------------

    public static int getDistance(IBlockAccess world, BlockPos pos) {
        BlockPos belowPos = pos.down();
        IBlockState below = world.getBlockState(belowPos);
        int distance = MAX_DISTANCE;

        if (below.getBlock() == BambooContent.scaffolding) {
            distance = below.getValue(DISTANCE);
        } else if (below.isSideSolid(world, belowPos, EnumFacing.UP)
                || below.getBlockFaceShape(world, belowPos, EnumFacing.UP) == BlockFaceShape.SOLID) {
            return 0;
        }

        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            IBlockState side = world.getBlockState(pos.offset(facing));
            if (side.getBlock() == BambooContent.scaffolding) {
                distance = Math.min(distance, side.getValue(DISTANCE) + 1);
                if (distance == 1) {
                    break;
                }
            }
        }

        return distance;
    }

    private boolean isBottom(IBlockAccess world, BlockPos pos, int distance) {
        return distance > 0 && world.getBlockState(pos.down()).getBlock() != this;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && getDistance(world, pos) < MAX_DISTANCE;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY,
                                            float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        int distance = getDistance(world, pos);
        return getDefaultState().withProperty(DISTANCE, distance).withProperty(BOTTOM, isBottom(world, pos, distance));
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (!world.isRemote) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        int distance = getDistance(world, pos);
        IBlockState updated = state.withProperty(DISTANCE, distance).withProperty(BOTTOM, isBottom(world, pos, distance));

        if (distance == MAX_DISTANCE) {
            if (state.getValue(DISTANCE) == MAX_DISTANCE) {
                world.spawnEntity(new EntityFallingBlock(world, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, updated));
            } else {
                world.destroyBlock(pos, true);
            }
        } else if (state != updated) {
            world.setBlockState(pos, updated, 3);
        }
    }

    // ---- moving through it ------------------------------------------------------------------

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> collidingBoxes, @Nullable Entity entity,
                                      boolean isActualState) {
        if (entity == null) {
            return;
        }
        double feet = entity.getEntityBoundingBox().minY;

        if (feet > pos.getY() + 1 - EPSILON && !entity.isSneaking()) {
            for (AxisAlignedBB box : STABLE) {
                addCollisionBoxToList(pos, entityBox, collidingBoxes, box);
            }
        } else if (state.getValue(DISTANCE) != 0 && state.getValue(BOTTOM) && feet > pos.getY() - EPSILON) {
            addCollisionBoxToList(pos, entityBox, collidingBoxes, BOTTOM_FRAME);
        }
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    @Override
    public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        return !entity.isSneaking();
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!(entity instanceof EntityLivingBase)) {
            return;
        }
        EntityLivingBase living = (EntityLivingBase) entity;
        BlockPos feet = new BlockPos(MathHelper.floor(entity.posX), MathHelper.floor(entity.getEntityBoundingBox().minY),
                MathHelper.floor(entity.posZ));
        if (!feet.equals(pos)) {
            return;
        }

        if (living.isSneaking()) {
            living.fallDistance = 0.0F;
            if (living.motionY < SNEAK_DESCENT) {
                living.motionY = SNEAK_DESCENT;
            }
        } else if (isJumping(living) && living.motionY < CLIMB_SPEED) {
            living.motionY = CLIMB_SPEED;
        }
    }

    // ---- everything else --------------------------------------------------------------------

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return false;
    }

    @Override
    public SoundType getSoundType(IBlockState state, World world, BlockPos pos, @Nullable Entity entity) {
        return BambooContent.scaffoldingSound != null ? BambooContent.scaffoldingSound : SoundType.WOOD;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isTopSolid(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return true;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, DISTANCE, BOTTOM);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(DISTANCE, meta & 7).withProperty(BOTTOM, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(DISTANCE) | (state.getValue(BOTTOM) ? 8 : 0);
    }
}
