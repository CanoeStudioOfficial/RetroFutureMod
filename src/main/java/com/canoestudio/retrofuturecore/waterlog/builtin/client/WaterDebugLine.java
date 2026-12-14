package com.canoestudio.retrofuturecore.waterlog.builtin.client;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class WaterDebugLine {

    @SubscribeEvent
    public void text(RenderGameOverlayEvent.Text event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!mc.gameSettings.showDebugInfo || mc.world == null || mc.objectMouseOver == null
                || mc.objectMouseOver.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = mc.objectMouseOver.getBlockPos();
        if (mc.world.getBlockState(pos).getMaterial() == Material.WATER || !Waterlogging.hasWater(mc.world, pos)) {
            return;
        }
        event.getRight().add("Waterlogged: " + (Waterlogging.hasWaterSource(mc.world, pos) ? "source" : "flowing")
                + (Waterlogging.isFluidloggedApi() ? " (Fluidlogged API)" : " (RetroFutureCore)"));
    }
}
