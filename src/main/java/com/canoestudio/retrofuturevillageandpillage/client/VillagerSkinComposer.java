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

/**
 * Flattens 1.14's stacked villager textures into a single one.
 *
 * <h2>Why not just draw them in order</h2>
 * The obvious way to reproduce a stack of textures is to render the model once per texture, which is
 * what 1.14 does and what this mod did first. On identical geometry that means several passes
 * competing for the same depth values, and every remedy for it has its own cost: without a depth
 * bias the passes flicker, and with one the bias leaks along box silhouettes as visible seams.
 *
 * <p>None of that is necessary. The textures are stacked the same way for every villager sharing a
 * biome, profession and rank, so the stacking can be done once - on the image rather than on the
 * screen. Compositing produces one ordinary texture and one ordinary render pass, which is not a
 * special case at all and cannot fight with anything.
 *
 * <p>It is also cheaper. Four passes over the model became one, for every villager, every frame.
 *
 * <h2>Caching</h2>
 * Keyed on the combination that produced it, so villagers sharing a look share a texture. The
 * theoretical maximum is seven biomes times fourteen professions times five ranks, and a real world
 * uses a handful. Each is a 64x64 image (larger for an HD pack), so even the pathological case is a few megabytes.
 */
@SideOnly(Side.CLIENT)
public final class VillagerSkinComposer {

    private static final int SIZE = 64;

    private static final Map<String, ResourceLocation> CACHE = new HashMap<String, ResourceLocation>();

    /** Skins that could not be built, so they are not attempted again until resources reload. */
    private static final java.util.Set<String> FAILED = new java.util.HashSet<String>();

    private VillagerSkinComposer() {
    }

    /**
     * @return a single texture combining the given layers, or null if it could not be built
     *
     * <p>Layers are applied in order and may be null, which skips them - a villager with no career
     * yet has no profession outfit to wear, and gets the plain biome clothing 1.14 gives an
     * unemployed villager.
     *
     * @param hatless the layer whose hat is hidden under another's, or null for none
     */
    @Nullable
    public static ResourceLocation compose(String key, @Nullable ResourceLocation hatless,
                                           ResourceLocation... layers) {
        return compose(key, false, hatless, layers);
    }

    /**
     * The same for the body of 1.12.2's zombie villager model: its arms are read from 44,38 where 1.14's are drawn at
     * 44,22, and its own hat box is left with nothing to show ({@link VillagerHat} draws 1.14's).
     */
    @Nullable
    static ResourceLocation composeZombieBody(String key, @Nullable ResourceLocation hatless, ResourceLocation... layers) {
        return compose(key, true, hatless, layers);
    }

    @Nullable
    private static ResourceLocation compose(String key, boolean zombieBody, @Nullable ResourceLocation hatless,
                                            ResourceLocation[] layers) {
        ResourceLocation cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        // A failure is remembered too, so a missing texture is tried once rather than on every
        // frame for every villager - which logged each missing file thousands of times a minute.
        if (FAILED.contains(key)) {
            return null;
        }
        ResourceLocation built = build(key, zombieBody, hatless, layers);
        if (built != null) {
            CACHE.put(key, built);
        } else {
            FAILED.add(key);
        }
        return built;
    }

    @Nullable
    private static ResourceLocation build(String key, boolean zombieBody, @Nullable ResourceLocation hatless,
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
            if (zombieBody) {
                canvas = zombieBody(canvas, size / SIZE);
            }

            ResourceLocation location = new ResourceLocation("retrofuturevillageandpillage", "composed/" + key);
            Minecraft.getMinecraft().getTextureManager().loadTexture(location, new DynamicTexture(canvas));
            return location;
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.error("Failed to compose villager skin '{}'", key, e);
            return null;
        }
    }

    /** 1.14's {@code VillagerMetadataSection.HatType}: how much of the head a layer's hat covers. */
    public enum Hat {
        NONE, PARTIAL, FULL
    }

    private static final Map<ResourceLocation, Hat> HATS = new HashMap<ResourceLocation, Hat>();

    /**
     * @return true if the biome outfit's hat shows, which is 1.14's rule: unless the profession wears
     * a full hat, or a partial one over a biome hat that is not full itself
     *
     * <p>A snowy farmer wears the straw hat, not the fur hood under it; a snowy butcher keeps the hood
     * and the butcher's cap is drawn over it.
     */
    public static boolean typeHatShows(@Nullable ResourceLocation type, @Nullable ResourceLocation profession) {
        Hat professionHat = hatOf(profession);
        return professionHat == Hat.NONE || professionHat == Hat.PARTIAL && hatOf(type) != Hat.FULL;
    }

    /**
     * @return what a texture's {@code .mcmeta} says of its hat, as 1.14 reads it. No file, or no
     * entry in it, means no hat.
     *
     * <p>Read by hand rather than through a metadata serializer: 1.12.2 has no "villager" section, and
     * registering one would be global. Resource packs can still change it, since it goes through the
     * resource manager like the texture does.
     */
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

    /**
     * Clears the two hat boxes' areas, as 1.14 does by hiding them for that layer's pass: the hat at
     * 32,0 (8x10x8) and the brim at 30,47 (16x16x1). Nothing else in the layout reaches either area.
     */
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

    private static BufferedImage zombieBody(BufferedImage whole, int k) {
        BufferedImage arms = new BufferedImage(16 * k, 16 * k, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = arms.createGraphics();
        graphics.drawImage(whole, -44 * k, -22 * k, null);
        graphics.dispose();
        BufferedImage body = withoutHat(whole, whole.getWidth());
        graphics = body.createGraphics();
        graphics.setComposite(java.awt.AlphaComposite.Src);
        graphics.drawImage(arms, 44 * k, 38 * k, null);
        graphics.dispose();
        return body;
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

    /**
     * Drops every composed texture, for when the resource packs change.
     *
     * <p>The sources are reloaded from a different pack set, so anything built from the old ones is
     * stale. The textures themselves are left registered with the texture manager, which replaces
     * them by name when they are next composed.
     */
    public static void clear() {
        CACHE.clear();
        FAILED.clear();
        HATS.clear();
    }
}
