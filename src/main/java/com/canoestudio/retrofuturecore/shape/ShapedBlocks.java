package com.canoestudio.retrofuturecore.shape;

import net.minecraft.block.Block;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

public final class ShapedBlocks {

    private static final AxisAlignedBB NOTHING = new AxisAlignedBB(0, 0, 0, 0, 0, 0);

    private ShapedBlocks() {
    }

    static IBlockState actual(IBlockState state, @Nullable IBlockAccess world, BlockPos pos) {
        return world == null ? state : state.getActualState(world, pos);
    }

    public static Shape shape(ShapedBlock block, IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState a = actual(state, world, pos);
        return orEmpty(block.getShape(a, world, pos));
    }

    public static Shape collisionShape(ShapedBlock block, IBlockState state, IBlockAccess world, BlockPos pos, @Nullable Entity entity) {
        IBlockState a = actual(state, world, pos);
        return orEmpty(block.getCollisionShape(a, world, pos, entity));
    }

    public static void addCollisionBoxes(ShapedBlock block, IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                         List<AxisAlignedBB> out, @Nullable Entity entity, boolean isActualState) {
        IBlockState a = isActualState ? state : actual(state, world, pos);
        orEmpty(block.getCollisionShape(a, world, pos, entity)).addBoxes(pos, area, out);
    }

    @Nullable
    public static AxisAlignedBB collisionBounds(ShapedBlock block, IBlockState state, IBlockAccess world, BlockPos pos) {
        return collisionShape(block, state, world, pos, null).bounds();
    }

    public static AxisAlignedBB bounds(ShapedBlock block, IBlockState state, IBlockAccess world, BlockPos pos) {
        AxisAlignedBB b = shape(block, state, world, pos).bounds();
        return b == null ? NOTHING : b;
    }

    public static AxisAlignedBB selectedBounds(ShapedBlock block, IBlockState state, World world, BlockPos pos) {
        return bounds(block, state, world, pos).offset(pos);
    }

    @Nullable
    public static RayTraceResult rayTrace(ShapedBlock block, IBlockState state, World world, BlockPos pos, Vec3d start, Vec3d end) {
        IBlockState a = actual(state, world, pos);
        Shape shape = ShapeHooks.projectileTrace() ? block.getCollisionShape(a, world, pos, ShapeHooks.projectile())
                : block.getRaytraceShape(a, world, pos);
        return orEmpty(shape).clip(start, end, pos);
    }

    public static BlockFaceShape faceShape(ShapedBlock block, IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return collisionShape(block, state, world, pos, null).faceShape(face);
    }

    @Nullable
    public static Shape outlineAt(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Block b = state.getBlock();
        return b instanceof ShapedBlock ? shape((ShapedBlock) b, state, world, pos) : null;
    }

    private static Shape orEmpty(@Nullable Shape s) {
        return s == null ? Shapes.empty() : s;
    }
}
