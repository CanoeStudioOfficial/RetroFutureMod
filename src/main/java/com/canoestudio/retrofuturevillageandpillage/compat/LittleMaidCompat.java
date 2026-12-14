package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.crossbow.CrossbowContent;

import net.minecraft.item.Item;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

public final class LittleMaidCompat {

    public static final String MOD_ID = "lmreengaged";

    private static final String MODE_TRIGGER = "net.blacklab.lmr.entity.littlemaid.trigger.ModeTrigger";
    private static final String STATUS = MODE_TRIGGER + "$Status";
    private static final String ARCHER_BOW = "Archer:Bow";

    private LittleMaidCompat() {
    }

    public static void install() {
        if (!Loader.isModLoaded(MOD_ID) || CrossbowContent.crossbow == null) {
            return;
        }
        try {
            boolean added = addArcherTrigger(CrossbowContent.crossbow);
            RetroFutureVillageAndPillage.LOGGER.info(added ? "LittleMaidReengaged: maids can use the crossbow as archers."
                    : "LittleMaidReengaged: the crossbow is already set in the maids' archer triggers.");
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("LittleMaidReengaged: could not add the crossbow to the maids' archer triggers; "
                    + "add \"archer:retrofuturevillageandpillage:crossbow\" to its Trigger.ItemIds config instead.", e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean addArcherTrigger(Item item) throws ReflectiveOperationException {
        Class<?> trigger = Class.forName(MODE_TRIGGER);
        Field defaults = trigger.getDeclaredField("defaultTrigger");
        defaults.setAccessible(true);
        Method map = trigger.getDeclaredMethod("getTriggerMap", String.class);
        map.setAccessible(true);
        Map<Item, Object> triggers = (Map<Item, Object>) map.invoke(defaults.get(null), ARCHER_BOW);
        if (triggers.containsKey(item)) {
            return false;
        }
        Class<? extends Enum> status = (Class<? extends Enum>) Class.forName(STATUS);
        triggers.put(item, Enum.valueOf(status, "TRIGGER"));
        return true;
    }
}
