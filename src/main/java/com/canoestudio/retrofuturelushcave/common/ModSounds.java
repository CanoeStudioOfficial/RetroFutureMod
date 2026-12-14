package com.canoestudio.retrofuturelushcave.common;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import net.minecraft.block.SoundType;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class ModSounds {

    private static final Map<String, SoundEvent> EVENTS = new HashMap<String, SoundEvent>();
    private static final List<SoundEvent> ORDER = new ArrayList<SoundEvent>();
    private static final Map<String, SoundType> TYPES = new HashMap<String, SoundType>();
    private static boolean registered;

    private ModSounds() {
    }

    public static synchronized SoundEvent event(String name) {
        SoundEvent e = EVENTS.get(name);
        if (e == null) {
            if (registered) {
                throw new IllegalStateException("sound " + name + " asked for after sounds were registered");
            }
            e = new SoundEvent(Content.id(name));
            e.setRegistryName(Content.id(name));
            EVENTS.put(name, e);
            ORDER.add(e);
        }
        return e;
    }

    public static synchronized SoundType type(String group, float volume, float pitch) {
        String key = group + "@" + volume + "@" + pitch;
        SoundType t = TYPES.get(key);
        if (t == null) {
            t = new SoundType(volume, pitch, event(group + ".break"), event(group + ".step"), event(group + ".place"),
                    event(group + ".hit"), event(group + ".fall"));
            TYPES.put(key, t);
        }
        return t;
    }

    public static SoundType type(String group) {
        return type(group, 1.0F, 1.0F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static synchronized void register(RegistryEvent.Register<SoundEvent> event) {
        registered = true;
        for (SoundEvent e : ORDER) {
            event.getRegistry().register(e);
        }
    }
}
