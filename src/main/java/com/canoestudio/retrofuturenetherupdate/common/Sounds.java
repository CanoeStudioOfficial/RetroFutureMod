package com.canoestudio.retrofuturenetherupdate.common;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.block.SoundType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class Sounds {

    private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap<String, SoundEvent>();
    private static boolean registered;

    private Sounds() {
    }

    public static synchronized SoundEvent event(String name) {
        SoundEvent event = EVENTS.get(name);
        if (event == null) {
            if (registered) {
                // A class of a switched-off feature that first loads in a world: its sound is never played.
                RetroFutureNetherUpdate.LOGGER.error("Sound event {} asked for after sound registration.", name);
            }
            ResourceLocation id = Content.id(name);
            event = new SoundEvent(id).setRegistryName(id);
            EVENTS.put(name, event);
        }
        return event;
    }

    public static SoundType type(String group) {
        return type(group, 1.0F, 1.0F);
    }

    public static SoundType type(String group, float volume, float pitch) {
        String p = "block." + group + ".";
        return new SoundType(volume, pitch, event(p + "break"), event(p + "step"), event(p + "place"),
                event(p + "hit"), event(p + "fall"));
    }

    public static List<SoundEvent> all() {
        return new ArrayList<SoundEvent>(EVENTS.values());
    }

    @SubscribeEvent
    public static synchronized void register(RegistryEvent.Register<SoundEvent> event) {
        for (SoundEvent sound : EVENTS.values()) {
            event.getRegistry().register(sound);
        }
        registered = true;
    }
}
