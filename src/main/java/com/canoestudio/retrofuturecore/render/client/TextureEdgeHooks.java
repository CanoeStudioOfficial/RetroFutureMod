package com.canoestudio.retrofuturecore.render.client;

import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class TextureEdgeHooks {

    private static Boolean optifine;

    private TextureEdgeHooks() {
    }

    public static BlockFaceUV shrink(BlockFaceUV uv, TextureAtlasSprite sprite) {
        if (uv == null || sprite == null || uv.uvs == null || uv.uvs.length < 4 || optifine()) {
            return uv;
        }
        float spanU = sprite.getMaxU() - sprite.getMinU();
        float spanV = sprite.getMaxV() - sprite.getMinV();
        if (!(spanU > 0.0F) || !(spanV > 0.0F)) {
            return uv;
        }
        // 4 / the atlas size in pixels: a quarter of an atlas pixel's share of the face's 16 units (1.14's f2).
        float ratio = 4.0F / Math.max(sprite.getIconWidth() / spanU, sprite.getIconHeight() / spanV);
        if (!(ratio > 0.0F) || Float.isInfinite(ratio)) {
            return uv;
        }
        float[] uvs = uv.uvs.clone();
        float cu = (uvs[0] + uvs[2]) / 2.0F;
        float cv = (uvs[1] + uvs[3]) / 2.0F;
        uvs[0] = lerp(ratio, uvs[0], cu);
        uvs[2] = lerp(ratio, uvs[2], cu);
        uvs[1] = lerp(ratio, uvs[1], cv);
        uvs[3] = lerp(ratio, uvs[3], cv);
        return new BlockFaceUV(uvs, uv.rotation);
    }

    private static float lerp(float t, float a, float b) {
        return a + t * (b - a);
    }

    private static boolean optifine() {
        if (optifine == null) {
            optifine = FMLClientHandler.instance().hasOptifine();
        }
        return optifine;
    }
}
