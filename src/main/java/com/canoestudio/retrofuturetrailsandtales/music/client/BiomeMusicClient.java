package com.canoestudio.retrofuturetrailsandtales.music.client;

import com.canoestudio.retrofuturecore.presentation.client.GameMusic;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.music.BiomeMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class BiomeMusicClient {

    public static final int MIN_DELAY = 12000;
    public static final int MAX_DELAY = 24000;
    private static final String CC = "cavesandcliffsbackport";
    private static final String CC_PREFIX = "music.overworld.";

    public static volatile String lastBiome;

    private BiomeMusicClient() {
    }

    public static void init() {
        if (!BiomeMusic.enabled()) {
            return;
        }
        BiomeMusicPack.install();
        GameMusic.add("1.20", "biome music", new GameMusic.Step() {
            @Override
            public void choose(GameMusic.Situation s) {
                GameMusic.Track track = pick(s);
                if (track != null) {
                    s.choose(track);
                }
            }
        });
    }

    @Nullable
    static GameMusic.Track pick(GameMusic.Situation s) {
        Minecraft mc = s.mc;
        lastBiome = null;
        if (mc.player == null || mc.world == null) {
            return null;
        }
        SoundEvent chosen = s.choice().event;
        String region = region18(chosen);
        boolean game = chosen == SoundEvents.MUSIC_GAME;
        if (!game && region == null) {
            return null;
        }
        SoundEvent underWater = GameMusic.underWater();
        if (underWater != null && s.isPlaying(underWater)) {
            return null;
        }
        String biome = region != null ? region : BiomeMusic.musicOf(mc.world.getBiome(new BlockPos(mc.player)));
        SoundEvent music = biome == null ? null : BiomeMusic.event(biome);
        if (music != null) {
            lastBiome = biome;
            return new GameMusic.Track(music, MIN_DELAY, MAX_DELAY, false);
        }
        if (game && playingOurs(s)) {
            // Walking out of the biome: 1.20's game music lets the playing track finish (1.12.2's cuts it off).
            return new GameMusic.Track(SoundEvents.MUSIC_GAME, MIN_DELAY, MAX_DELAY, false);
        }
        return null;
    }

    @Nullable
    static String region18(@Nullable SoundEvent event) {
        if (event == null) {
            return null;
        }
        ResourceLocation name = event.getSoundName();
        if (!CC.equals(name.getNamespace()) || !name.getPath().startsWith(CC_PREFIX)) {
            return null;
        }
        String id = name.getPath().substring(CC_PREFIX.length());
        for (String r : BiomeMusic.REGIONS_1_18) {
            if (r.equals(id)) {
                return id;
            }
        }
        return null;
    }

    private static boolean playingOurs(GameMusic.Situation s) {
        List<SoundEvent> events = BiomeMusic.events();
        for (SoundEvent e : events) {
            if (s.isPlaying(e)) {
                return true;
            }
        }
        return false;
    }

    static boolean addPack(IResourcePack pack) {
        try {
            Minecraft mc = Minecraft.getMinecraft();
            @SuppressWarnings("unchecked")
            List<IResourcePack> defaults = (List<IResourcePack>) ReflectionHelper.findField(Minecraft.class,
                    "defaultResourcePacks", "field_110449_ao").get(mc);
            defaults.add(pack);
            IReloadableResourceManager manager = (IReloadableResourceManager) mc.getResourceManager();
            if (manager instanceof SimpleReloadableResourceManager) {
                ((SimpleReloadableResourceManager) manager).reloadResourcePack(pack);
            }
            return true;
        } catch (Exception e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Biome music: the sound lists could not be added; biomes keep the game music.", e);
            return false;
        }
    }
}
