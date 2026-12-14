package com.canoestudio.retrofuturecore.shape.client;

import com.canoestudio.retrofuturecore.shape.Shape;
import com.canoestudio.retrofuturecore.shape.ShapedBlocks;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;

@SideOnly(Side.CLIENT)
public final class ShapeOutlines {

    public static volatile int drawn;

    public static void register() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ShapeOutlines());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void highlight(DrawBlockHighlightEvent event) {
        RayTraceResult target = event.getTarget();
        if (event.getSubID() != 0 || target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        World world = player.world;
        BlockPos pos = target.getBlockPos();
        Shape shape = ShapedBlocks.outlineAt(world, pos);
        if (shape == null) {
            return;
        }
        event.setCanceled(true);
        IBlockState state = world.getBlockState(pos);
        if (state.getMaterial() == Material.AIR || !world.getWorldBorder().contains(pos)) {
            return;
        }
        float partial = event.getPartialTicks();
        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * partial;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * partial;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partial;
        // 1.12.2's RenderGlobal.drawSelectionBox state.
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.glLineWidth(2.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        drawEdges(shape, pos, x, y, z, 0.0F, 0.0F, 0.0F, 0.4F);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        drawn++;
    }

    @Nullable
    public static Shape outline(World world, BlockPos pos) {
        return ShapedBlocks.outlineAt(world, pos);
    }

    public static void drawEdges(Shape shape, BlockPos pos, double camX, double camY, double camZ, float r, float g, float b, float a) {
        final double ox = pos.getX() - camX;
        final double oy = pos.getY() - camY;
        final double oz = pos.getZ() - camZ;
        GlStateManager.pushMatrix();
        GlStateManager.scale(0.99975586F, 0.99975586F, 0.99975586F);
        Tessellator tessellator = Tessellator.getInstance();
        final BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            buffer.pos(ox + x1, oy + y1, oz + z1).color(r, g, b, a).endVertex();
            buffer.pos(ox + x2, oy + y2, oz + z2).color(r, g, b, a).endVertex();
        });
        tessellator.draw();
        GlStateManager.popMatrix();
    }
}
