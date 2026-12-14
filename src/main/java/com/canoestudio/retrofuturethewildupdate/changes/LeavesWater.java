package com.canoestudio.retrofuturethewildupdate.changes;

import com.canoestudio.retrofuturethewildupdate.ModConfig;

import git.jbredwards.fluidlogged_api.api.event.FluidloggableEvent;
import git.jbredwards.fluidlogged_api.api.util.FluidloggedUtils;

import net.minecraft.block.BlockLeaves;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class LeavesWater {

    private LeavesWater() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH, receiveCanceled = true)
    public static void fluidloggable(FluidloggableEvent event) {
        if (!ChangesHooks.on(ModConfig.changes.leavesWaterlog) || !(event.state.getBlock() instanceof BlockLeaves)
                || event.fluidState.isEmpty()) {
            return;
        }
        if (event.fluidState.isSource() && FluidloggedUtils.isCompatibleFluid(event.fluidState.getFluid(), FluidRegistry.WATER)) {
            event.setCanceled(false);
            event.setResult(Event.Result.ALLOW);
        }
    }
}
