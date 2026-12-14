package com.canoestudio.retrofutureupdateaquatic.mobs;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;

import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class MobsContent {

    public static final int PACKET_SQUID_INK = 65;

    public static final SoundEvent SQUID_SQUIRT = event("entity.squid.squirt");
    public static final SoundEvent PARROT_IMITATE_PHANTOM = event("entity.parrot.imitate.phantom");
    public static final SoundEvent PARROT_IMITATE_DROWNED = event("entity.parrot.imitate.drowned");
    public static final SoundEvent SKELETON_HORSE_AMBIENT_WATER = event("entity.skeleton_horse.ambient_water");
    public static final SoundEvent SKELETON_HORSE_GALLOP_WATER = event("entity.skeleton_horse.gallop_water");
    public static final SoundEvent SKELETON_HORSE_STEP_WATER = event("entity.skeleton_horse.step_water");
    public static final SoundEvent SKELETON_HORSE_SWIM = event("entity.skeleton_horse.swim");

    private MobsContent() {
    }

    public static boolean enabled() {
        return ModConfig.mobs.enabled;
    }

    private static SoundEvent event(String name) {
        SoundEvent event = new SoundEvent(Content.id(name));
        event.setRegistryName(Content.id(name));
        return event;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().registerAll(SQUID_SQUIRT, PARROT_IMITATE_PHANTOM, PARROT_IMITATE_DROWNED,
                SKELETON_HORSE_AMBIENT_WATER, SKELETON_HORSE_GALLOP_WATER, SKELETON_HORSE_STEP_WATER, SKELETON_HORSE_SWIM);
    }

    public static void postInit() {
        if (!enabled()) {
            return;
        }
        ParrotImitation.register();
        PolarBearSpawning.register();
    }
}
