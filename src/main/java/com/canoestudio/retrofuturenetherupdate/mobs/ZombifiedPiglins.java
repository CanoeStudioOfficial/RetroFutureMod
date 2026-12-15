package com.canoestudio.retrofuturenetherupdate.mobs;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;

public final class ZombifiedPiglins {

    private static final Field ANGER_LEVEL = ReflectionHelper.findField(EntityPigZombie.class, "angerLevel", "field_70837_d");
    private static final Field ANGER_TARGET = ReflectionHelper.findField(EntityPigZombie.class, "angerTargetUUID", "field_175459_bn");
    private static final Field ATTACKING_PLAYER = ReflectionHelper.findField(EntityLivingBase.class, "attackingPlayer", "field_70717_bb");
    private static final Field RECENTLY_HIT = ReflectionHelper.findField(EntityLivingBase.class, "recentlyHit", "field_70718_bc");

    @SubscribeEvent
    public void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof EntityPigZombie) {
            event.addCapability(Anger.KEY, new Anger.Provider());
        }
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityPigZombie)) {
            return;
        }
        EntityPigZombie pigman = (EntityPigZombie) event.getEntity();
        Anger anger = Anger.of(pigman);
        if (anger == null || anger.installed) {
            return;
        }
        anger.installed = true;
        install(pigman, anger);
        migrate(pigman, anger);
    }

    static void install(final EntityPigZombie pigman, final Anger anger) {
        List<EntityAIBase> vanilla = new ArrayList<EntityAIBase>();
        for (EntityAITasks.EntityAITaskEntry entry : pigman.targetTasks.taskEntries) {
            if (entry.action.getClass().getEnclosingClass() == EntityPigZombie.class) {
                vanilla.add(entry.action);
            }
        }
        for (EntityAIBase task : vanilla) {
            pigman.targetTasks.removeTask(task);
        }
        pigman.targetTasks.addTask(1, new HurtByTargetGoal(pigman));
        pigman.targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityPlayer>(pigman, EntityPlayer.class, 10, true, false,
                new com.google.common.base.Predicate<EntityPlayer>() {
                    @Override
                    public boolean apply(EntityPlayer player) {
                        return anger.isAngryAt(player);
                    }
                }));
        pigman.targetTasks.addTask(3, new ResetAngerGoal(pigman, true));
        pigman.setPathPriority(PathNodeType.LAVA, 8.0F);
    }

    private static void migrate(EntityPigZombie pigman, Anger anger) {
        try {
            int level = ANGER_LEVEL.getInt(pigman);
            UUID old = (UUID) ANGER_TARGET.get(pigman);
            if (level > 0 && old != null && anger.target == null && anger.remaining == 0) {
                anger.target = old;
                anger.remaining = level;
            }
            if (level != 0) {
                ANGER_LEVEL.setInt(pigman, 0);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SubscribeEvent
    public void update(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPigZombie) || event.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPigZombie pigman = (EntityPigZombie) event.getEntityLiving();
        Anger anger = Anger.of(pigman);
        if (anger == null) {
            return;
        }
        try {
            // Vanilla's counter is never set (patch P1) but its updateAITasks counts it down while we say angry.
            if (ANGER_LEVEL.getInt(pigman) != 0) {
                ANGER_LEVEL.setInt(pigman, 0);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        // 1.16 runs this in serverAiStep, which a pigman without AI or dying never reaches.
        if (pigman.isAIDisabled() || pigman.getHealth() <= 0.0F) {
            return;
        }
        tick(pigman, anger);
    }

    static void tick(EntityPigZombie pigman, Anger anger) {
        if (anger.isAngry() && anger.firstSoundIn > 0 && --anger.firstSoundIn == 0) {
            playAngerSound(pigman);
        }
        updatePersistentAnger(pigman, anger);
        if (pigman.getAttackTarget() != null) {
            maybeAlertOthers(pigman, anger);
        }
        if (anger.isAngry()) {
            setRecentlyHit(pigman, null, false);
        }
    }

    static void updatePersistentAnger(EntityPigZombie pigman, Anger anger) {
        EntityLivingBase target = pigman.getAttackTarget();
        UUID id = anger.target;
        if ((target == null || target.getHealth() <= 0.0F) && id != null
                && ((WorldServer) pigman.world).getEntityFromUuid(id) instanceof EntityLiving) {
            calmDown(pigman, anger);
            return;
        }
        if (target != null && !Objects.equals(id, target.getUniqueID())) {
            anger.target = target.getUniqueID();
            startAngerTimer(pigman, anger);
        }
        if (anger.remaining > 0 && !(target instanceof EntityPlayer)) {
            if (--anger.remaining == 0) {
                calmDown(pigman, anger);
            }
        }
    }

    static void startAngerTimer(EntityPigZombie pigman, Anger anger) {
        anger.remaining = range(pigman.getRNG(), 400, 780);
    }

    private static void calmDown(EntityPigZombie pigman, Anger anger) {
        EntityLivingBase hit = NeutralMobs.freshHit(pigman);
        stopBeingAngry(pigman, anger);
        if (hit != null) {
            pigman.setRevengeTarget(hit);
        }
    }

    static void stopBeingAngry(EntityPigZombie pigman, Anger anger) {
        pigman.setRevengeTarget(null);
        anger.target = null;
        pigman.setAttackTarget(null);
        anger.remaining = 0;
    }

    private static void maybeAlertOthers(EntityPigZombie pigman, Anger anger) {
        if (anger.alertIn > 0) {
            --anger.alertIn;
            return;
        }
        if (pigman.getEntitySenses().canSee(pigman.getAttackTarget())) {
            alertOthers(pigman);
        }
        anger.alertIn = range(pigman.getRNG(), 80, 120);
    }

    static void alertOthers(EntityPigZombie pigman) {
        EntityLivingBase target = pigman.getAttackTarget();
        double range = pigman.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).getAttributeValue();
        AxisAlignedBB box = new AxisAlignedBB(pigman.posX, pigman.posY, pigman.posZ, pigman.posX + 1.0D, pigman.posY + 1.0D,
                pigman.posZ + 1.0D).grow(range, 10.0D, range);
        for (EntityPigZombie other : pigman.world.getEntitiesWithinAABB(EntityPigZombie.class, box)) {
            if (other != pigman && other.getAttackTarget() == null && !other.isOnSameTeam(target)) {
                other.setAttackTarget(target);
            }
        }
    }

    private static void playAngerSound(EntityPigZombie pigman) {
        Random rand = pigman.getRNG();
        float pitch = (rand.nextFloat() - rand.nextFloat()) * 0.2F + (pigman.isChild() ? 1.5F : 1.0F);
        pigman.playSound(MobsContent.ANGRY, 2.0F, pitch * 1.8F);
    }

    @SubscribeEvent
    public void setTarget(LivingSetAttackTargetEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPigZombie) || event.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPigZombie pigman = (EntityPigZombie) event.getEntityLiving();
        Anger anger = Anger.of(pigman);
        if (anger == null) {
            return;
        }
        EntityLivingBase target = event.getTarget();
        if (anger.knownTarget == null && target != null) {
            anger.firstSoundIn = range(pigman.getRNG(), 0, 20);
            anger.alertIn = range(pigman.getRNG(), 80, 120);
        }
        if (target instanceof EntityPlayer) {
            setRecentlyHit(pigman, (EntityPlayer) target, true);
        }
        anger.knownTarget = target;
    }

    private static void setRecentlyHit(EntityPigZombie pigman, EntityPlayer player, boolean withPlayer) {
        try {
            if (withPlayer) {
                ATTACKING_PLAYER.set(pigman, player);
            }
            RECENTLY_HIT.setInt(pigman, pigman.ticksExisted);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void playerDied(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        if (com.canoestudio.retrofuturenetherupdate.common.AngerGameRules.forgiveDeadPlayers(player.world)) {
            forgive(player);
        }
    }

    static void forgive(EntityPlayer player) {
        AxisAlignedBB box = new AxisAlignedBB(new BlockPos(player)).grow(32.0D, 10.0D, 32.0D);
        for (EntityPigZombie pigman : player.world.getEntitiesWithinAABB(EntityPigZombie.class, box)) {
            Anger anger = Anger.of(pigman);
            if (anger != null && player.getUniqueID().equals(anger.target)) {
                stopBeingAngry(pigman, anger);
            }
        }
    }

    @SubscribeEvent
    public void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntityLiving() instanceof EntityPigZombie
                && com.canoestudio.retrofuturenetherupdate.fungus.FungusContent.wart(event.getWorld(),
                        new BlockPos(event.getX(), event.getY(), event.getZ()).down()) == Blocks.NETHER_WART_BLOCK) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static int range(Random rand, int min, int max) {
        return min + rand.nextInt(max - min + 1);
    }
}
