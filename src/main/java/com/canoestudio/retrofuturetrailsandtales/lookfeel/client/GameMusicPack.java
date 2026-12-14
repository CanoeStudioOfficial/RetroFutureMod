package com.canoestudio.retrofuturetrailsandtales.lookfeel.client;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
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

    static final String FILE = "/" + RetroFutureTrailsAndTales.MOD_ID + "_packs/game_music/assets/minecraft/sounds.json";

    public static volatile boolean installed;

    static void install() {
        GameMusicPack pack = new GameMusicPack();
        if (GameMusicPack.class.getResource(FILE) == null) {
            // Skip quietly when the pack's sounds.json is not in the jar.
            RetroFutureTrailsAndTales.LOGGER.info("Look and feel: A Familiar Room pack is missing its sounds.json; skipped.");
            return;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            @SuppressWarnings("unchecked")
            List<IResourcePack> defaults = (List<IResourcePack>) ReflectionHelper.findField(Minecraft.class, "defaultResourcePacks", "field_110449_ao").get(mc);
            defaults.add(pack);
            IReloadableResourceManager manager = (IReloadableResourceManager) mc.getResourceManager();
            if (manager instanceof SimpleReloadableResourceManager) {
                ((SimpleReloadableResourceManager) manager).reloadResourcePack(pack);
            }
            installed = true;
        } catch (Exception e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Look and feel: A Familiar Room could not join the game music.", e);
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
        return RetroFutureTrailsAndTales.MOD_ID + ":game_music";
    }
}
