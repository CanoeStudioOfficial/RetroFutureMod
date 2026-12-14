package com.canoestudio.retrofuturegamedrops.music.client;

import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import com.google.common.collect.ImmutableSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;

@SideOnly(Side.CLIENT)
public final class GameMusicPack implements IResourcePack {

    public static final String FILE = "/" + RetroFutureGameDrops.MOD_ID + "_packs/game_music/assets/minecraft/sounds.json";

    public static volatile boolean installed;

    public static void install() {
        GameMusicPack pack = new GameMusicPack();
        if (GameMusicPack.class.getResource(FILE) == null) {
            // Skip quietly when the pack's sounds.json is not in the jar.
            RetroFutureGameDrops.LOGGER.info("Music: fingerspit's game music pack is missing its sounds.json; skipped.");
            return;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            // Kept for every later reload (F3+T, a resource pack change), which rebuilds from this list...
            List<IResourcePack> defaults = ReflectionHelper.getPrivateValue(Minecraft.class, mc, "defaultResourcePacks", "field_110449_ao");
            defaults.add(pack);
            // ...and added to the live manager now: the startup reload has happened, the sound handler's has not.
            IReloadableResourceManager manager = (IReloadableResourceManager) mc.getResourceManager();
            if (manager instanceof SimpleReloadableResourceManager) {
                ((SimpleReloadableResourceManager) manager).reloadResourcePack(pack);
            }
            installed = true;
            RetroFutureGameDrops.LOGGER.info("Music: fingerspit's tracks join the game music.");
        } catch (Exception e) {
            RetroFutureGameDrops.LOGGER.warn("Music: could not add fingerspit's tracks to the game music.", e);
        }
    }

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException {
        InputStream in = resourceExists(location) ? GameMusicPack.class.getResourceAsStream(FILE) : null;
        if (in == null) {
            throw new FileNotFoundException(location.toString());
        }
        return in;
    }

    @Override
    public boolean resourceExists(ResourceLocation location) {
        return "minecraft".equals(location.getNamespace()) && "sounds.json".equals(location.getPath());
    }

    @Override
    public Set<String> getResourceDomains() {
        return ImmutableSet.of("minecraft");
    }

    @Nullable
    @Override
    public <T extends IMetadataSection> T getPackMetadata(MetadataSerializer serializer, String section) {
        return null;
    }

    @Override
    public BufferedImage getPackImage() throws IOException {
        throw new FileNotFoundException("pack.png");
    }

    @Override
    public String getPackName() {
        return RetroFutureGameDrops.MOD_ID + ":game_music";
    }
}
