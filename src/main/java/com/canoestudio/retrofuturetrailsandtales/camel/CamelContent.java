package com.canoestudio.retrofuturetrailsandtales.camel;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Content;

import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.registries.DataSerializerEntry;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class CamelContent {

    public static final int CAMEL_ID = 10;
    public static final int EGG_PRIMARY = 16565097;
    public static final int EGG_SECONDARY = 13341495;

    private static final List<SoundEvent> SOUNDS = new ArrayList<SoundEvent>();
    public static final SoundEvent AMBIENT = sound("entity.camel.ambient");
    public static final SoundEvent DASH = sound("entity.camel.dash");
    public static final SoundEvent DASH_READY = sound("entity.camel.dash_ready");
    public static final SoundEvent DEATH = sound("entity.camel.death");
    public static final SoundEvent EAT = sound("entity.camel.eat");
    public static final SoundEvent HURT = sound("entity.camel.hurt");
    public static final SoundEvent SADDLE = sound("entity.camel.saddle");
    public static final SoundEvent SIT = sound("entity.camel.sit");
    public static final SoundEvent STAND = sound("entity.camel.stand");
    public static final SoundEvent STEP = sound("entity.camel.step");
    public static final SoundEvent STEP_SAND = sound("entity.camel.step_sand");

    private CamelContent() {
    }

    public static boolean enabled() {
        return ModConfig.camels.enabled;
    }

    private static SoundEvent sound(String name) {
        SoundEvent e = new SoundEvent(Content.id(name)).setRegistryName(Content.id(name));
        SOUNDS.add(e);
        return e;
    }

    public static void preInit() {
        if (enabled()) {
            MinecraftForge.EVENT_BUS.register(new CamelVillages());
            MinecraftForge.EVENT_BUS.register(new CamelAdvancements());
        }
    }

    public static void init() {
        CamelSpawns.addAll();
    }

    // ------------------------------------------------------------------ registry events

    @SubscribeEvent
    public static void registerSerializers(RegistryEvent.Register<DataSerializerEntry> event) {
        event.getRegistry().register(new DataSerializerEntry(EntityCamel.LONG).setRegistryName(Content.id("long")));
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityCamel.class)
                .id(Content.id("camel"), CAMEL_ID).name(RetroFutureTrailsAndTales.MOD_ID + ".camel")
                .tracker(80, 3, true).egg(EGG_PRIMARY, EGG_SECONDARY).build());
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        for (SoundEvent s : SOUNDS) {
            event.getRegistry().register(s);
        }
    }
}
