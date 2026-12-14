package com.canoestudio.retrofuturetrickytrials.animals;

import com.canoestudio.retrofuturetrickytrials.common.Content;

import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

import javax.annotation.Nullable;
import java.util.Random;

public enum WolfVoice {
    CLASSIC("classic", ""),
    PUGLIN("puglin", "_puglin"),
    SAD("sad", "_sad"),
    ANGRY("angry", "_angry"),
    GRUMPY("grumpy", "_grumpy"),
    BIG("big", "_big"),
    CUTE("cute", "_cute");

    static final String[] KINDS = {"ambient", "death", "growl", "hurt", "pant", "whine"};

    public final ResourceLocation id;
    private final String suffix;
    private SoundEvent[] sounds;

    WolfVoice(String name, String suffix) {
        this.id = new ResourceLocation("minecraft", name);
        this.suffix = suffix;
    }

    private static final WolfVoice[] VALUES = values();

    public static WolfVoice byOrdinal(int i) {
        return i >= 0 && i < VALUES.length ? VALUES[i] : CLASSIC;
    }

    @Nullable
    public static WolfVoice byId(String id) {
        ResourceLocation key = new ResourceLocation(id);
        for (WolfVoice v : VALUES) {
            if (v.id.equals(key)) {
                return v;
            }
        }
        return null;
    }

    public static WolfVoice random(Random rand) {
        return VALUES[rand.nextInt(VALUES.length)];
    }

    public String event(String kind) {
        return "entity.wolf" + this.suffix + "." + kind;
    }

    static void registerSounds() {
        for (WolfVoice v : VALUES) {
            if (v == CLASSIC) {
                v.sounds = new SoundEvent[]{SoundEvents.ENTITY_WOLF_AMBIENT, SoundEvents.ENTITY_WOLF_DEATH,
                        SoundEvents.ENTITY_WOLF_GROWL, SoundEvents.ENTITY_WOLF_HURT, SoundEvents.ENTITY_WOLF_PANT,
                        SoundEvents.ENTITY_WOLF_WHINE};
            } else {
                v.sounds = new SoundEvent[KINDS.length];
                for (int k = 0; k < KINDS.length; k++) {
                    v.sounds[k] = Content.sound(v.event(KINDS[k]));
                }
            }
        }
    }

    public SoundEvent swap(SoundEvent classic) {
        if (this == CLASSIC || this.sounds == null || classic == null) {
            return classic;
        }
        SoundEvent[] base = CLASSIC.sounds;
        for (int k = 0; k < base.length; k++) {
            if (base[k] == classic) {
                return this.sounds[k];
            }
        }
        return classic;
    }
}
