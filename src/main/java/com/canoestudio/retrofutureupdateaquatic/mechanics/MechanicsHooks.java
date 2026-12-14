package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;

import java.util.List;

public final class MechanicsHooks {

    public static final int LEAF_DISTANCE = 6;

    private static final int SIDE = 2 * LEAF_DISTANCE + 1;

    private MechanicsHooks() {
    }

    // ------------------------------------------------------------------------------------------- P7 leaves

    public static boolean leavesTick(BlockLeaves block, World world, BlockPos pos, IBlockState state) {
        if (!ModConfig.mechanics.leafDistance || !state.getPropertyKeys().contains(BlockLeaves.CHECK_DECAY)
                || !state.getPropertyKeys().contains(BlockLeaves.DECAYABLE)) {
            return false;
        }
        if (world.isRemote || !state.getValue(BlockLeaves.CHECK_DECAY) || !state.getValue(BlockLeaves.DECAYABLE)) {
            return true;
        }
        if (!world.isAreaLoaded(pos, LEAF_DISTANCE + 1)) {
            return true;
        }
        if (distanceToLog(world, pos) <= LEAF_DISTANCE) {
            world.setBlockState(pos, state.withProperty(BlockLeaves.CHECK_DECAY, Boolean.FALSE), 4);
        } else {
            block.dropBlockAsItem(world, pos, world.getBlockState(pos), 0);
            world.setBlockToAir(pos);
        }
        return true;
    }

    public static int distanceToLog(World world, BlockPos pos) {
        IBlockState self = world.getBlockState(pos);
        if (self.getBlock().canSustainLeaves(self, world, pos)) {
            return 0;
        }
        boolean[] seen = new boolean[SIDE * SIDE * SIDE];
        int[] queue = new int[SIDE * SIDE * SIDE];
        int head = 0;
        int tail = 0;
        queue[tail++] = index(0, 0, 0);
        seen[index(0, 0, 0)] = true;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int depth = 0; depth < LEAF_DISTANCE && head < tail; depth++) {
            int end = tail;
            while (head < end) {
                int i = queue[head++];
                int dx = i / (SIDE * SIDE) - LEAF_DISTANCE;
                int dy = i / SIDE % SIDE - LEAF_DISTANCE;
                int dz = i % SIDE - LEAF_DISTANCE;
                for (EnumFacing facing : EnumFacing.VALUES) {
                    int nx = dx + facing.getXOffset();
                    int ny = dy + facing.getYOffset();
                    int nz = dz + facing.getZOffset();
                    if (Math.abs(nx) > LEAF_DISTANCE || Math.abs(ny) > LEAF_DISTANCE || Math.abs(nz) > LEAF_DISTANCE) {
                        continue;
                    }
                    int n = index(nx, ny, nz);
                    if (seen[n]) {
                        continue;
                    }
                    seen[n] = true;
                    at.setPos(pos.getX() + nx, pos.getY() + ny, pos.getZ() + nz);
                    IBlockState state = world.getBlockState(at);
                    Block b = state.getBlock();
                    if (b.canSustainLeaves(state, world, at)) {
                        return depth + 1;
                    }
                    if (b.isLeaves(state, world, at)) {
                        queue[tail++] = n;
                    }
                }
            }
        }
        return LEAF_DISTANCE + 1;
    }

    private static int index(int dx, int dy, int dz) {
        return ((dx + LEAF_DISTANCE) * SIDE + dy + LEAF_DISTANCE) * SIDE + dz + LEAF_DISTANCE;
    }

    public static void logBroken(World world, BlockPos pos) {
        if (!ModConfig.mechanics.leafDistance || world.isRemote
                || !world.isAreaLoaded(pos.add(-LEAF_DISTANCE - 1, -LEAF_DISTANCE - 1, -LEAF_DISTANCE - 1),
                pos.add(LEAF_DISTANCE + 1, LEAF_DISTANCE + 1, LEAF_DISTANCE + 1))) {
            return;
        }
        for (BlockPos.MutableBlockPos at : BlockPos.getAllInBoxMutable(pos.add(-LEAF_DISTANCE, -LEAF_DISTANCE, -LEAF_DISTANCE),
                pos.add(LEAF_DISTANCE, LEAF_DISTANCE, LEAF_DISTANCE))) {
            IBlockState state = world.getBlockState(at);
            if (state.getBlock().isLeaves(state, world, at)) {
                state.getBlock().beginLeavesDecay(state, world, at.toImmutable());
            }
        }
    }

    // ------------------------------------------------------------------------------- P8 cactus and signs

    public static boolean cactusBeside(boolean vanilla) {
        return vanilla && !ModConfig.mechanics.cactusBreaksSigns;
    }

    // ------------------------------------------------------------------------------------ P9 witch hut pot

    public static void swampHutPot(StructureComponent hut, World world, StructureBoundingBox chunkBox) {
        if (!ModConfig.mechanics.witchHutMushroom) {
            return;
        }
        StructureBoundingBox box = hut.getBoundingBox();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX, chunkBox.minX); x <= Math.min(box.maxX, chunkBox.maxX); x++) {
            for (int z = Math.max(box.minZ, chunkBox.minZ); z <= Math.min(box.maxZ, chunkBox.maxZ); z++) {
                for (int y = Math.max(box.minY, chunkBox.minY); y <= Math.min(box.maxY, chunkBox.maxY); y++) {
                    at.setPos(x, y, z);
                    if (world.getBlockState(at).getBlock() != Blocks.FLOWER_POT) {
                        continue;
                    }
                    TileEntity tile = world.getTileEntity(at);
                    if (tile instanceof TileEntityFlowerPot && ((TileEntityFlowerPot) tile).getFlowerItemStack().isEmpty()) {
                        ((TileEntityFlowerPot) tile).setItemStack(new ItemStack(Blocks.RED_MUSHROOM));
                        tile.markDirty();
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------------------- P10 creative sleep

    public static boolean noMonstersNear(List<?> monsters, EntityPlayer player) {
        return monsters.isEmpty() || ModConfig.mechanics.creativeSleep && player.isCreative();
    }

    // ------------------------------------------------------------------------- P13 tools break on last use

    public static int breakAbove(ItemStack stack) {
        return ModConfig.mechanics.toolsBreakOnLastUse ? stack.getMaxDamage() - 1 : stack.getMaxDamage();
    }

    // ----------------------------------------------------------------------------- P14 minecart steering

    public static boolean steersCart(Object passenger) {
        return ModConfig.mechanics.minecartSteering ? passenger instanceof EntityPlayer : passenger instanceof EntityLivingBase;
    }

    // ------------------------------------------------------------------------ P16 maps show the highest block

    public static int mapHeight(Chunk chunk, int x, int z) {
        int light = chunk.getHeightValue(x, z);
        if (!ModConfig.mechanics.mapsShowHighestBlock) {
            return light;
        }
        for (int y = chunk.getTopFilledSegment() + 15; y >= light; y--) {
            if (chunk.getBlockState(x, y, z).getMaterial() != Material.AIR) {
                return y + 1;
            }
        }
        return light;
    }

    public static boolean mapLiquid(Material material) {
        return material.isLiquid() || material == com.canoestudio.retrofutureupdateaquatic.common.BlockUnderwater.OCEAN_PLANT
                || material == com.canoestudio.retrofutureupdateaquatic.common.BlockUnderwater.SEA_GRASS;
    }
}
