package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.sound.ModernSounds;
import com.canoestudio.retrofuturecore.sound.ModernSounds.Entry;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * What 1.13 changed in the sounds 1.12.2 already has (RetroFutureCore's {@code lookAndFeel.sounds}): a nether portal is
 * heard 10 blocks away, players swim with their own fourteen recordings, wooden doors open and close with others, caves
 * have a nineteenth noise, and a player hitting the water fast makes a bigger splash.
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class VanillaSounds {

    /** 1.13's {@code Entity.doWaterSplashEffect}: slower than this is the old splash. */
    public static final float FAST_SPLASH = 0.25F;

    public static SoundEvent highSpeedSplash;

    private VanillaSounds() {
    }

    public static void init() {
        Entry[] swim = new Entry[14];
        for (int i = 0; i < swim.length; i++) {
            swim[i] = ours("liquid/swim" + (i + 5));
        }
        ModernSounds.version("1.13")
                .distance(10, "block.portal.ambient")
                .entries("entity.player.swim", swim)
                .add("ambient.cave", ours("ambient/cave/cave19"))
                .entries("block.wooden_door.open", ModernSounds.entry("block/wooden_door/open3"), ModernSounds.entry("block/wooden_door/open4"))
                .entries("block.wooden_door.close", ModernSounds.entry("block/wooden_door/close2"), ours("block/wooden_door/close5"),
                        ours("block/wooden_door/close6"));
    }

    private static Entry ours(String file) {
        return ModernSounds.entry(RetroFutureUpdateAquatic.MOD_ID + ":" + file);
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        highSpeedSplash = new SoundEvent(Content.id("entity.player.splash.high_speed"));
        highSpeedSplash.setRegistryName(Content.id("entity.player.splash.high_speed"));
        event.getRegistry().register(highSpeedSplash);
    }

    @SubscribeEvent
    public static void onSound(PlaySoundAtEntityEvent event) {
        if (event.getSound() == SoundEvents.ENTITY_PLAYER_SPLASH && event.getVolume() >= FAST_SPLASH && ModernSounds.on()) {
            event.setSound(highSpeedSplash);
        }
    }
}
