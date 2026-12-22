package com.canoestudio.retrofutureupdateaquatic.trident.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/**
 * The enchantment glint over a trident drawn from its model. An entity model's texture is not the item atlas, so the
 * item glint's settings (texture scale 8, color 0.5/0.25/0.8) make a dense, bright wash on it. Vanilla 1.12 glints an
 * entity model as its armor layer does ({@code LayerArmorBase.renderEnchantedGlint}): a dim purple at a third the
 * scale, two slow passes, as modern tridents' faint shimmer.
 */
final class TridentGlint {

    private static final ResourceLocation GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");

    private TridentGlint() {
    }

    /** Draws the glint over what {@code draw} draws; call after drawing it once normally. */
    static void render(Runnable draw, ResourceLocation restore) {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.depthMask(false);
        GlStateManager.depthFunc(514);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_COLOR, GlStateManager.DestFactor.ONE);
        mc.getTextureManager().bindTexture(GLINT);
        float time = (float) (Minecraft.getSystemTime() % 1000000L) / 50.0F;
        for (int pass = 0; pass < 2; pass++) {
            GlStateManager.color(0.38F, 0.19F, 0.608F, 1.0F);
            GlStateManager.matrixMode(5890);
            GlStateManager.loadIdentity();
            GlStateManager.scale(0.33333334F, 0.33333334F, 0.33333334F);
            GlStateManager.rotate(30.0F - pass * 60.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.translate(0.0F, time * (0.001F + pass * 0.003F) * 20.0F, 0.0F);
            GlStateManager.matrixMode(5888);
            draw.run();
        }
        GlStateManager.matrixMode(5890);
        GlStateManager.loadIdentity();
        GlStateManager.matrixMode(5888);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.depthFunc(515);
        GlStateManager.depthMask(true);
        mc.getTextureManager().bindTexture(restore);
    }
}
