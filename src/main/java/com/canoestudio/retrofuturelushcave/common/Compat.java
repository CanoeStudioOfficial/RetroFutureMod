package com.canoestudio.retrofuturelushcave.common;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class Compat {

    private static final List<String> STONECUT = new ArrayList<String>();

    private Compat() {
    }

    public static void stonecut(String input, String output, int count) {
        String m = RetroFutureLushCave.MOD_ID + ":";
        STONECUT.add(m + input + "=" + m + output + (count > 1 ? "*" + count : ""));
    }

    public static List<String> stonecutting() {
        return java.util.Collections.unmodifiableList(STONECUT);
    }

    public static void init() {
        if (Loader.isModLoaded(Owners.VILLAGE_AND_PILLAGE) && !STONECUT.isEmpty()) {
            addStonecutting();
        }
        Content.COMPOST.handOver();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void configChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Owners.VILLAGE_AND_PILLAGE.equals(event.getModID()) && !STONECUT.isEmpty()) {
            addStonecutting();
        }
    }

    private static void addStonecutting() {
        try {
            Object workstations = Class.forName("com.canoestudio.retrofuturevillageandpillage.ModConfig").getField("workstations").get(null);
            java.lang.reflect.Field extras = workstations.getClass().getField("extraStonecutterRecipes");
            java.util.LinkedHashSet<String> all = new java.util.LinkedHashSet<String>(java.util.Arrays.asList((String[]) extras.get(workstations)));
            int before = all.size();
            all.addAll(STONECUT);
            extras.set(workstations, all.toArray(new String[0]));
            Class.forName("com.canoestudio.retrofuturevillageandpillage.block.StonecutterRecipes").getMethod("invalidate").invoke(null);
            RetroFutureLushCave.LOGGER.info("Added {} cuts to the stonecutter.", all.size() - before);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureLushCave.LOGGER.warn("Could not add copper to the stonecutter; it stays uncuttable there.", e);
        }
    }
}
