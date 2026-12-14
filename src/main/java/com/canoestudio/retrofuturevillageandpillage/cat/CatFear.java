package com.canoestudio.retrofuturevillageandpillage.cat;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.BlockChest;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;

public final class CatFear {

    private static final double PHANTOM_RANGE = 16.0D;

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !ModConfig.cats.creepersFearCats || !(event.getEntity() instanceof EntityCreeper)) {
            return;
        }
        EntityCreeper creeper = (EntityCreeper) event.getEntity();
        for (EntityAITasks.EntityAITaskEntry entry : creeper.tasks.taskEntries) {
            if (entry.action instanceof AvoidCats) {
                return;
            }
        }
        creeper.tasks.addTask(3, new AvoidCats(creeper));
    }

    static final class AvoidCats extends EntityAIAvoidEntity<EntityCat> {
        AvoidCats(EntityCreeper creeper) {
            super(creeper, EntityCat.class, 6.0F, 1.0D, 1.2D);
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityLiving) || event.getEntityLiving().world.isRemote
                || !ModConfig.cats.phantomsFearCats) {
            return;
        }
        EntityLiving mob = (EntityLiving) event.getEntityLiving();
        if (mob.ticksExisted % 10 != 0 || mob.getAttackTarget() == null || !isPhantom(mob)) {
            return;
        }
        List<EntityCat> cats = mob.world.getEntitiesWithinAABB(EntityCat.class, mob.getEntityBoundingBox().grow(PHANTOM_RANGE));
        if (cats.isEmpty()) {
            return;
        }
        for (EntityCat cat : cats) {
            cat.hiss();
        }
        mob.setAttackTarget(null);
        mob.motionY = Math.max(mob.motionY, 0.3D);
        mob.velocityChanged = true;
    }

    static boolean isPhantom(EntityLiving mob) {
        ResourceLocation id = EntityList.getKey(mob);
        return id != null && "phantom".equals(id.getPath());
    }

    @SubscribeEvent
    public void onChestOpen(PlayerInteractEvent.RightClickBlock event) {
        // A sneaking player is not opening the chest (they are placing on it), as in vanilla.
        if (event.getEntityPlayer().isSneaking()
                || !(event.getWorld().getBlockState(event.getPos()).getBlock() instanceof BlockChest)) {
            return;
        }
        if (catSittingOn(event, event.getPos())) {
            return;
        }
        for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.Plane.HORIZONTAL) {
            BlockPos other = event.getPos().offset(side);
            if (event.getWorld().getBlockState(other).getBlock() == event.getWorld().getBlockState(event.getPos()).getBlock()
                    && catSittingOn(event, other)) {
                return;
            }
        }
    }

    private static boolean catSittingOn(PlayerInteractEvent.RightClickBlock event, BlockPos pos) {
        AxisAlignedBB above = new AxisAlignedBB(pos.getX(), pos.getY() + 1, pos.getZ(), pos.getX() + 1, pos.getY() + 2, pos.getZ() + 1);
        for (EntityCat cat : event.getWorld().getEntitiesWithinAABB(EntityCat.class, above)) {
            if (cat.isSitting()) {
                // Handled, as 1.14's chest is: the click is spent, nothing opens, nothing is placed.
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.util.EnumActionResult.SUCCESS);
                return true;
            }
        }
        return false;
    }
}
