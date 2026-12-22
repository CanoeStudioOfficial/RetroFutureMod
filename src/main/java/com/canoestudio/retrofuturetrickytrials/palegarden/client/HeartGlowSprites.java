package com.canoestudio.retrofuturetrickytrials.palegarden.client;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.PngSizeInfo;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.util.function.Function;

/**
 * Not vanilla, on request ({@code paleGarden.creakingHeartGlow}, on by default): the awake creaking heart's side and top
 * slowly brighten and dim. With the switch on, the two sprites every awake heart's model names ({@code block/creaking_heart_awake} and
 * {@code block/creaking_heart_top_awake}, also Dynamic Trees - Backport's heart in a pale oak's trunk) load from their
 * {@code _glow} strips (made by {@code tools/creaking/glow.py}, animated by their {@code .mcmeta}) instead. Off, nothing
 * is registered and the vanilla still textures load as before.
 *
 * <p>Read at each texture stitch, so the switch shows after a resource reload (F3+T) or a restart.
 */
public final class HeartGlowSprites {

    static final String[] NAMES = {"block/creaking_heart_awake", "block/creaking_heart_top_awake"};

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (!ModConfig.paleGarden.creakingHeartGlow || event.getMap() != Minecraft.getMinecraft().getTextureMapBlocks()) {
            return;
        }
        for (String name : NAMES) {
            event.getMap().setTextureEntry(new Glow(RetroFutureTrickyTrials.MOD_ID + ":" + name));
        }
    }

    /** A sprite that loads its pixels and animation from the {@code _glow} texture next to its own. */
    static final class Glow extends TextureAtlasSprite {

        Glow(String name) {
            super(name);
        }

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

        /** As the atlas loads a sprite (size, then frames), from the glow strip. @return false: mipmaps still to do */
        @Override
        public boolean load(IResourceManager manager, ResourceLocation location, Function<ResourceLocation, TextureAtlasSprite> getter) {
            ResourceLocation glow = new ResourceLocation(location.getNamespace(), location.getPath().replace(".png", "_glow.png"));
            IResource size = null;
            IResource frames = null;
            try {
                size = manager.getResource(glow);
                frames = manager.getResource(glow);
                loadSprite(PngSizeInfo.makeFromResource(size), frames.getMetadata("animation") != null);
                loadSpriteFrames(frames, Minecraft.getMinecraft().gameSettings.mipmapLevels + 1);
            } catch (IOException | RuntimeException e) {
                RetroFutureTrickyTrials.LOGGER.warn("The glowing creaking heart texture {} did not load; using the still one.", glow, e);
                return loadStill(manager, location);
            } finally {
                IOUtils.closeQuietly(size);
                IOUtils.closeQuietly(frames);
            }
            return false;
        }

        /** The vanilla texture, as the atlas would have loaded it. */
        private boolean loadStill(IResourceManager manager, ResourceLocation location) {
            IResource size = null;
            IResource frames = null;
            try {
                size = manager.getResource(location);
                frames = manager.getResource(location);
                loadSprite(PngSizeInfo.makeFromResource(size), false);
                loadSpriteFrames(frames, Minecraft.getMinecraft().gameSettings.mipmapLevels + 1);
                return false;
            } catch (IOException | RuntimeException e) {
                // Skipped from the atlas: the missing texture shows, as for any texture that fails.
                return true;
            } finally {
                IOUtils.closeQuietly(size);
                IOUtils.closeQuietly(frames);
            }
        }
    }
}
