package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.SoundType;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class SharedSounds {

    public static final SoundEvent WET_GRASS_BREAK = event("block.wet_grass.break");
    public static final SoundEvent WET_GRASS_STEP = event("block.wet_grass.step");
    public static final SoundEvent WET_GRASS_PLACE = event("block.wet_grass.place");
    public static final SoundEvent WET_GRASS_HIT = event("block.wet_grass.hit");
    public static final SoundEvent WET_GRASS_FALL = event("block.wet_grass.fall");

    public static final SoundEvent MUSIC_UNDER_WATER = event("music.under_water");

    public static final SoundType WET_GRASS = new SoundType(1.0F, 1.0F,
            WET_GRASS_BREAK, WET_GRASS_STEP, WET_GRASS_PLACE, WET_GRASS_HIT, WET_GRASS_FALL);

    private SharedSounds() {
    }

    private static SoundEvent event(String name) {
        SoundEvent event = new SoundEvent(Content.id(name));
        event.setRegistryName(Content.id(name));
        return event;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void register(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().registerAll(WET_GRASS_BREAK, WET_GRASS_STEP, WET_GRASS_PLACE, WET_GRASS_HIT, WET_GRASS_FALL, MUSIC_UNDER_WATER);
    }
}
