package com.canoestudio.retrofuturetrickytrials.creaking;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntityIllusionIllager;
import net.minecraft.entity.monster.EntityVindicator;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.EntityEntry;

/**
 * 1.21.4: illagers keep 8 blocks from a creaking ({@code AvoidEntityGoal(Creaking.class, 8.0F, walk, sprint)}), at
 * 1.21.11's priorities and speeds: vindicators and Village &amp; Pillage's pillagers 1 (1.0, 1.2), evokers 3 (0.6, 1.0),
 * illusioners 3 (1.0, 1.2).
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class IllagersFleeCreaking {

    private static final ResourceLocation PILLAGER = new ResourceLocation("retrofuturevillageandpillage", "pillager");

    private IllagersFleeCreaking() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !CreakingContent.enabled() || !(event.getEntity() instanceof EntityCreature)) {
            return;
        }
        EntityCreature mob = (EntityCreature) event.getEntity();
        if (mob instanceof EntityVindicator || isPillager(mob)) {
            add(mob, 1, 1.0D, 1.2D);
        } else if (mob instanceof EntityEvoker) {
            add(mob, 3, 0.6D, 1.0D);
        } else if (mob instanceof EntityIllusionIllager) {
            add(mob, 3, 1.0D, 1.2D);
        }
    }

    private static boolean isPillager(EntityCreature mob) {
        EntityEntry entry = EntityRegistry.getEntry(mob.getClass());
        return entry != null && PILLAGER.equals(entry.getRegistryName());
    }

    /** Once per mob: a mob read from disk joins again on every load. */
    static void add(EntityCreature mob, int priority, double walk, double sprint) {
        for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry e : mob.tasks.taskEntries) {
            if (e.action instanceof Avoid) {
                return;
            }
        }
        mob.tasks.addTask(priority, new Avoid(mob, walk, sprint));
    }

    /** 1.21.4's {@code AvoidEntityGoal<Creaking>}. */
    public static final class Avoid extends EntityAIAvoidEntity<EntityCreaking> {
        Avoid(EntityCreature mob, double walk, double sprint) {
            super(mob, EntityCreaking.class, 8.0F, walk, sprint);
        }
    }
}
