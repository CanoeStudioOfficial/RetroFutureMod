package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturecore.sound.ModernSounds;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.block.ModSounds;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntityVindicator;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * What 1.14 changed in the sounds 1.12.2 already has (RetroFutureCore's {@code lookAndFeel.sounds}).
 *
 * <ul>
 *   <li>Cats: 1.12.2 plays them at volume 0.4; 1.14 at 1, with the volume in {@code sounds.json} instead, so each sound
 *       has its own. Every cat sound played at 1.12.2's volume is meant, whoever plays it: this mod's cats, 1.12.2's
 *       tamed ocelots, Update Aquatic's hiss at phantoms.</li>
 *   <li>A polar bear's warning has a random pitch, as other mob sounds have.</li>
 *   <li>Evokers, vindicators and witches cheer a raid they won.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class VanillaSounds {

    /** 1.12.2's {@code EntityOcelot.getSoundVolume}. */
    private static final float OLD_CAT_VOLUME = 0.4F;

    private VanillaSounds() {
    }

    public static void init() {
        ModernSounds.version("1.14")
                .entries("entity.cat.ambient", cat("meow1", 0.6F, 1.0F), cat("meow2", 0.5F, 1.0F), cat("meow3", 0.6F, 1.0F), cat("meow4", 0.5F, 1.0F))
                .entries("entity.cat.hurt", cat("hitt1", 0.65F, 1.0F), cat("hitt2", 0.65F, 1.0F), cat("hitt3", 0.65F, 1.0F))
                .entries("entity.cat.death", cat("hitt1", 0.75F, 0.9F), cat("hitt2", 0.75F, 0.9F), cat("hitt3", 0.75F, 0.9F))
                // 0.7 in 1.14, whose own recordings of these three are 2 dB louder.
                .volume(0.875F, "entity.cat.purr")
                .volume(0.5F, "entity.cat.purreow")
                .volume(0.4F, "entity.cat.hiss");
    }

    private static ModernSounds.Entry cat(String file, float volume, float pitch) {
        return ModernSounds.entry("mob/cat/" + file, volume, pitch, 1);
    }

    private static boolean isCat(SoundEvent sound) {
        return sound == SoundEvents.ENTITY_CAT_AMBIENT || sound == SoundEvents.ENTITY_CAT_HURT || sound == SoundEvents.ENTITY_CAT_DEATH
                || sound == SoundEvents.ENTITY_CAT_PURR || sound == SoundEvents.ENTITY_CAT_PURREOW || sound == SoundEvents.ENTITY_CAT_HISS;
    }

    /** {@code EntityLivingBase.getSoundPitch} of a grown mob. */
    private static float pitch(Random r) {
        return (r.nextFloat() - r.nextFloat()) * 0.2F + 1.0F;
    }

    @SubscribeEvent
    public static void onSound(PlaySoundAtEntityEvent event) {
        SoundEvent sound = event.getSound();
        if (sound == null || !ModernSounds.on()) {
            return;
        }
        if (event.getVolume() == OLD_CAT_VOLUME && isCat(sound)) {
            event.setVolume(1.0F);
        } else if (sound == SoundEvents.ENTITY_POLAR_BEAR_WARNING && event.getPitch() == 1.0F) {
            event.setPitch(pitch(ThreadLocalRandom.current()));
        }
    }

    /** @return 1.14's {@code getCelebrateSound} of 1.12.2's own raiders, or null for the mob's usual sound */
    @Nullable
    public static SoundEvent celebrateSound(EntityLiving raider) {
        if (!ModernSounds.on()) {
            return null;
        }
        return raider instanceof EntityEvoker ? ModSounds.evokerCelebrate : raider instanceof EntityVindicator ? ModSounds.vindicatorCelebrate
                : raider instanceof EntityWitch ? ModSounds.witchCelebrate : null;
    }

    /** A raider without a cheer of this mod's: 1.14's cheer, or its usual sound. */
    public static void celebrate(EntityLiving raider) {
        SoundEvent cheer = celebrateSound(raider);
        if (cheer != null) {
            raider.playSound(cheer, 1.0F, pitch(raider.getRNG()));
        } else {
            raider.playLivingSound();
        }
    }
}
