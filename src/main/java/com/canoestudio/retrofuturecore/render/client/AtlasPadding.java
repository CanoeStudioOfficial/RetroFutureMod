package com.canoestudio.retrofuturecore.render.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.asm.Asm;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GLContext;

import java.util.Map;
import java.util.WeakHashMap;

@SideOnly(Side.CLIENT)
public final class AtlasPadding {

    private static final String[] PARTS = {"P120", "P120-holder", "P120-slots", "P120-anim"};

    private static int border;
    private static int unit = 1;
    private static int atlasBorder;
    private static boolean stitched;
    private static boolean logged;
    private static Boolean ready;

    private static final Map<TextureAtlasSprite, int[]> PENDING = new WeakHashMap<TextureAtlasSprite, int[]>();
    private static final Map<TextureAtlasSprite, int[]> PADDED = new WeakHashMap<TextureAtlasSprite, int[]>();

    private AtlasPadding() {
    }

    private static int wanted() {
        if (!Presentation.TEXTURE_FILTERING.isShown() || !"anisotropic".equals(Presentation.TEXTURE_FILTERING.get())
                || FMLClientHandler.instance().hasOptifine()) {
            return 0;
        }
        try {
            if (!GLContext.getCapabilities().GL_EXT_texture_filter_anisotropic) {
                return 0;
            }
        } catch (RuntimeException e) {
            return 0;
        }
        return Math.max(1, (1 << (int) Math.round(Presentation.MAX_ANISOTROPY.get())) / 2);
    }

    private static boolean ready() {
        if (ready == null) {
            boolean all = true;
            try {
                // The stitcher's classes load only once the first atlas is stitched; their patches must be known now.
                Class.forName("net.minecraft.client.renderer.texture.Stitcher", true, AtlasPadding.class.getClassLoader());
                Class.forName("net.minecraft.client.renderer.texture.Stitcher$Holder", true, AtlasPadding.class.getClassLoader());
            } catch (Throwable t) {
                all = false;
            }
            for (String part : PARTS) {
                all &= "applied".equals(Asm.state(part));
            }
            ready = all;
        }
        return ready;
    }

    public static void atlasBegin(TextureMap map) {
        border = 0;
        Minecraft mc = Minecraft.getMinecraft();
        if (map != mc.getTextureMapBlocks()) {
            return;
        }
        PENDING.clear();
        PADDED.clear();
        stitched = true;
        logged = false;
        int want = wanted();
        border = want > 0 && ready() ? want : 0;
        atlasBorder = border;
        unit = 1 << Math.max(0, Math.min(mc.gameSettings.mipmapLevels, 4));
    }

    public static int paddedWidth(TextureAtlasSprite sprite) {
        int[] p = pad(sprite);
        return p == null ? sprite.getIconWidth() : p[2];
    }

    public static int paddedHeight(TextureAtlasSprite sprite) {
        int[] p = pad(sprite);
        return p == null ? sprite.getIconHeight() : p[3];
    }

    private static int[] pad(TextureAtlasSprite sprite) {
        if (border <= 0) {
            return null;
        }
        int[] p = PENDING.get(sprite);
        if (p == null) {
            int w = sprite.getIconWidth();
            int h = sprite.getIconHeight();
            if (w <= 0 || h <= 0) {
                return null;
            }
            int pw = roundUp(w + 2 * border);
            int ph = roundUp(h + 2 * border);
            p = new int[] {(pw - w) / 2, (ph - h) / 2, pw, ph};
            PENDING.put(sprite, p);
        }
        return p;
    }

    private static int roundUp(int size) {
        return (size + unit - 1) / unit * unit;
    }

    public static void slotSprite(TextureAtlasSprite sprite, int atlasWidth, int atlasHeight, int x, int y, boolean rotated) {
        int[] p = border > 0 ? PENDING.get(sprite) : null;
        if (p == null) {
            sprite.initSprite(atlasWidth, atlasHeight, x, y, rotated);
            return;
        }
        sprite.initSprite(atlasWidth, atlasHeight, x + p[0], y + p[1], rotated);
        PADDED.put(sprite, p);
        if (!logged) {
            logged = true;
            RetroFutureCore.LOGGER.info("Anisotropic filtering: block atlas sprites padded {} texels each side (mipmap unit {}): atlas {}x{}",
                    border, unit, atlasWidth, atlasHeight);
        }
    }

    public static void atlasUpload(int[][] data, int width, int height, int x, int y, boolean blur, boolean clamp, TextureAtlasSprite sprite) {
        int[] p = sprite == null ? null : PADDED.get(sprite);
        if (p == null || data == null || data.length == 0 || data[0] == null || data[0].length != width * height
                || x < p[0] || y < p[1]) {
            TextureUtil.uploadTextureMipmap(data, width, height, x, y, blur, clamp);
            return;
        }
        int bx = p[0];
        int by = p[1];
        int pw = p[2];
        int ph = p[3];
        int[] src = data[0];
        int[] base = new int[pw * ph];
        for (int py = 0; py < ph; py++) {
            int sy = Math.min(Math.max(py - by, 0), height - 1) * width;
            int row = py * pw;
            for (int px = 0; px < pw; px++) {
                base[row + px] = src[sy + Math.min(Math.max(px - bx, 0), width - 1)];
            }
        }
        int levels = data.length - 1;
        int[][] mips;
        if (levels > 0) {
            int[][] in = new int[levels + 1][];
            in[0] = base;
            mips = TextureUtil.generateMipmapData(levels, pw, in);
        } else {
            mips = new int[][] {base};
        }
        TextureUtil.uploadTextureMipmap(mips, pw, ph, x - bx, y - by, blur, clamp);
    }

    public static void optionChanged() {
        Minecraft mc = Minecraft.getMinecraft();
        if (!stitched || mc.getTextureMapBlocks() == null || !ready()) {
            return;
        }
        int want = wanted();
        if (want != atlasBorder) {
            atlasBorder = want;
            mc.scheduleResourcesRefresh();
        }
    }
}
