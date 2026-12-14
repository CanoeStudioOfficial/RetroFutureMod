package com.canoestudio.retrofuturevillageandpillage.client;

import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class SleepRenderer {

    private static final double ALONG_BED = 1.5D;

    private static final double SLEEPING_EYE_HEIGHT = 0.2D;

    private static float angleOf(EnumFacing facing) {
        switch (facing) {
            case SOUTH:
                return 90.0F;
            case WEST:
                return 0.0F;
            case NORTH:
                return 270.0F;
            case EAST:
                return 180.0F;
            default:
                return 0.0F;
        }
    }

    @SubscribeEvent
    public void onRenderPre(RenderLivingEvent.Pre<EntityVillager> event) {
        if (!(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        BlockPos bed = SleepCache.bedOf(event.getEntity());
        if (bed == null) {
            return;
        }

        EnumFacing facing = facingOf(event.getEntity().world.getBlockState(bed));

        lightFromBed((EntityVillager) event.getEntity());

        GlStateManager.pushMatrix();

        // Vanilla shifts a sleeping body down the bed before drawing it, in
        // EntityPlayer.setRenderOffsetForSleep: renderOffsetX/Z = -1.8 along the bed's facing. A
        // player has fields for that and a villager does not, so the same shift is applied here.
        // Without it the model is drawn centred on the head block and ends up with its feet on the
        // pillow, which is exactly how it looked.
        // A baby is drawn at half scale but shifted by the same world-space distance, so the shift
        // that lays an adult correctly carries a child right off the end of the mattress. It needs
        // a block less.
        double along = event.getEntity().isChild() ? ALONG_BED - 1.0D : ALONG_BED;

        GlStateManager.translate(
                -along * facing.getDirectionVec().getX(),
                0.0D,
                -along * facing.getDirectionVec().getZ());

        GlStateManager.translate(event.getX(), event.getY(), event.getZ());

        // The three rotations RenderPlayer.applyRotations uses for a sleeping player, in its
        // order. They compose correctly only because the villager's facing is pinned to 180 while
        // it sleeps, which makes vanilla's own rotate(180 - yaw) the identity - see
        // EntityAISleep.lieStill.
        GlStateManager.rotate(angleOf(facing), 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(270.0F, 0.0F, 1.0F, 0.0F);

        GlStateManager.translate(-event.getX(), -event.getY(), -event.getZ());
    }

    @SubscribeEvent
    public void onRenderPost(RenderLivingEvent.Post<EntityVillager> event) {
        if (event.getEntity() instanceof EntityVillager
                && SleepCache.bedOf(event.getEntity().getEntityId()) != null) {
            GlStateManager.popMatrix();
        }
    }

    private static void lightFromBed(EntityVillager villager) {
        BlockPos at = new BlockPos(
                MathHelper.floor(villager.posX),
                MathHelper.floor(villager.posY + SLEEPING_EYE_HEIGHT),
                MathHelper.floor(villager.posZ));

        int light = villager.world.isBlockLoaded(at) ? villager.world.getCombinedLight(at, 0) : 0;

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                (float) (light % 65536), (float) (light / 65536));
    }

    private static EnumFacing facingOf(IBlockState state) {
        return state.getBlock() instanceof BlockBed
                ? state.getValue(BlockBed.FACING)
                : EnumFacing.NORTH;
    }
}
