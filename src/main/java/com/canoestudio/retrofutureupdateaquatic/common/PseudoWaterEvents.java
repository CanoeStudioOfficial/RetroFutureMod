package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class PseudoWaterEvents {

    private PseudoWaterEvents() {
    }

    private static PseudoWaterBlock at(World world, BlockPos pos) {
        Object block = world.getBlockState(pos).getBlock();
        return block instanceof PseudoWaterBlock && ((PseudoWaterBlock) block).isPseudoWater() ? (PseudoWaterBlock) block : null;
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent event) {
        RayTraceResult hit = event.getTarget();
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        World world = event.getWorld();
        ItemStack bucket = event.getEmptyBucket();
        BlockPos pos = hit.getBlockPos();

        if (bucket.getItem() == Items.BUCKET) {
            PseudoWaterBlock block = at(world, pos);
            if (block == null) {
                return;
            }
            IBlockState state = world.getBlockState(pos);
            IBlockState drained = block.isWater(state) ? block.drained(state) : null;
            if (drained == null) {
                event.setCanceled(true);
                return;
            }
            if (!world.isRemote) {
                world.setBlockState(pos, drained, 11);
            }
            event.getEntityPlayer().playSound(SoundEvents.ITEM_BUCKET_FILL, 1.0F, 1.0F);
            event.setFilledBucket(new ItemStack(Items.WATER_BUCKET));
            event.setResult(Event.Result.ALLOW);
        } else if (bucket.getItem() == Items.WATER_BUCKET) {
            for (BlockPos target : new BlockPos[] {pos, pos.offset(hit.sideHit)}) {
                PseudoWaterBlock block = at(world, target);
                if (block == null) {
                    continue;
                }
                IBlockState filled = block.filled(world.getBlockState(target));
                if (filled == null) {
                    if (target.equals(pos)) {
                        // Already water: let vanilla place against the face, as it would on water.
                        continue;
                    }
                    event.setCanceled(true);
                    return;
                }
                if (!event.getEntityPlayer().canPlayerEdit(target, hit.sideHit, bucket)) {
                    return;
                }
                if (!world.isRemote) {
                    world.setBlockState(target, filled, 11);
                }
                world.playSound(event.getEntityPlayer(), target, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
                event.setFilledBucket(new ItemStack(Items.BUCKET));
                event.setResult(Event.Result.ALLOW);
                return;
            }
        }
    }
}
