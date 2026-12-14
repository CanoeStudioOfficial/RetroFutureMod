package com.canoestudio.retrofuturecore.smithing.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.resources.IResource;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
final class IconShapes {

    static final double MIN_COVER = 0.92;
    static final double MIN_OVERLAP = 0.75;

    private static final String[] MATERIALS = {"leather", "chainmail", "iron", "gold", "diamond"};

    private static Map<EntityEquipmentSlot, boolean[][]> vanilla;
    private static Map<EntityEquipmentSlot, boolean[]> overlays;

    private IconShapes() {
    }

    static void reset() {
        vanilla = null;
        overlays = null;
    }

    @Nullable
    static double[] fit(IBakedModel model, EntityEquipmentSlot slot) {
        boolean[] icon = iconMask(model);
        if (icon == null) {
            return null;
        }
        load();
        boolean[] overlay = overlays.get(slot);
        boolean[][] refs = vanilla.get(slot);
        if (overlay == null || refs == null || refs.length == 0) {
            return null;
        }
        int on = 0;
        int total = 0;
        for (int i = 0; i < 256; i++) {
            if (overlay[i]) {
                total++;
                if (icon[i]) {
                    on++;
                }
            }
        }
        double best = 0;
        for (boolean[] ref : refs) {
            best = Math.max(best, overlap(icon, ref));
        }
        return new double[] {total == 0 ? 0 : on / (double) total, best};
    }

    static boolean fits(IBakedModel model, EntityEquipmentSlot slot) {
        double[] f = fit(model, slot);
        return f != null && f[0] >= MIN_COVER && f[1] >= MIN_OVERLAP;
    }

    private static double overlap(boolean[] a, boolean[] b) {
        int both = 0;
        int either = 0;
        for (int i = 0; i < 256; i++) {
            if (a[i] && b[i]) {
                both++;
            }
            if (a[i] || b[i]) {
                either++;
            }
        }
        return either == 0 ? 0 : both / (double) either;
    }

    private static synchronized void load() {
        if (vanilla != null) {
            return;
        }
        Map<EntityEquipmentSlot, boolean[][]> refs = new EnumMap<EntityEquipmentSlot, boolean[][]>(EntityEquipmentSlot.class);
        Map<EntityEquipmentSlot, boolean[]> over = new EnumMap<EntityEquipmentSlot, boolean[]>(EntityEquipmentSlot.class);
        for (EntityEquipmentSlot slot : TrimLayer.ORDER) {
            String piece = ArmorTrimsClient.slotName(slot);
            java.util.List<boolean[]> list = new java.util.ArrayList<boolean[]>();
            for (String m : MATERIALS) {
                boolean[] mask = mask(new ResourceLocation("minecraft", "textures/items/" + m + "_" + piece + ".png"));
                if (mask != null) {
                    list.add(mask);
                }
            }
            refs.put(slot, list.toArray(new boolean[0][]));
            over.put(slot, mask(new ResourceLocation(RetroFutureCore.MOD_ID, "textures/trims/items/" + piece + "_trim.png")));
        }
        vanilla = refs;
        overlays = over;
    }

    @Nullable
    static boolean[] clip(IBakedModel model, EntityEquipmentSlot slot) {
        int[] px = iconPixels(model);
        if (px == null) {
            return null;
        }
        load();
        boolean[] overlay = overlays.get(slot);
        if (overlay == null) {
            return null;
        }
        boolean[] full = new boolean[256];
        for (int i = 0; i < 256; i++) {
            full[i] = ((px[i] >>> 24) & 0xFF) >= 128;
        }
        boolean[] core = opening(full);
        // The armor's own hue: the median of its inner pixels that have a color.
        java.util.List<float[]> inner = new java.util.ArrayList<float[]>();
        for (int i = 0; i < 256; i++) {
            if (core[i]) {
                inner.add(java.awt.Color.RGBtoHSB((px[i] >> 16) & 0xFF, (px[i] >> 8) & 0xFF, px[i] & 0xFF, null));
            }
        }
        boolean[] body = core;
        if (!inner.isEmpty()) {
            java.util.List<Float> sats = new java.util.ArrayList<Float>();
            java.util.List<Float> hues = new java.util.ArrayList<Float>();
            for (float[] h : inner) {
                sats.add(h[1]);
                if (h[1] >= 0.18F) {
                    hues.add(h[0]);
                }
            }
            java.util.Collections.sort(sats);
            java.util.Collections.sort(hues);
            if (sats.get(sats.size() / 2) >= 0.18F && !hues.isEmpty()) {
                float med = hues.get(hues.size() / 2);
                body = new boolean[256];
                for (int i = 0; i < 256; i++) {
                    if (!core[i]) {
                        continue;
                    }
                    float[] h = java.awt.Color.RGBtoHSB((px[i] >> 16) & 0xFF, (px[i] >> 8) & 0xFF, px[i] & 0xFF, null);
                    float dh = Math.abs(h[0] - med);
                    dh = Math.min(dh, 1.0F - dh);
                    body[i] = (h[1] >= 0.18F && dh < 0.09F) || h[2] < 0.25F;
                }
            }
        }
        boolean[] out = new boolean[256];
        for (int i = 0; i < 256; i++) {
            out[i] = overlay[i] && body[i];
        }
        return out;
    }

