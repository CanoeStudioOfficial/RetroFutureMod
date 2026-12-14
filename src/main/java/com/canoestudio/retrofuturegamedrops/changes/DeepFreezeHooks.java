package com.canoestudio.retrofuturegamedrops.changes;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturecore.gameevent.GameEventContext;
import com.canoestudio.retrofuturecore.gameevent.GameEvents;
import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockFrostedIce;
import net.minecraft.block.BlockMushroom;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class DeepFreezeHooks {

    private static final ResourceLocation BRITTLE_ICE = new ResourceLocation("retrofuturegamedrops", "brittle_ice");
    private static final ResourceLocation CRIMSON_NYLIUM = new ResourceLocation("retrofuturenetherupdate", "crimson_nylium");
    private static final ResourceLocation WARPED_NYLIUM = new ResourceLocation("retrofuturenetherupdate", "warped_nylium");

    private static int populating;

    private DeepFreezeHooks() {
    }

    // P8 ------------------------------------------------------------------------------------------------------------

    public static Block snowRefuses() {
        return Changes.on(ModConfig.changes.snowOnPackedIce) ? Blocks.ICE : Blocks.PACKED_ICE;
    }

    // P9 ------------------------------------------------------------------------------------------------------------

    public static boolean mushroomRule() {
        return Changes.on(ModConfig.changes.mushroomsAnyLight) && populating == 0;
    }

    public static boolean mushroomStays(World world, BlockPos pos) {
        if (pos.getY() < 0 || pos.getY() >= world.getHeight()) {
            return false;
        }
        return supportsCenter(world, pos.down());
    }

    public static boolean mushroomSpreads(BlockMushroom mushroom, World world, BlockPos pos, IBlockState state) {
        if (!mushroomRule()) {
            return mushroom.canBlockStay(world, pos, state);
        }
        IBlockState below = world.getBlockState(pos.down());
        Block b = below.getBlock();
        if (b == Blocks.MYCELIUM || b == Blocks.DIRT && below.getValue(BlockDirt.VARIANT) == BlockDirt.DirtType.PODZOL
                || CRIMSON_NYLIUM.equals(b.getRegistryName()) || WARPED_NYLIUM.equals(b.getRegistryName())) {
            return true;
        }
        return world.getLight(pos) < 13 && supportsCenter(world, pos.down());
    }

    static boolean supportsCenter(IBlockAccess world, BlockPos pos) {
        BlockFaceShape shape = world.getBlockState(pos).getBlockFaceShape(world, pos, EnumFacing.UP);
        return shape != BlockFaceShape.UNDEFINED && shape != BlockFaceShape.BOWL;
    }

    // P10 -----------------------------------------------------------------------------------------------------------

    public static boolean iceFaceHidden(Block self, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (self != Blocks.ICE && self != Blocks.FROSTED_ICE || !Changes.on(ModConfig.changes.iceFaces)) {
            return false;
        }
        Block other = world.getBlockState(pos.offset(side)).getBlock();
        return other == Blocks.ICE || other == Blocks.FROSTED_ICE || BRITTLE_ICE.equals(other.getRegistryName());
    }

    // P11 -----------------------------------------------------------------------------------------------------------

    public static void frostedIceCracks(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && Changes.on(ModConfig.changes.frostedIceVibrations) && state.getBlock() == Blocks.FROSTED_ICE
                && state.getValue(BlockFrostedIce.AGE) < 3) {
            GameEvents.emit(world, GameEvent.BLOCK_CHANGE, pos, GameEventContext.of(state));
        }
    }

    public static final class Population {
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void pre(PopulateChunkEvent.Pre event) {
            populating++;
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void post(PopulateChunkEvent.Post event) {
            populating = Math.max(0, populating - 1);
        }
    }
}
