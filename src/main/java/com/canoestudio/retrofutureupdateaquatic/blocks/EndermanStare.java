package com.canoestudio.retrofutureupdateaquatic.blocks;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.google.common.base.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class EndermanStare {

    @Nullable
    private static Class<?> vanillaTask;
    private static Method teleportRandomly;
    private static Method teleportToEntity;
    private static boolean broken;

    private EndermanStare() {
    }

    @SubscribeEvent
    public static void join(EntityJoinWorldEvent event) {
        if (broken || event.getWorld().isRemote || !(event.getEntity() instanceof EntityEnderman)
                || BlocksContent.carvedPumpkin() == null || !lookUp()) {
            return;
        }
        EntityEnderman enderman = (EntityEnderman) event.getEntity();
        EntityAITasks tasks = enderman.targetTasks;
        List<EntityAITasks.EntityAITaskEntry> entries = new ArrayList<EntityAITasks.EntityAITaskEntry>(tasks.taskEntries);
        boolean found = false;
        for (EntityAITasks.EntityAITaskEntry entry : entries) {
            found |= entry.action.getClass() == vanillaTask;
        }
        if (!found) {
            return;
        }
        for (EntityAITasks.EntityAITaskEntry entry : entries) {
            tasks.removeTask(entry.action);
        }
        for (EntityAITasks.EntityAITaskEntry entry : entries) {
            EntityAIBase action = entry.action.getClass() == vanillaTask ? new FindPlayer(enderman) : entry.action;
            tasks.addTask(entry.priority, action);
        }
    }

    private static boolean lookUp() {
        if (vanillaTask != null) {
            return true;
        }
        try {
            vanillaTask = Class.forName("net.minecraft.entity.monster.EntityEnderman$AIFindPlayer", false,
                    EntityEnderman.class.getClassLoader());
            teleportRandomly = ReflectionHelper.findMethod(EntityEnderman.class, "teleportRandomly", "func_70820_n");
            teleportToEntity = ReflectionHelper.findMethod(EntityEnderman.class, "teleportToEntity", "func_70816_c", Entity.class);
            return true;
        } catch (Throwable t) {
            broken = true;
            vanillaTask = null;
            RetroFutureUpdateAquatic.LOGGER.error("Could not find the enderman's stare task; endermen are still calmed by a plain pumpkin.", t);
            return false;
        }
    }

    @Nullable
    private static Item mask() {
        BlockCarvedPumpkin carved = BlocksContent.carvedPumpkin();
        return carved == null ? null : Item.getItemFromBlock(carved);
    }

    public static boolean shouldAttackPlayer(EntityEnderman enderman, EntityPlayer player) {
        ItemStack head = player.inventory.armorInventory.get(3);
        if (head.getItem() == mask()) {
            return false;
        }
        Vec3d look = player.getLook(1.0F).normalize();
        Vec3d toEyes = new Vec3d(enderman.posX - player.posX,
                enderman.getEntityBoundingBox().minY + (double) enderman.getEyeHeight() - (player.posY + (double) player.getEyeHeight()),
                enderman.posZ - player.posZ);
        double distance = toEyes.length();
        toEyes = toEyes.normalize();
        double dot = look.dotProduct(toEyes);
        return dot > 1.0D - 0.025D / distance && player.canEntityBeSeen(enderman);
    }

    private static boolean teleport(Method method, EntityEnderman enderman, Object... args) {
        try {
            return (Boolean) method.invoke(enderman, args);
        } catch (Exception e) {
            RetroFutureUpdateAquatic.LOGGER.error("Enderman teleport failed", e);
            return false;
        }
    }

    static final class FindPlayer extends EntityAINearestAttackableTarget<EntityPlayer> {

        private final EntityEnderman enderman;
        @Nullable
        private EntityPlayer player;
        private int aggroTime;
        private int teleportTime;

        FindPlayer(EntityEnderman enderman) {
            super(enderman, EntityPlayer.class, false);
            this.enderman = enderman;
        }

        @Override
        public boolean shouldExecute() {
            double range = this.getTargetDistance();
            this.player = this.enderman.world.getNearestAttackablePlayer(this.enderman.posX, this.enderman.posY, this.enderman.posZ,
                    range, range, null, new Predicate<EntityPlayer>() {
                        @Override
                        public boolean apply(@Nullable EntityPlayer candidate) {
                            return candidate != null && shouldAttackPlayer(FindPlayer.this.enderman, candidate);
                        }
                    });
            return this.player != null;
        }

        @Override
        public void startExecuting() {
            this.aggroTime = 5;
            this.teleportTime = 0;
        }

        @Override
        public void resetTask() {
            this.player = null;
            super.resetTask();
        }

        @Override
        public boolean shouldContinueExecuting() {
            if (this.player != null) {
                if (!shouldAttackPlayer(this.enderman, this.player)) {
                    return false;
                }
                this.enderman.faceEntity(this.player, 10.0F, 10.0F);
                return true;
            }
            EntityPlayer target = this.targetEntity;
            return target != null && target.isEntityAlive() && !target.isSpectator() && !target.getIsInvulnerable()
                    && !this.enderman.isOnSameTeam(target) || super.shouldContinueExecuting();
        }

        @Override
        public void updateTask() {
            if (this.player != null) {
                if (--this.aggroTime <= 0) {
                    this.targetEntity = this.player;
                    this.player = null;
                    super.startExecuting();
                }
                return;
            }
            EntityPlayer target = this.targetEntity;
            if (target != null && !this.enderman.isRiding()) {
                if (shouldAttackPlayer(this.enderman, target)) {
                    if (target.getDistanceSq(this.enderman) < 16.0D) {
                        teleport(teleportRandomly, this.enderman);
                    }
                    this.teleportTime = 0;
                } else if (target.getDistanceSq(this.enderman) > 256.0D && this.teleportTime++ >= 30
                        && teleport(teleportToEntity, this.enderman, target)) {
                    this.teleportTime = 0;
                }
            }
            super.updateTask();
        }
    }
}
