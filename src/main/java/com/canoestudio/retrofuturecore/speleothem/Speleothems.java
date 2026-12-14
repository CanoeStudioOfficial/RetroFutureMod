package com.canoestudio.retrofuturecore.speleothem;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class Speleothems {

    private Speleothems() {
    }

    public static void preInit() {
        MinecraftForge.EVENT_BUS.register(new SpeleothemEvents());
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityFallingSpeleothem.class)
                .id(new ResourceLocation(RetroFutureCore.MOD_ID, "falling_speleothem"), 2)
                .name(RetroFutureCore.MOD_ID + ".falling_speleothem")
                .tracker(10, 20, true)
                .build());
    }
}
