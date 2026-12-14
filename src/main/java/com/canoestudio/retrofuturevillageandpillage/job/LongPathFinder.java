package com.canoestudio.retrofuturevillageandpillage.job;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.NodeProcessor;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathHeap;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.ChunkCache;

import javax.annotation.Nullable;

public final class LongPathFinder {

    private static final int NODES_PER_BLOCK = 16;

    private static final int ACCURACY = 1;

    private static final int VANILLA_NODES = 200;

    private LongPathFinder() {
    }

    @Nullable
    public static Path find(EntityLiving entity, BlockPos target, float range) {
        if (!canNavigate(entity)) {
            return null;
        }

        NodeProcessor processor = entity.getNavigator().getNodeProcessor();
        if (processor == null) {
            return null;
        }

        BlockPos origin = new BlockPos(entity);
        int margin = (int) (range + 8.0F);
        ChunkCache region = new ChunkCache(entity.world,
                origin.add(-margin, -margin, -margin), origin.add(margin, margin, margin), 0);

        int budget = Math.max(VANILLA_NODES, MathHelper.floor(range * NODES_PER_BLOCK));

        entity.world.profiler.startSection("retrofuturevillageandpillage_pathfind");
        try {
            processor.init(region, entity);
            PathPoint start = processor.getStart();
            PathPoint end = processor.getPathPointToCoords(
                    target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
            return search(entity, processor, start, end, range, budget);
        } finally {
            processor.postProcess();
            entity.world.profiler.endSection();
        }
    }

    private static boolean canNavigate(EntityLiving entity) {
        return entity.onGround || entity.isRiding() || entity.isInWater() || entity.isInLava();
    }

    @Nullable
    private static Path search(EntityLiving entity, NodeProcessor processor, PathPoint from, PathPoint to, float maxDistance,
                               int budget) {
        PathHeap open = new PathHeap();
        PathPoint[] options = new PathPoint[32];

        from.totalPathDistance = 0.0F;
        from.distanceToNext = from.distanceTo(to);
        from.distanceToTarget = from.distanceToNext;
        open.addPoint(from);

        // 1.14's FlaggedPathPoint keeps the node it has seen nearest the target, by straight distance.
        PathPoint closest = from;
        float closestDistance = from.distanceTo(to);
        int visited = 0;

        while (!open.isPathEmpty()) {
            if (++visited >= budget) {
                break;
            }

            PathPoint current = open.dequeue();
            current.visited = true;

            if (current.distanceManhattan(to) <= ACCURACY) {
                closest = current;
                break;
            }

            if (current.distanceTo(from) >= maxDistance) {
                continue;
            }

            // No target filter: 1.12's processor drops options further than this from the target,
            // which 1.14's does not. The range is applied below, from the start, as 1.14 does.
            int count = fitting(entity, options, processor.findPathOptions(options, current, to, Float.MAX_VALUE));

            for (int i = 0; i < count; i++) {
                PathPoint next = options[i];
                float step = current.distanceTo(next);
                next.distanceFromOrigin = current.distanceFromOrigin + step;
                float total = current.totalPathDistance + step + next.costMalus;

                if (next.distanceFromOrigin < maxDistance && (!next.isAssigned() || total < next.totalPathDistance)) {
                    next.previous = current;
                    next.totalPathDistance = total;
                    float distance = next.distanceTo(to);
                    if (distance < closestDistance) {
                        closestDistance = distance;
                        closest = next;
                    }
                    next.distanceToNext = distance * 1.5F;

                    if (next.isAssigned()) {
                        open.changeDistance(next, next.totalPathDistance + next.distanceToNext);
                    } else {
                        next.distanceToTarget = next.totalPathDistance + next.distanceToNext;
                        open.addPoint(next);
                    }
                }
            }
        }

        if (closest == from) {
            return null;
        }

        int length = 1;
        for (PathPoint point = closest; point.previous != null; point = point.previous) {
            length++;
        }

        PathPoint[] points = new PathPoint[length];
        PathPoint point = closest;
        points[--length] = point;

        while (point.previous != null) {
            point = point.previous;
            points[--length] = point;
        }

        return new Path(points);
    }

    private static int fitting(EntityLiving entity, PathPoint[] options, int count) {
        if (entity.width >= 1.0F) {
            return count;
        }
        int kept = 0;
        for (int i = 0; i < count; i++) {
            if (fits(entity, options[i])) {
                options[kept++] = options[i];
            }
        }
        for (int i = kept; i < count; i++) {
            options[i] = null;
        }
        return kept;
    }

    private static boolean fits(EntityLiving entity, PathPoint node) {
        BlockPos pos = new BlockPos(node.x, node.y, node.z);
        IBlockState state = entity.world.getBlockState(pos);
        AxisAlignedBB own = state.getCollisionBoundingBox(entity.world, pos);
        if (own == null || own.maxY >= 1.0D || own.maxY <= 0.0D) {
            // Nothing to stand on inside the block itself (air, a door, a full block the processor
            // already judged): 1.12's own headroom test stands.
            return true;
        }
        double floor = node.y + own.maxY;
        double half = entity.width / 2.0D;
        AxisAlignedBB box = new AxisAlignedBB(node.x + 0.5D - half, floor + 0.001D, node.z + 0.5D - half,
                node.x + 0.5D + half, floor + entity.height - 0.002D, node.z + 0.5D + half);
        return !entity.world.collidesWithAnyBlock(box);
    }
}
