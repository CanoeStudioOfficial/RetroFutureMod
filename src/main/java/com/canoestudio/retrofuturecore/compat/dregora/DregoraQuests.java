package com.canoestudio.retrofuturecore.compat.dregora;

import java.lang.reflect.Field;
import java.util.List;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

final class DregoraQuests {
    private DregoraQuests() {
    }

    static void retarget() {
        World overworld = DimensionManager.getWorld(0);
        if (overworld == null || !DregoraWorlds.otherWorldType(overworld) || DregoraBiomes.all().length == 0) {
            return;
        }
        try {
            Class<?> api = Class.forName("betterquesting.api.api.QuestingAPI");
            Object key = Class.forName("betterquesting.api.api.ApiReference").getField("QUEST_DB").get(null);
            Object db = api.getMethod("getAPI", Class.forName("betterquesting.api.api.ApiKey")).invoke(null, key);
            int changed = 0;
            for (Object entry : (List<?>) db.getClass().getMethod("getEntries").invoke(db)) {
                Object quest = entry.getClass().getMethod("getValue").invoke(entry);
                Object tasks = quest.getClass().getMethod("getTasks").invoke(quest);
                for (Object t : (List<?>) tasks.getClass().getMethod("getEntries").invoke(tasks)) {
                    Object task = t.getClass().getMethod("getValue").invoke(t);
                    Field biome = field(task.getClass(), "biome");
                    if (biome == null || biome.getType() != String.class) {
                        continue;
                    }
                    String to = DregoraBiomes.replacement((String) biome.get(task));
                    if (to != null) {
                        biome.set(task, to);
                        changed++;
                    }
                }
            }
            RetroFutureCore.LOGGER.info("Dregora: {} biome quest tasks pointed at this world's blight biomes.", changed);
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Dregora: could not point the biome quests at this world's blight biomes.", e);
        }
    }

    private static Field field(Class<?> c, String name) {
        for (; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                // Up the hierarchy.
            }
        }
        return null;
    }
}
