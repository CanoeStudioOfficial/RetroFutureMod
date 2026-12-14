package com.canoestudio.retrofuturelushcave.music;

import net.minecraft.init.SoundEvents;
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

        @Override
        public String toString() {
            return this.event.getRegistryName() + "[" + this.minDelay + "-" + this.maxDelay
                    + (this.replaceCurrent ? ", replaces" : "") + "]";
        }
    }

    private static final Map<MusicRegions.Region, Track> BIOME = new EnumMap<MusicRegions.Region, Track>(MusicRegions.Region.class);

    private MusicChoice() {
    }

    public static Track game(SoundEvent event) {
        return new Track(event, 12000, 24000, false);
    }

    static void setBiome(MusicRegions.Region region, SoundEvent event) {
        BIOME.put(region, game(event));
    }

    @Nullable
    public static Track biome(MusicRegions.Region region) {
        return BIOME.get(region);
    }

    public static boolean isBiomeMusic(@Nullable SoundEvent event) {
        if (event != null) {
            for (Track track : BIOME.values()) {
                if (track.event == event) {
                    return true;
                }
            }
        }
        return false;
    }

    @Nullable
    public static Track choose(SoundEvent chosen, MusicRegions.Region region, boolean biomePlaying) {
        // Only where the game music would play: creative flying, under water, the nether, the End and a
        // dimension's own music all come before the biome's in 1.18.
        if (chosen != SoundEvents.MUSIC_GAME) {
            return null;
        }
        Track track = biome(region);
        if (track != null) {
            return track;
        }
        // Walking out of the biome: 1.18's game music lets the playing track finish. 1.12.2's own cuts a
        // different track off, which would end the cave music at every region edge.
        return biomePlaying ? game(SoundEvents.MUSIC_GAME) : null;
    }
}
