package com.canoestudio.retrofuturetrickytrials.palegarden;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Owners;

import net.minecraft.item.Item;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Compost {

    private static final Map<Item, Float> CHANCES = new LinkedHashMap<Item, Float>();

    private Compost() {
    }

    static void add(float chance, Item... items) {
        for (Item item : items) {
            if (item != null) {
                CHANCES.put(item, chance);
            }
        }
    }

    public static void init() {
        if (!Loader.isModLoaded(Owners.VILLAGE_AND_PILLAGE) || CHANCES.isEmpty()) {
            return;
        }
        try {
            Method register = Class.forName("com.canoestudio.retrofuturevillageandpillage.block.Compostables")
                    .getMethod("register", float.class, Item.class);
            for (Map.Entry<Item, Float> e : CHANCES.entrySet()) {
                register.invoke(null, e.getValue(), e.getKey());
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.warn("Could not add the pale garden's items to the composter; they stay uncompostable.", e);
        }
    }
}