    private static boolean[] opening(boolean[] m) {
        boolean[] er = new boolean[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean all = true;
                for (int dy = -1; dy <= 1 && all; dy++) {
                    for (int dx = -1; dx <= 1 && all; dx++) {
                        int nx = x + dx, ny = y + dy;
                        all = nx >= 0 && ny >= 0 && nx < 16 && ny < 16 && m[ny * 16 + nx];
                    }
                }
                er[y * 16 + x] = all;
            }
        }
        boolean[] out = new boolean[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean any = false;
                for (int dy = -1; dy <= 1 && !any; dy++) {
                    for (int dx = -1; dx <= 1 && !any; dx++) {
                        int nx = x + dx, ny = y + dy;
                        any = nx >= 0 && ny >= 0 && nx < 16 && ny < 16 && er[ny * 16 + nx];
                    }
                }
                out[y * 16 + x] = any;
            }
        }
        return out;
    }

    @Nullable
    private static int[] iconPixels(IBakedModel model) {
        List<BakedQuad> quads;
        try {
            quads = model.getQuads(null, null, 0L);
        } catch (RuntimeException e) {
            return null;
        }
        // Some mods' models (Block Armor's) answer null instead of an empty list.
        if (quads == null || quads.isEmpty() || quads.get(0) == null || quads.get(0).getSprite() == null) {
            return null;
        }
        ResourceLocation sprite = new ResourceLocation(quads.get(0).getSprite().getIconName());
        try (IResource res = Minecraft.getMinecraft().getResourceManager().getResource(
                new ResourceLocation(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png"));
             InputStream in = res.getInputStream()) {
            BufferedImage img = ImageIO.read(in);
            if (img == null) {
                return null;
            }
            int w = img.getWidth();
            int[] out = new int[256];
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    out[y * 16 + x] = img.getRGB((x * w + w / 2) / 16, (y * w + w / 2) / 16);
                }
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    private static boolean[] iconMask(IBakedModel model) {
        List<BakedQuad> quads;
        try {
            quads = model.getQuads(null, null, 0L);
        } catch (RuntimeException e) {
            return null;
        }
        // Some mods' models (Block Armor's) answer null instead of an empty list.
        if (quads == null || quads.isEmpty() || quads.get(0) == null || quads.get(0).getSprite() == null) {
            return null;
        }
        String name = quads.get(0).getSprite().getIconName();
        ResourceLocation sprite = new ResourceLocation(name);
        return mask(new ResourceLocation(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png"));
    }

    @Nullable
    static boolean[] mask(ResourceLocation file) {
        try (IResource res = Minecraft.getMinecraft().getResourceManager().getResource(file);
             InputStream in = res.getInputStream()) {
            BufferedImage img = ImageIO.read(in);
            if (img == null) {
                return null;
            }
            int w = img.getWidth();
            boolean[] out = new boolean[256];
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    // The middle of each sixteenth, on the first (top) frame of an animated strip.
                    int px = (x * w + w / 2) / 16;
                    int py = (y * w + w / 2) / 16;
                    out[y * 16 + x] = ((img.getRGB(px, py) >>> 24) & 0xFF) >= 128;
                }
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
