package com.canoestudio.retrofutureupdateaquatic.kelp.client;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The kelp and seagrass textures' sway ({@code kelp.animated}). On, they are animated as 1.13's are. Off, they are
 * taken out of the block atlas's animated sprites and keep their first frame, so they are no longer written into the
 * atlas on every change of frame (asked for by a player whose graphics card ran hot over kelp forests; on a fast card
 * the difference is within measuring noise). The switch takes effect at once, and again after every resource reload.
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID, value = Side.CLIENT)
public final class KelpAnimation {

    private static final Set<String> SPRITES = new HashSet<String>(Arrays.asList(
            "retrofutureupdateaquatic:block/kelp", "retrofutureupdateaquatic:block/kelp_plant",
            "retrofutureupdateaquatic:block/seagrass", "retrofutureupdateaquatic:block/tall_seagrass_top",
            "retrofutureupdateaquatic:block/tall_seagrass_bottom"));

    /** The sprites taken out, to put back when the setting is turned on again. */
    private static final List<TextureAtlasSprite> STILL = new ArrayList<TextureAtlasSprite>();
    private static Field animated;
    private static boolean failed;

    private KelpAnimation() {
    }

    /** After a stitch the atlas holds every sprite at its first frame, and its animated list is new. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void stitched(TextureStitchEvent.Post event) {
        STILL.clear();
        if (event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
            apply(event.getMap(), false);
        }
    }

    /** Low priority: after {@code ModConfig}'s handler has read the new value. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (RetroFutureUpdateAquatic.MOD_ID.equals(event.getModID())) {
            apply(Minecraft.getMinecraft().getTextureMapBlocks(), true);
        }
    }

    private static void apply(TextureMap map, boolean upload) {
        List<TextureAtlasSprite> list = list(map);
        if (list == null) {
            return;
        }
        if (ModConfig.kelp.animated) {
            list.addAll(STILL);
            STILL.clear();
            return;
        }
        for (TextureAtlasSprite sprite : new ArrayList<TextureAtlasSprite>(list)) {
            if (SPRITES.contains(sprite.getIconName())) {
                list.remove(sprite);
                STILL.add(sprite);
                if (upload && sprite.getFrameCount() > 0) {
                    // Turned off in game: the atlas holds whatever frame was drawn last.
                    GlStateManager.bindTexture(map.getGlTextureId());
                    TextureUtil.uploadTextureMipmap(sprite.getFrameTextureData(0), sprite.getIconWidth(), sprite.getIconHeight(),
                            sprite.getOriginX(), sprite.getOriginY(), false, false);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static List<TextureAtlasSprite> list(TextureMap map) {
        if (failed || map == null) {
            return null;
        }
        try {
            if (animated == null) {
                animated = ReflectionHelper.findField(TextureMap.class, "listAnimatedSprites", "field_94258_i");
            }
            return (List<TextureAtlasSprite>) animated.get(map);
        } catch (RuntimeException | IllegalAccessException e) {
            failed = true;
            RetroFutureUpdateAquatic.LOGGER.warn("Kelp and seagrass stay animated: the block atlas's animated sprites could not be read.", e);
            return null;
        }
    }
}
