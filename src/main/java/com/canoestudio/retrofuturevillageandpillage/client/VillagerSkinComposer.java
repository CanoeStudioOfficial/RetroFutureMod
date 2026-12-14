package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class VillagerSkinComposer {

    private static final int SIZE = 64;

    private static final Map<String, ResourceLocation> CACHE = new HashMap<String, ResourceLocation>();

    private static final java.util.Set<String> FAILED = new java.util.HashSet<String>();

    private VillagerSkinComposer() {
    }

    @Nullable
    public static ResourceLocation compose(String key, @Nullable ResourceLocation hatless,
                                           ResourceLocation... layers) {
        ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        // A failure is remembered too, so a missing texture is tried once rather than on every
        // frame for every villager - which logged each missing file thousands of times a minute.
        if (FAILED.contains(key)) {
            return null;
        }
        ResourceLocation built = build(key, hatless, layers);
        if (built != null) {
            CACHE.put(key, built);
        } else {
            FAILED.add(key);
        }
        return built;
    }

    @Nullable
    private static ResourceLocation build(String key, @Nullable ResourceLocation hatless,
                                          ResourceLocation[] layers) {
        try {
            // Built at the widest layer's size, so a 32x or 64x pack keeps its detail; 64 at the least.
            BufferedImage[] images = new BufferedImage[layers.length];
            int size = SIZE;
            for (int i = 0; i < layers.length; i++) {
                images[i] = layers[i] == null ? null : read(layers[i]);
                if (images[i] != null) {
                    size = Math.max(size, Math.min(images[i].getWidth(), 1024));
                }
            }
            BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = canvas.createGraphics();

            boolean drewAnything = false;
            for (int i = 0; i < layers.length; i++) {
                BufferedImage image = images[i];
                if (image != null && layers[i].equals(hatless)) {
                    image = withoutHat(image, size);
                }
                if (image != null) {
                    // Default composite is source-over, which is exactly how the layers stack:
                    // transparent areas leave what is underneath showing.
                    graphics.drawImage(image, 0, 0, size, size, null);
                    drewAnything = true;
                }
            }

            graphics.dispose();

            if (!drewAnything) {
                return null;
            }

            ResourceLocation location = new ResourceLocation("retrofuturevillageandpillage", "composed/" + key);
            Minecraft.getMinecraft().getTextureManager().loadTexture(location, new DynamicTexture(canvas));
            return location;
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.error("Failed to compose villager skin '{}'", key, e);
            return null;
        }
    }

    public enum Hat {
        NONE, PARTIAL, FULL
    }

    private static final Map<ResourceLocation, Hat> HATS = new HashMap<ResourceLocation, Hat>();

    public static boolean typeHatShows(@Nullable ResourceLocation type, @Nullable ResourceLocation profession) {
        Hat professionHat = hatOf(profession);
        return professionHat == Hat.NONE || professionHat == Hat.PARTIAL && hatOf(type) != Hat.FULL;
    }

    public static Hat hatOf(@Nullable ResourceLocation texture) {
        if (texture == null) {
            return Hat.NONE;
        }
        Hat known = HATS.get(texture);
        if (known != null) {
            return known;
        }
        Hat hat = Hat.NONE;
        IResource resource = null;
        try {
            resource = Minecraft.getMinecraft().getResourceManager().getResource(
                    new ResourceLocation(texture.getNamespace(), texture.getPath() + ".mcmeta"));
            com.google.gson.JsonObject json = new com.google.gson.JsonParser().parse(
                    new java.io.InputStreamReader(resource.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))
                    .getAsJsonObject();
            if (json.has("villager") && json.getAsJsonObject("villager").has("hat")) {
                String value = json.getAsJsonObject("villager").get("hat").getAsString();
                hat = Hat.valueOf(value.toUpperCase(java.util.Locale.ROOT));
            }
        } catch (java.io.FileNotFoundException e) {
            // No metadata is the usual case: most layers have no hat.
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Unreadable villager hat metadata for {}", texture, e);
        } finally {
            if (resource != null) {
                try {
                    resource.getInputStream().close();
                } catch (Exception ignored) {
                    // Nothing useful to do if the stream will not close.
                }
            }
        }
        HATS.put(texture, hat);
        return hat;
    }

    private static BufferedImage withoutHat(BufferedImage image, int size) {
        BufferedImage copy = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = copy.createGraphics();
        graphics.drawImage(image, 0, 0, size, size, null);
        graphics.setComposite(java.awt.AlphaComposite.Clear);
        int k = size / SIZE;
        graphics.fillRect(32 * k, 0, 32 * k, 18 * k);
        graphics.fillRect(30 * k, 47 * k, 34 * k, 17 * k);
        graphics.dispose();
        return copy;
    }

    @Nullable
    private static BufferedImage read(ResourceLocation location) {
        IResource resource = null;
        try {
            resource = Minecraft.getMinecraft().getResourceManager().getResource(location);
            return TextureUtil.readBufferedImage(resource.getInputStream());
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Missing villager texture {}", location, e);
            return null;
        } finally {
            if (resource != null) {
                try {
                    resource.getInputStream().close();
                } catch (Exception ignored) {
                    // Nothing useful to do if the stream will not close.
                }
            }
        }
    }

    public static void clear() {
        CACHE.clear();
        FAILED.clear();
        HATS.clear();
    }
}
