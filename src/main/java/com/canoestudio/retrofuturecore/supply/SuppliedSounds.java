package com.canoestudio.retrofuturecore.supply;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.SoundType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class SuppliedSounds {

    private static Map<String, SoundType> types;
    private static final Map<String, SoundEvent> EVENTS = new LinkedHashMap<String, SoundEvent>();

    private SuppliedSounds() {
    }

    @Nullable
    public static synchronized SoundType type(String modernName) {
        if (types == null) {
            load();
        }
        return types.get(modernName);
    }

    private static void load() {
        types = new HashMap<String, SoundType>();
        try (InputStream in = SuppliedSounds.class.getResourceAsStream("/assets/retrofuturecore/supplied/sounds.txt")) {
            if (in == null) {
                return;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\t");
                if (f.length < 8) {
                    continue;
                }
                types.put(f[0], new SoundType(Float.parseFloat(f[1]), Float.parseFloat(f[2]), event(f[3]), event(f[4]), event(f[5]),
                        event(f[6]), event(f[7])));
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Could not read the supplied blocks' sound types.", e);
        }
        // Since 1.6.0: the tile blocks' own events (a barrel opening), supplied/events.txt.
        try (InputStream in = SuppliedSounds.class.getResourceAsStream("/assets/retrofuturecore/supplied/events.txt")) {
            if (in == null) {
                return;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.isEmpty() && !line.startsWith("#")) {
                    event(line.trim());
                }
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Could not read the supplied blocks' sound events.", e);
        }
    }

    public static synchronized SoundEvent sound(String modernName) {
        if (types == null) {
            load();
        }
        return event(modernName);
    }

    private static SoundEvent event(String id) {
        SoundEvent e = EVENTS.get(id);
        if (e == null) {
            ResourceLocation rl = new ResourceLocation(RetroFutureCore.MOD_ID, id);
            e = new SoundEvent(rl).setRegistryName(rl);
            EVENTS.put(id, e);
        }
        return e;
    }

    @SubscribeEvent
    public static synchronized void register(RegistryEvent.Register<SoundEvent> event) {
        if (types == null) {
            load();
        }
        for (SoundEvent e : EVENTS.values()) {
            event.getRegistry().register(e);
        }
    }
}
