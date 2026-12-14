package com.canoestudio.retrofuturethewildupdate.sculk;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class VeinSpreader {

    public enum Type {
        SAME_POSITION {
            @Override
            BlockPos pos(BlockPos pos, EnumFacing dir, EnumFacing face) {
                return pos;
            }

            @Override
            EnumFacing face(EnumFacing dir, EnumFacing face) {
                return dir;
            }
        },
        SAME_PLANE {
            @Override
            BlockPos pos(BlockPos pos, EnumFacing dir, EnumFacing face) {
                return pos.offset(dir);
            }

            @Override
            EnumFacing face(EnumFacing dir, EnumFacing face) {
                return face;
            }
        },
        WRAP_AROUND {
            @Override
            BlockPos pos(BlockPos pos, EnumFacing dir, EnumFacing face) {
                return pos.offset(dir).offset(face);
            }

            @Override
            EnumFacing face(EnumFacing dir, EnumFacing face) {
                return dir.getOpposite();
            }
        };

        abstract BlockPos pos(BlockPos pos, EnumFacing dir, EnumFacing face);

        abstract EnumFacing face(EnumFacing dir, EnumFacing face);
    }

    public static final Type[] DEFAULT_SPREAD_ORDER = {Type.SAME_POSITION, Type.SAME_PLANE, Type.WRAP_AROUND};

    private final Type[] types;

    public VeinSpreader(Type... types) {
        this.types = types;
    }

    public long spreadAll(World world, BlockPos pos, boolean worldGen) {
        IBlockState source = world.getBlockState(pos);
        boolean other = !BlockSculkVein.isVein(source);
        int mask = other ? 0 : BlockSculkVein.faces(world, pos);
        long placed = 0;
        for (EnumFacing face : EnumFacing.VALUES) {
            if (other || BlockSculkVein.has(mask, face)) {
                for (EnumFacing dir : EnumFacing.VALUES) {
                    if (spreadFromFaceTowardDirection(world, pos, other, mask, face, dir)) {
                        placed++;
                    }
                }
            }
        }
        return placed;
    }

    public boolean spreadFromFaceTowardRandomDirection(World world, BlockPos pos, EnumFacing face, java.util.Random random) {
        IBlockState source = world.getBlockState(pos);
        boolean other = !BlockSculkVein.isVein(source);
        int mask = other ? 0 : BlockSculkVein.faces(world, pos);
        java.util.List<EnumFacing> dirs = new java.util.ArrayList<EnumFacing>(java.util.Arrays.asList(EnumFacing.VALUES));
        java.util.Collections.shuffle(dirs, random);
        for (EnumFacing dir : dirs) {
            if (spreadFromFaceTowardDirection(world, pos, other, mask, face, dir)) {
                return true;
            }
        }
        return false;
    }

    private boolean spreadFromFaceTowardDirection(World world, BlockPos pos, boolean other, int mask, EnumFacing face, EnumFacing dir) {
        if (dir.getAxis() == face.getAxis()) {
            return false;
        }
        if (!other && !(BlockSculkVein.has(mask, face) && !BlockSculkVein.has(mask, dir))) {
            return false;
        }
        for (Type type : this.types) {
            BlockPos to = type.pos(pos, dir, face);
            EnumFacing onto = type.face(dir, face);
            if (canSpreadInto(world, pos, to, onto)) {
                return place(world, to, onto);
            }
        }
        return false;
    }

    private static boolean canSpreadInto(World world, BlockPos source, BlockPos to, EnumFacing face) {
        IBlockState at = world.getBlockState(to);
        return stateCanBeReplaced(world, source, to, face, at) && isValidStateForPlacement(world, at, to, face);
    }

    static boolean isValidStateForPlacement(World world, IBlockState at, BlockPos pos, EnumFacing face) {
        if (BlockSculkVein.isVein(at) && BlockSculkVein.has(BlockSculkVein.faces(world, pos), face)) {
            return false;
        }
        return BlockSculkVein.canAttachTo(world, face, pos.offset(face));
    }

    private static boolean stateCanBeReplaced(World world, BlockPos source, BlockPos to, EnumFacing face, IBlockState at) {
        Block behind = world.getBlockState(to.offset(face)).getBlock();
        if (behind == SculkContent.sculkBlock() || behind == SculkContent.catalystBlock() || behind == Blocks.PISTON_EXTENSION) {
            return false;
        }
        int manhattan = Math.abs(source.getX() - to.getX()) + Math.abs(source.getY() - to.getY()) + Math.abs(source.getZ() - to.getZ());
        if (manhattan == 2) {
            BlockPos edge = source.offset(face.getOpposite());
            if (SculkSpreader.ChargeCursor.sturdy(world, edge, face)) {
                return false;
            }
        }
        Material m = at.getMaterial();
        // Lava, flowing water and every other fluid: never. A water source: the vein takes it and keeps the water
        // (1.19 waterlogs it), only with Fluidlogged API.
        if (m.isLiquid()) {
            return BlockSculkVein.waterSource(world, to);
        }
        if (m == Material.FIRE) {
            return false;
        }
        return m.isReplaceable() || at.getBlock().isAir(at, world, to) || BlockSculkVein.isVein(at);
    }

    private static boolean place(World world, BlockPos pos, EnumFacing face) {
        IBlockState at = world.getBlockState(pos);
        if (!isValidStateForPlacement(world, at, pos, face)) {
            return false;
        }
        int mask = BlockSculkVein.isVein(at) ? BlockSculkVein.faces(world, pos) : 0;
        return BlockSculkVein.set(world, pos, mask | BlockSculkVein.bit(face), 2);
    }
}
