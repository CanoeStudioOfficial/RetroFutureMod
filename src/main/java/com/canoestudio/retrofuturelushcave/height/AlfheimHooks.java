package com.canoestudio.retrofuturelushcave.height;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import javax.annotation.Nullable;

public final class AlfheimHooks {

    private static final boolean WIDE = HeightContent.allowed();

    private AlfheimHooks() {
    }

    public static boolean wide() {
        return WIDE;
    }

    public static long encode(BlockPos pos) {
        return AlfheimKey.encode(pos.getX(), pos.getY(), pos.getZ(), WIDE);
    }

    public static BlockPos.MutableBlockPos decode(BlockPos.MutableBlockPos pos, long key) {
        return pos.setPos(AlfheimKey.x(key, WIDE), AlfheimKey.y(key, WIDE), AlfheimKey.z(key, WIDE));
    }

    public static int yShift() {
        return AlfheimKey.yShift(WIDE);
    }

    public static int xShift() {
        return AlfheimKey.xShift(WIDE);
    }

    public static long chunkMask() {
        return AlfheimKey.chunkMask(WIDE);
    }

    public static boolean outside(long key, World world) {
        return AlfheimKey.outside(key, WIDE, Heights.minY(world), Heights.maxY(world));
    }

    @Nullable
    public static Chunk inWorld(@Nullable Chunk chunk, World world, BlockPos pos) {
        return chunk != null && Heights.inside(world, pos.getY()) ? chunk : null;
    }

    public static int flagMask(int sectionY, World world) {
        return AlfheimKey.flagMask(sectionY, Heights.isExtended(world), Heights.minSection(world));
    }

    public static int flagBottom(int bit, World world) {
        return AlfheimKey.flagBottom(bit, Heights.isExtended(world), Heights.minY(world));
    }

    public static int flagTop(int bit, World world) {
        return AlfheimKey.flagTop(bit, Heights.isExtended(world), Heights.minY(world));
    }
}
