package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;

import net.minecraft.entity.ai.EntityAIHarvestFarmland;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import java.util.ArrayList;

public final class FarmWork {

    private static final int PRIORITY = 8;

    private static final double SPEED = 0.6D;

    private FarmWork() {
    }

    public static void sync(EntityVillager villager) {
        if (villager.isChild()) {
            return;
        }

        boolean farmer = isFarmer(villager);
        boolean hasOurs = false;

        // Every farming goal, not just the first: 1.12.2 can hand a villager its own goal again
        // later (it does on growing up and on loading), which would sit beside this one.
        for (EntityAITasks.EntityAITaskEntry entry
                : new ArrayList<EntityAITasks.EntityAITaskEntry>(villager.tasks.taskEntries)) {
            if (entry.action instanceof EntityAIHarvestFarmland) {
                villager.tasks.removeTask(entry.action);
            } else if (entry.action instanceof EntityAIFarm) {
                if (farmer && !hasOurs) {
                    hasOurs = true;
                } else {
                    villager.tasks.removeTask(entry.action);
                }
            }
        }

        if (farmer && !hasOurs) {
            villager.tasks.addTask(PRIORITY, new EntityAIFarm(villager, SPEED));
        }
    }

    public static boolean isFarmer(EntityVillager villager) {
        if (Employment.isUnemployed(villager) || Employment.isNitwit(villager)) {
            return false;
        }

        try {
            VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
            int careerId = VillagerAccess.getCareerId(villager);
            if (profession == null || careerId <= 0) {
                return false;
            }

            VillagerRegistry.VillagerCareer career = profession.getCareer(careerId - 1);
            return career != null && "farmer".equals(career.getName());
        } catch (RuntimeException e) {
            // An out-of-range career, which a mod reassigning professions can cause.
            return false;
        }
    }
}
