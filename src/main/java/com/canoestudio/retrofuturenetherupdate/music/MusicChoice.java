package com.canoestudio.retrofuturenetherupdate.music;

import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomes;

import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

public final class MusicChoice {

    public static final class Track {
        public final SoundEvent event;
        public final int minDelay;
        public final int maxDelay;
        public final boolean replaceCurrent;

        public Track(SoundEvent event, int minDelay, int maxDelay, boolean replaceCurrent) {
            this.event = event;
            this.minDelay = minDelay;
            this.maxDelay = maxDelay;
            this.replaceCurrent = replaceCurrent;
        }

        @Nullable
        public ResourceLocation name() {
            return this.event.getRegistryName();
        }

        @Override
        public String toString() {
            return name() + "[" + this.minDelay + "-" + this.maxDelay + (this.replaceCurrent ? ", replaces" : "") + "]";
        }
    }

    public enum Dimension {
        NETHER, END, OTHER
    }

    // 1.16.5's BackgroundMusicTracks. The events are 1.12.2's own, which play the same tracks.
    public static final Track MENU = new Track(SoundEvents.MUSIC_MENU, 20, 600, true);
    public static final Track CREATIVE = game(SoundEvents.MUSIC_CREATIVE);
    public static final Track CREDITS = new Track(SoundEvents.MUSIC_CREDITS, 0, 0, true);
    public static final Track END_BOSS = new Track(SoundEvents.MUSIC_DRAGON, 0, 0, true);
    public static final Track END = new Track(SoundEvents.MUSIC_END, 6000, 24000, true);
    public static final Track GAME = game(SoundEvents.MUSIC_GAME);

    private static final Map<NetherBiomes.Kind, Track> NETHER = new EnumMap<NetherBiomes.Kind, Track>(NetherBiomes.Kind.class);

    private MusicChoice() {
    }

    public static Track game(SoundEvent event) {
        return new Track(event, 12000, 24000, false);
    }

    public static Track legacy(SoundEvent event, int minDelay, int maxDelay) {
        return new Track(event, minDelay, maxDelay, true);
    }

    static void setNether(NetherBiomes.Kind kind, SoundEvent event) {
        NETHER.put(kind, game(event));
    }

    @Nullable
    public static Track nether(NetherBiomes.Kind kind) {
        return NETHER.get(kind);
    }

    public static Track inWorld(@Nullable Track dimensionOwn, Dimension dimension, boolean endBoss, boolean creativeFlying,
                                @Nullable NetherBiomes.Kind biome) {
        if (dimensionOwn != null) {
            return dimensionOwn;
        }
        if (dimension == Dimension.END) {
            return endBoss ? END_BOSS : END;
        }
        // 1.16: in the nether the biome always decides; elsewhere creative flying gets the creative tracks first.
        if (dimension != Dimension.NETHER && creativeFlying) {
            return CREATIVE;
        }
        if (biome == null && dimension == Dimension.NETHER) {
            // A nether biome of another mod: 1.16 would play its own music or the overworld's; the nether's
            // default biome's music is the closer answer in a 1.12.2 pack.
            biome = NetherBiomes.Kind.NETHER_WASTES;
        }
        Track track = biome == null ? null : nether(biome);
        return track == null ? GAME : track;
    }
}
