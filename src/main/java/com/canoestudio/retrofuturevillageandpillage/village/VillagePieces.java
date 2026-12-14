package com.canoestudio.retrofuturevillageandpillage.village;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.util.EnumFacing;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class VillagePieces {

    private VillagePieces() {
    }

    public static void register() {
        MapGenStructureIO.registerStructureComponent(VillageWorkshop.class, "VBP:Workshop");
        MapGenStructureIO.registerStructureComponent(VillageMarketStall.class, "VBP:Stall");
        MapGenStructureIO.registerStructureComponent(VillageMeetingPoint.class, "VBP:MeetingPoint");

        // The workshops, stalls and bell squares this mod used to add are no longer built - 1.14 never
        // had them, and its own villages put the workstations inside the houses. They stay registered
        // above so villages already saved with them still load.
        stabiliseHandlerOrder();
    }

    private static void stabiliseHandlerOrder() {
        try {
            Field field = VillagerRegistry.class.getDeclaredField("villageCreationHandlers");
            field.setAccessible(true);

            Object current = field.get(VillagerRegistry.instance());
            if (!(current instanceof Map) || current instanceof LinkedHashMap) {
                return;
            }

            @SuppressWarnings("unchecked")
            Map<Class<?>, VillagerRegistry.IVillageCreationHandler> existing =
                    (Map<Class<?>, VillagerRegistry.IVillageCreationHandler>) current;

            List<Class<?>> keys = new ArrayList<Class<?>>(existing.keySet());
            Collections.sort(keys, new Comparator<Class<?>>() {
                @Override
                public int compare(Class<?> a, Class<?> b) {
                    return a.getName().compareTo(b.getName());
                }
            });

            Map<Class<?>, VillagerRegistry.IVillageCreationHandler> stable =
                    new LinkedHashMap<Class<?>, VillagerRegistry.IVillageCreationHandler>();

            for (Class<?> key : keys) {
                stable.put(key, existing.get(key));
            }

            field.set(VillagerRegistry.instance(), stable);

            RetroFutureVillageAndPillage.LOGGER.info(
                    "Village piece order fixed to registration order ({} already registered).",
                    keys.size());
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.warn(
                    "Could not fix the village piece order; villages may lay out differently on the "
                            + "same seed from one launch to the next.", e);
        }
    }

}
