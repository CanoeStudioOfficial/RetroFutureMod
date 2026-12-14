package com.canoestudio.retrofuturelushcave.music.client;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import com.google.common.collect.ImmutableSet;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;

final class GameMusicPack implements IResourcePack {

    static final String FILE = "/" + RetroFutureLushCave.MOD_ID + "_packs/game_music/assets/minecraft/sounds.json";
    static final String FINGERSPIT = "/" + RetroFutureLushCave.MOD_ID + "_packs/fingerspit/assets/"
            + RetroFutureLushCave.MOD_ID + "/sounds.json";

    private final String file;
    private final String namespace;
    private final String name;

    GameMusicPack() {
        this(FILE, "minecraft", "game_music");
    }

    GameMusicPack(String file, String namespace, String name) {
        this.file = file;
        this.namespace = namespace;
        this.name = name;
    }

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException {
        InputStream in = resourceExists(location) ? GameMusicPack.class.getResourceAsStream(this.file) : null;
        if (in == null) {
            throw new FileNotFoundException(location.toString());
        }
        return in;
    }

    @Override
    public boolean resourceExists(ResourceLocation location) {
        return this.namespace.equals(location.getNamespace()) && "sounds.json".equals(location.getPath());
    }

    boolean complete() {
        return GameMusicPack.class.getResource(this.file) != null;
    }

    @Override
    public Set<String> getResourceDomains() {
        return ImmutableSet.of(this.namespace);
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
        return RetroFutureLushCave.MOD_ID + ":" + this.name;
    }
}
