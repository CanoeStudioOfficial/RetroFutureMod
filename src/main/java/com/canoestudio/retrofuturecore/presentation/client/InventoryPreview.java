package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.IntBuffer;

@SideOnly(Side.CLIENT)
public final class InventoryPreview {

    static final int[] SURVIVAL_BOX = {26, 8, 75, 78};
    static final int[] CREATIVE_BOX = {73, 6, 105, 49};
    static final float Y_OFFSET = 0.0625F;

    public static volatile int drawn;
    public static volatile int[] lastBox = new int[0];
    public static volatile int[] lastScissor = new int[0];
    public static volatile boolean lastClipped;
    public static volatile float lastFeetY;
    public static volatile float lastHeight;

    private static final IntBuffer BOX = BufferUtils.createIntBuffer(16);

    private InventoryPreview() {
    }

    public static void survival(int posX, int posY, int scale, float mouseX, float mouseY, EntityLivingBase entity) {
        if (!shown()) {
            return;
        }
        Saved saved = new Saved(entity);
        try {
            survivalUnguarded(posX, posY, scale, mouseX, mouseY, entity);
        } catch (RuntimeException | LinkageError e) {
            failed(saved, e);
        }
    }

    public static void creative(int posX, int posY, int scale, float mouseX, float mouseY, EntityLivingBase entity) {
        if (!shown()) {
            return;
        }
        Saved saved = new Saved(entity);
        try {
            creativeUnguarded(posX, posY, scale, mouseX, mouseY, entity);
        } catch (RuntimeException | LinkageError e) {
            failed(saved, e);
        }
    }

    public static boolean shown() {
        return CoreConfig.lookAndFeel.inventoryPlayer && failure == null;
    }

    public static volatile Throwable failure;

    public static void clearFailure() {
        failure = null;
    }

    private static final class Saved {
        final EntityLivingBase entity;
        final float yawOffset;
        final float yaw;
        final float pitch;
        final float prevHeadYaw;
        final float headYaw;
        final double motionX;
        final double motionZ;
        final int depth;

