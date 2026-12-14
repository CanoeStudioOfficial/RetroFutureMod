package com.canoestudio.retrofuturenetherupdate.piglin;

import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class BastionMobs {

    private BastionMobs() {
    }

    @Nullable
    public static EntityLiving spawn(World world, BlockPos at, float yaw, String template) {
        if (!PiglinContent.enabled() || world.isRemote) {
            return null;
        }
        EntityLiving mob;
        switch (template) {
            case "crossbow_piglin":
            case "sword_piglin": {
                EntityPiglin piglin = new EntityPiglin(world);
                piglin.structureSpawn = true;
                piglin.setCannotHunt(true);
                Item crossbow = Crossbows.item();
                Item weapon = "crossbow_piglin".equals(template) && crossbow != null ? crossbow : Items.GOLDEN_SWORD;
                piglin.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(weapon));
                mob = piglin;
                break;
            }
            case "melee_piglin":
            case "melee_piglin_always":
                mob = new EntityPiglinBrute(world);
                break;
            default:
                return null;
        }
        mob.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0.0F);
        mob.enablePersistence();
        mob.onInitialSpawn(world.getDifficultyForLocation(at), null);
        world.spawnEntity(mob);
        return mob;
    }
}
