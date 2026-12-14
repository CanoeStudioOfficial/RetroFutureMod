package com.canoestudio.retrofuturetrailsandtales.music.client;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.music.BiomeMusic;
import com.google.common.collect.ImmutableSet;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@SideOnly(Side.CLIENT)
public final class BiomeMusicPack implements IResourcePack {

    public static volatile boolean installed;

    static void install() {
        installed = BiomeMusicClient.addPack(new BiomeMusicPack());
    }

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException {
        if (!resourceExists(location)) {
            throw new FileNotFoundException(location.toString());
        }
        return new ByteArrayInputStream(BiomeMusic.soundsJson().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public boolean resourceExists(ResourceLocation location) {
        return RetroFutureTrailsAndTales.MOD_ID.equals(location.getNamespace()) && "sounds.json".equals(location.getPath());
    }

    @Override
    public Set<String> getResourceDomains() {
        return ImmutableSet.of(RetroFutureTrailsAndTales.MOD_ID);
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
        return RetroFutureTrailsAndTales.MOD_ID + ":biome_music";
    }
}
