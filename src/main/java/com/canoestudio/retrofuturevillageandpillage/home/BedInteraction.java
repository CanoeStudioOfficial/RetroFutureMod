package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

public final class BedInteraction {

    private static final int BED_USED_TICKS = 40;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getWorld().isRemote || !ModConfig.homes.enabled) {
            return;
        }

        if (event.getTarget() instanceof EntityVillager
                && HomeSite.isSleeping((EntityVillager) event.getTarget())) {
            EntityVillager sleeper = (EntityVillager) event.getTarget();
            HomeSite.disturb(sleeper, BED_USED_TICKS);
            VillageDebug.say(sleeper, "sleep: woken by a player");
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getWorld().isRemote || !ModConfig.homes.enabled) {
            return;
        }

        BlockPos head = headOf(event.getWorld(), event.getPos());
        if (head == null) {
            return;
        }

        EntityVillager sleeper = HomeSite.sleeperIn(event.getWorld(), head);
        if (sleeper == null) {
            return;
        }

        HomeSite.disturb(sleeper, BED_USED_TICKS);
        VillageDebug.say(sleeper, "sleep: woken by its bed being used");

        event.setCanceled(true);
    }

    @Nullable
    private static BlockPos headOf(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);

        if (!(state.getBlock() instanceof BlockBed)) {
            return null;
        }

        if (state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD) {
            return pos;
        }

        return pos.offset(state.getValue(BlockBed.FACING));
    }
}
