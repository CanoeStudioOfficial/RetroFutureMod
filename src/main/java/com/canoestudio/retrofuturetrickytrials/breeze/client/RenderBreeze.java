package com.canoestudio.retrofuturetrickytrials.breeze.client;

import com.canoestudio.retrofuturetrickytrials.breeze.EntityBreeze;
import com.canoestudio.retrofuturetrickytrials.client.LayerGlState;
import com.canoestudio.retrofuturetrickytrials.common.Content;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * The breeze: body texture, full-bright eyes, and the translucent tornado with its texture drifting
 * sideways, as 1.21 draws the wind.
 */
public final class RenderBreeze extends RenderLiving<EntityBreeze> {

    static final ResourceLocation TEXTURE = Content.id("textures/entity/breeze/breeze.png");
    static final ResourceLocation EYES = Content.id("textures/entity/breeze/breeze_eyes.png");
    static final ResourceLocation WIND = Content.id("textures/entity/breeze/breeze_wind.png");

    public RenderBreeze(RenderManager manager) {
        super(manager, new ModelBreeze(), 0.0F);
        addLayer(new Wind());
        addLayer(new Eyes());
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityBreeze entity) {
        return TEXTURE;
    }

    private final class Eyes implements LayerRenderer<EntityBreeze> {
        @Override
        public void doRenderLayer(EntityBreeze entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            // Forced and put back as found (LayerGlState): in a HUD mod's portrait GlStateManager's cache can be wrong.
            LayerGlState before = LayerGlState.capture();
            bindTexture(EYES);
            LayerGlState.blend(true);
            LayerGlState.blendFunc(GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE);
            LayerGlState.depthMask(!entity.isInvisible());
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 61680.0F, 0.0F);
            ((ModelBreeze) getMainModel()).renderHead(scale);
            before.restore();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    private final class Wind implements LayerRenderer<EntityBreeze> {
        private final ModelBreezeWind model = new ModelBreezeWind();

        @Override
        public void doRenderLayer(EntityBreeze entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            bindTexture(WIND);
            GlStateManager.matrixMode(5890);
            GlStateManager.loadIdentity();
            GlStateManager.translate(ageInTicks * 0.02F, 0.0F, 0.0F);
            GlStateManager.matrixMode(5888);
            LayerGlState before = LayerGlState.capture();
            LayerGlState.blend(true);
            LayerGlState.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            LayerGlState.color(1.0F, 1.0F, 1.0F, 0.8F);
            GlStateManager.disableCull();
            this.model.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            GlStateManager.enableCull();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.matrixMode(5890);
            GlStateManager.loadIdentity();
            GlStateManager.matrixMode(5888);
            before.restore();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
