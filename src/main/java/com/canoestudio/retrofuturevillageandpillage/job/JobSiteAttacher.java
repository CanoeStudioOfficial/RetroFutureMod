package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class JobSiteAttacher {

    private static final int PRIORITY = 8;

    private static final int SLEEP_PRIORITY = 3;

    private static final int MATE_PRIORITY = 6;

    private static final int GATHER_PRIORITY = 7;

    private static final int PLAY_PRIORITY = 8;

    private static final int PANIC_PRIORITY = 1;

    private static final int RAID_PRIORITY = 2;

    private static final int DOOR_PRIORITY = 4;

    @SubscribeEvent
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        if (!ModConfig.jobs.enabled) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();

        try {
            if (!hasWorkGoal(villager)) {
                villager.tasks.addTask(PRIORITY, new EntityAIWorkAtSite(villager));
            }

            // Above going to work and below fleeing, which is the order 1.14 puts them in: a
            // villager stops working to go to bed, and gets out of bed for a zombie.
            if (ModConfig.homes.enabled && ModConfig.homes.sleepAtNight && !hasSleepGoal(villager)) {
                villager.tasks.addTask(SLEEP_PRIORITY,
                        new com.canoestudio.retrofuturevillageandpillage.home.EntityAISleep(villager));
                removeMoveIndoors(villager);
            }

            // A villager with no bed waits indoors instead, in sleep's place.
            if (ModConfig.homes.enabled && ModConfig.homes.sleepAtNight && !hasGoal(villager,
                    com.canoestudio.retrofuturevillageandpillage.home.EntityAIShelterAtNight.class)) {
                villager.tasks.addTask(SLEEP_PRIORITY,
                        new com.canoestudio.retrofuturevillageandpillage.home.EntityAIShelterAtNight(villager));
            }

            // Panic outranks everything here, sleep included: a villager that is hurt or sees a
            // zombie gets up and runs.
            if (ModConfig.homes.enabled && !hasGoal(villager,
                    com.canoestudio.retrofuturevillageandpillage.home.EntityAIVillagerPanic.class)) {
                removeVanillaFleeing(villager);
                villager.tasks.addTask(PANIC_PRIORITY,
                        new com.canoestudio.retrofuturevillageandpillage.home.EntityAIVillagerPanic(villager));
            }

            if (ModConfig.homes.enabled && ModConfig.homes.bedsForBreeding
                    && !hasBreedGoal(villager)) {
                replaceMatingGoal(villager);
            }

            if (ModConfig.homes.enabled && ModConfig.homes.gatherAtBell && !hasGoal(villager,
                    com.canoestudio.retrofuturevillageandpillage.home.EntityAIGatherAtBell.class)) {
                villager.tasks.addTask(GATHER_PRIORITY,
                        new com.canoestudio.retrofuturevillageandpillage.home.EntityAIGatherAtBell(villager));
            }

            if (ModConfig.homes.enabled && ModConfig.homes.babiesPlay && !hasGoal(villager,
                    com.canoestudio.retrofuturevillageandpillage.home.EntityAIBabyPlay.class)) {
                removeVanillaPlay(villager);
                villager.tasks.addTask(PLAY_PRIORITY,
                        new com.canoestudio.retrofuturevillageandpillage.home.EntityAIBabyPlay(villager));
            }

            // Below panic and above sleep: a raid gets a villager out of bed, a pillager in its path
            // still sends it running. Hiding from a bell works without homes, under any roof.
            if (!hasGoal(villager, com.canoestudio.retrofuturevillageandpillage.raid.EntityAIRaidResponse.class)) {
                villager.tasks.addTask(RAID_PRIORITY,
                        new com.canoestudio.retrofuturevillageandpillage.raid.EntityAIRaidResponse(villager));
            }

            if (!hasGoal(villager, com.canoestudio.retrofuturevillageandpillage.raid.EntityAIGiveHeroGifts.class)) {
                villager.tasks.addTask(GATHER_PRIORITY,
                        new com.canoestudio.retrofuturevillageandpillage.raid.EntityAIGiveHeroGifts(villager));
            }

            // Older versions raised this permanently, which made every path a villager computed -
            // wandering, fleeing, going indoors - search a far larger volume. See WorkPathing.
            WorkPathing.removeStale(villager);
            useModernDoors(villager);
            removeStayNearVillage(villager);
            allowDoors(villager);
        } catch (RuntimeException e) {
            // A villager that never walks to work still trades; the gate fails open for it.
            RetroFutureVillageAndPillage.LOGGER.error("Could not add the work goal to a villager.", e);
        }
    }

    private void useModernDoors(EntityVillager villager) {
        if (hasGoal(villager, com.canoestudio.retrofuturevillageandpillage.home.EntityAIInteractWithDoors.class)) {
            return;
        }
        for (EntityAITasks.EntityAITaskEntry entry :
                new java.util.ArrayList<EntityAITasks.EntityAITaskEntry>(villager.tasks.taskEntries)) {
            if (entry.action instanceof net.minecraft.entity.ai.EntityAIOpenDoor
                    || entry.action instanceof net.minecraft.entity.ai.EntityAIRestrictOpenDoor) {
                villager.tasks.removeTask(entry.action);
            }
        }
        villager.tasks.addTask(DOOR_PRIORITY, new com.canoestudio.retrofuturevillageandpillage.home.EntityAIInteractWithDoors(villager));
    }

    private void removeStayNearVillage(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry :
                new java.util.ArrayList<EntityAITasks.EntityAITaskEntry>(villager.tasks.taskEntries)) {
            if (entry.action instanceof net.minecraft.entity.ai.EntityAIMoveTowardsRestriction) {
                villager.tasks.removeTask(entry.action);
            }
        }
    }

    private void allowDoors(EntityVillager villager) {
        if (villager.getNavigator() instanceof PathNavigateGround) {
            PathNavigateGround navigator = (PathNavigateGround) villager.getNavigator();
            navigator.setEnterDoors(true);
            navigator.setBreakDoors(true);
        }
    }

    private void removeMoveIndoors(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry :
                new java.util.ArrayList<EntityAITasks.EntityAITaskEntry>(villager.tasks.taskEntries)) {

            if (entry.action instanceof net.minecraft.entity.ai.EntityAIMoveIndoors) {
                villager.tasks.removeTask(entry.action);
            }
        }
    }

    private void removeVanillaPlay(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry :
                new java.util.ArrayList<EntityAITasks.EntityAITaskEntry>(villager.tasks.taskEntries)) {

            if (entry.action instanceof net.minecraft.entity.ai.EntityAIPlay) {
                villager.tasks.removeTask(entry.action);
            }
        }
    }

    private void replaceMatingGoal(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry :
                new java.util.ArrayList<EntityAITasks.EntityAITaskEntry>(villager.tasks.taskEntries)) {

            if (entry.action instanceof net.minecraft.entity.ai.EntityAIVillagerMate) {
                villager.tasks.removeTask(entry.action);
            }
        }

        villager.tasks.addTask(MATE_PRIORITY,
                new com.canoestudio.retrofuturevillageandpillage.home.EntityAIBreedOnBeds(villager));
    }

    private boolean hasBreedGoal(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
            if (entry.action instanceof com.canoestudio.retrofuturevillageandpillage.home.EntityAIBreedOnBeds) {
                return true;
            }
        }
        return false;
    }

    private void removeVanillaFleeing(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry :
                new java.util.ArrayList<EntityAITasks.EntityAITaskEntry>(villager.tasks.taskEntries)) {

            if (entry.action instanceof net.minecraft.entity.ai.EntityAIAvoidEntity) {
                villager.tasks.removeTask(entry.action);
            }
        }
    }

    private boolean hasGoal(EntityVillager villager, Class<?> type) {
        for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
            if (type.isInstance(entry.action)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasSleepGoal(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
            if (entry.action instanceof com.canoestudio.retrofuturevillageandpillage.home.EntityAISleep) {
                return true;
            }
        }
        return false;
    }

    private boolean hasWorkGoal(EntityVillager villager) {
        for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
            if (entry.action instanceof EntityAIWorkAtSite) {
                return true;
            }
        }
        return false;
    }
}
