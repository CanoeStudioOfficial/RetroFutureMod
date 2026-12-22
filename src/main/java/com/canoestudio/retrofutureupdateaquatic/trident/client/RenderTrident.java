package com.canoestudio.retrofutureupdateaquatic.trident.client;

import com.canoestudio.retrofutureupdateaquatic.trident.EntityTrident;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/**
 * 1.14.4's {@code TridentRenderer}: the trident model along its flight, and while a Loyalty trident flies
 * back, the shimmering line to its thrower. Enchanted tridents glint (as current Java).
 */
final class RenderTrident extends Render<EntityTrident> {

    private final ModelTrident model = new ModelTrident();

    RenderTrident(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(final EntityTrident entity, double x, double y, double z, float entityYaw, float partialTicks) {
        this.bindEntityTexture(entity);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GlStateManager.rotate(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks + 90.0F, 0.0F, 0.0F, 1.0F);
        this.model.renderTrident();
        if (entity.isFoil()) {
            TridentGlint.render(this.model::renderTrident, TridentItemRenderer.TEXTURE);
        }
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
        GlStateManager.enableLighting();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityTrident entity) {
        return TridentItemRenderer.TEXTURE;
    }
}