        Saved(EntityLivingBase entity) {
            this.entity = entity;
            yawOffset = entity.renderYawOffset;
            yaw = entity.rotationYaw;
            pitch = entity.rotationPitch;
            prevHeadYaw = entity.prevRotationYawHead;
            headYaw = entity.rotationYawHead;
            motionX = entity.motionX;
            motionZ = entity.motionZ;
            depth = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH);
        }
    }

    private static void failed(Saved saved, Throwable e) {
        EntityLivingBase entity = saved.entity;
        entity.renderYawOffset = saved.yawOffset;
        entity.rotationYaw = saved.yaw;
        entity.rotationPitch = saved.pitch;
        entity.prevRotationYawHead = saved.prevHeadYaw;
        entity.rotationYawHead = saved.headYaw;
        entity.motionX = saved.motionX;
        entity.motionZ = saved.motionZ;
        for (int i = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH); i > saved.depth; i--) {
            GlStateManager.popMatrix();
        }
        Minecraft.getMinecraft().getRenderManager().setRenderShadow(true);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        failure = e;
        RetroFutureCore.LOGGER.error("Drawing the player in the inventory threw at {}. The inventory player preview is off until the game"
                + " restarts. This is usually another mod's player render handler; report it to that mod. To keep it off, turn off"
                + " Look and Feel > Player in Inventory (lookAndFeel.inventoryPlayer).", origin(e), e);
    }

    static String origin(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        StackTraceElement[] trace = root.getStackTrace();
        return root.getClass().getName() + (trace.length > 0 ? " in " + trace[0] : "");
    }

    private static void survivalUnguarded(int posX, int posY, int scale, float mouseX, float mouseY, EntityLivingBase entity) {
        if (!VanillaRevisions.inventoryPreviewClipped()) {
            GuiInventory.drawEntityOnScreen(posX, posY, scale, mouseX, mouseY, entity);
            return;
        }
        int left = posX - 51;
        int top = posY - 75;
        draw(left, top, SURVIVAL_BOX, scale, posX - mouseX, posY - 50 - mouseY, entity);
    }

    private static void creativeUnguarded(int posX, int posY, int scale, float mouseX, float mouseY, EntityLivingBase entity) {
        if (!VanillaRevisions.inventoryPreviewClipped()) {
            GuiInventory.drawEntityOnScreen(posX, posY, scale, mouseX, mouseY, entity);
            return;
        }
        int left = posX - 88;
        int top = posY - 45;
        draw(left, top, CREATIVE_BOX, scale, posX - mouseX, posY - 30 - mouseY, entity);
    }

    static void draw(int left, int top, int[] box, int scale, float mouseX, float mouseY, EntityLivingBase entity) {
        int x0 = left + box[0];
        int y0 = top + box[1];
        int x1 = left + box[2];
        int y1 = top + box[3];
        float centerX = (x0 + x1) / 2.0F;
        float centerY = (y0 + y1) / 2.0F;
        float feetY = centerY + (entity.height / 2.0F + Y_OFFSET) * scale;

        Minecraft mc = Minecraft.getMinecraft();
        int factor = new ScaledResolution(mc).getScaleFactor();
        boolean outer = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int[] restore = null;
        int sx = x0 * factor;
        int sy = mc.displayHeight - y1 * factor;
        int sw = (x1 - x0) * factor;
        int sh = (y1 - y0) * factor;
        if (outer) {
            // GuiGraphics.enableScissor intersects with the scissor already set: a screen that clips keeps clipping.
            BOX.clear();
            GL11.glGetInteger(GL11.GL_SCISSOR_BOX, BOX);
            restore = new int[] {BOX.get(0), BOX.get(1), BOX.get(2), BOX.get(3)};
            int ax = Math.max(sx, restore[0]);
            int ay = Math.max(sy, restore[1]);
            int bx = Math.min(sx + sw, restore[0] + restore[2]);
            int by = Math.min(sy + sh, restore[1] + restore[3]);
            sx = ax;
            sy = ay;
            sw = Math.max(0, bx - ax);
            sh = Math.max(0, by - ay);
        } else {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
        GL11.glScissor(sx, sy, sw, sh);
        lastBox = new int[] {x0, y0, x1, y1};
        lastScissor = new int[] {sx, sy, sw, sh};
        lastClipped = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        lastFeetY = feetY;
        lastHeight = entity.height;
        try {
            GlStateManager.pushMatrix();
            GlStateManager.translate(centerX, feetY, 0.0F);
            // The look follows the cursor from the box's center (1.12.2: from the eyes of a standing player).
            drawFacing(scale, centerX - mouseX, centerY - mouseY, entity);
            GlStateManager.popMatrix();
        } finally {
            if (outer) {
                GL11.glScissor(restore[0], restore[1], restore[2], restore[3]);
            } else {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
        }
        drawn++;
    }

    static void drawFacing(int scale, float mouseX, float mouseY, EntityLivingBase entity) {
        double motionX = entity.motionX;
        double motionZ = entity.motionZ;
        if (entity.isElytraFlying()) {
            // drawEntityOnScreen's own yaw for the entity.
            float previewYaw = (float) Math.atan(mouseX / 40.0F) * 40.0F;
            double turn = Math.toRadians(previewYaw - entity.rotationYaw);
            double cos = Math.cos(turn);
            double sin = Math.sin(turn);
            entity.motionX = motionX * cos - motionZ * sin;
            entity.motionZ = motionX * sin + motionZ * cos;
        }
        try {
            GuiInventory.drawEntityOnScreen(0, 0, scale, mouseX, mouseY, entity);
        } finally {
            entity.motionX = motionX;
            entity.motionZ = motionZ;
        }
    }
}
