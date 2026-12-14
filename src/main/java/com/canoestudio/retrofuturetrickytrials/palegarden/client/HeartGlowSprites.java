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

    static final class Glow extends TextureAtlasSprite {

        Glow(String name) {
            super(name);
        }

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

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
