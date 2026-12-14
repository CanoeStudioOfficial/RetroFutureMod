package com.canoestudio.retrofuturenetherupdate.music;

import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomes;
import com.canoestudio.retrofuturenetherupdate.common.Sounds;

import net.minecraft.util.SoundEvent;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

public final class NetherAmbience {

    public static final int MOOD_TICK_DELAY = 6000;
    public static final int MOOD_SEARCH_EXTENT = 8;
    public static final double MOOD_OFFSET = 2.0D;
    public static final double ADDITIONS_CHANCE = 0.0111D;

    public static final class Settings {
        public final NetherBiomes.Kind kind;
        public final SoundEvent loop;
        public final SoundEvent mood;
        public final int moodTickDelay;
        public final int moodSearchExtent;
        public final double moodOffset;
        public final SoundEvent additions;
        public final double additionsChance;

        Settings(NetherBiomes.Kind kind, SoundEvent loop, SoundEvent mood, SoundEvent additions) {
            this.kind = kind;
            this.loop = loop;
            this.mood = mood;
            this.moodTickDelay = MOOD_TICK_DELAY;
            this.moodSearchExtent = MOOD_SEARCH_EXTENT;
            this.moodOffset = MOOD_OFFSET;
            this.additions = additions;
            this.additionsChance = ADDITIONS_CHANCE;
        }
    }

    private static final Map<NetherBiomes.Kind, Settings> SETTINGS = new EnumMap<NetherBiomes.Kind, Settings>(NetherBiomes.Kind.class);

    private NetherAmbience() {
    }

    static void makeEvents() {
        for (NetherBiomes.Kind kind : NetherBiomes.Kind.values()) {
            String p = "ambient." + kind.id + ".";
            SETTINGS.put(kind, new Settings(kind, Sounds.event(p + "loop"), Sounds.event(p + "mood"), Sounds.event(p + "additions")));
        }
    }

    @Nullable
    public static Settings of(@Nullable NetherBiomes.Kind kind) {
        return kind == null ? null : SETTINGS.get(kind);
    }

    public static float mood(float moodiness, int skyLight, int blockLight, int tickDelay) {
        if (skyLight > 0) {
            return moodiness - (float) skyLight / 15.0F * 0.001F;
        }
        return moodiness - (float) (blockLight - 1) / (float) tickDelay;
    }
}
