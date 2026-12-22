package com.canoestudio.retrofuturethewildupdate.warden.client;

import com.canoestudio.retrofuturecore.client.anim.AnimatedPart;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.client.LayerGlState;
import com.canoestudio.retrofuturethewildupdate.warden.EntityWarden;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.function.Function;

/** 1.19.2's {@code WardenRenderer}: the model, shadow 0.9, and five glowing layers. */
public class RenderWarden extends RenderLiving<EntityWarden> {

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(RetroFutureWildUpdate.MOD_ID, "textures/entity/warden/" + name + ".png");
    }

    private static final ResourceLocation TEXTURE = tex("warden");
    private static final ResourceLocation BIOLUMINESCENT = tex("warden_bioluminescent_layer");
    private static final ResourceLocation HEART = tex("warden_heart");
    private static final ResourceLocation PULSATING_1 = tex("warden_pulsating_spots_1");
    private static final ResourceLocation PULSATING_2 = tex("warden_pulsating_spots_2");

    /** How bright a layer is, from the warden, the partial tick and its age in ticks. */
    interface Alpha {
        float apply(EntityWarden warden, float partialTicks, float ageInTicks);
    }

    public RenderWarden(RenderManager manager) {
        super(manager, new ModelWarden(), 0.9F);
        addLayer(new Emissive(BIOLUMINESCENT, (w, p, a) -> 1.0F, m -> m.bioluminescentLayer));
        addLayer(new Emissive(PULSATING_1, (w, p, a) -> Math.max(0.0F, MathHelper.cos(a * 0.045F) * 0.25F), m -> m.pulsatingSpotsLayer));
        addLayer(new Emissive(PULSATING_2, (w, p, a) -> Math.max(0.0F, MathHelper.cos(a * 0.045F + (float) Math.PI) * 0.25F),
                m -> m.pulsatingSpotsLayer));
        addLayer(new Emissive(TEXTURE, (w, p, a) -> w.getTendrilAnimation(p), m -> m.tendrilsLayer));
        addLayer(new Emissive(HEART, (w, p, a) -> w.getHeartAnimation(p), m -> m.heartLayer));
    }

    /** The GL state before the layers, which each layer puts back; null outside {@link #renderLayers}. */
    private LayerGlState beforeLayers;

    @Override
    protected ResourceLocation getEntityTexture(EntityWarden entity) {
        return TEXTURE;
    }

    @Override
    protected void renderLayers(EntityWarden warden, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                float netHeadYaw, float headPitch, float scale) {
        // Read once for all five layers: the state the model was drawn with (in a HUD mod's portrait, its own).
        this.beforeLayers = LayerGlState.capture();
        try {
            super.renderLayers(warden, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            this.beforeLayers = null;
        }
    }

    /**
     * 1.19's {@code WardenEmissiveLayer}: some parts drawn again with another texture, translucent, full bright and
     * unshaded, at the layer's brightness. Each state is forced and put back as it was ({@link LayerGlState}), so the
     * layer draws the same in another mod's HUD portrait and leaves that HUD's state alone.
     */
    final class Emissive implements LayerRenderer<EntityWarden> {
        private final ResourceLocation texture;
        private final Alpha alpha;
        private final Function<ModelWarden, List<AnimatedPart>> parts;

        Emissive(ResourceLocation texture, Alpha alpha, Function<ModelWarden, List<AnimatedPart>> parts) {
            this.texture = texture;
            this.alpha = alpha;
            this.parts = parts;
        }

        @Override
        public void doRenderLayer(EntityWarden warden, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                  float netHeadYaw, float headPitch, float scale) {
            if (warden.isInvisible()) {
                return;
            }
            float a = this.alpha.apply(warden, partialTicks, ageInTicks);
            if (a <= 0.0F) {
                return;
            }
            ModelWarden model = (ModelWarden) getMainModel();
            for (AnimatedPart p : model.all) {
                p.skipDraw = true;
            }
            for (AnimatedPart p : this.parts.apply(model)) {
                p.skipDraw = false;
            }
            LayerGlState before = RenderWarden.this.beforeLayers != null ? RenderWarden.this.beforeLayers : LayerGlState.capture();
            bindTexture(this.texture);
            LayerGlState.blend(true);
            LayerGlState.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            LayerGlState.alpha(false);
            LayerGlState.lighting(false);
            LayerGlState.depthMask(false);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            LayerGlState.color(1.0F, 1.0F, 1.0F, Math.min(1.0F, a));
            model.bone.render(scale);
            before.restore();
            for (AnimatedPart p : model.all) {
                p.skipDraw = false;
            }
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
