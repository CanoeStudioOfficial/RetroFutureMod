package com.canoestudio.retrofuturetrailsandtales.sign.client;

import com.canoestudio.retrofuturetrailsandtales.hangingsign.TileHangingSign;
import com.canoestudio.retrofuturetrailsandtales.hangingsign.client.HangingSignRenderer;

import net.minecraft.client.renderer.GlStateManager;

public class HangingSignSidesRenderer extends HangingSignRenderer {

    @Override
    protected void renderText(TileHangingSign te) {
        for (int face = 0; face < 2; face++) {
            GlStateManager.pushMatrix();
            if (face == 1) {
                GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
            }
            textOrigin();
            GlStateManager.depthMask(false);
            SignTextRenderer.draw(getFontRenderer(), te, face == 0, LINE_HEIGHT, MAX_WIDTH);
            GlStateManager.depthMask(true);
            GlStateManager.popMatrix();
        }
    }
}
