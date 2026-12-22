package com.canoestudio.retrofuturenetherupdate.mobs;

import com.canoestudio.retrofuturenetherupdate.ModConfig;

import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 1.16.5's {@code PigEntity.thunderHit}: the zombified piglin keeps the pig's age (a baby pig makes a baby) and never
 * despawns, and on Peaceful the pig only takes the lightning's harm, as any mob does.
 */
public final class PigLightning {

    @SubscribeEvent
    public void struck(EntityStruckByLightningEvent event) {
        if (event.getEntity().getClass() != EntityPig.class || event.getEntity().world.isRemote || event.getEntity().isDead
                || !ModConfig.mobs.enabled || !ModConfig.mobs.pigLightning) {
            return;
        }
        event.setCanceled(true);
        convert((EntityPig) event.getEntity());
    }

    /** @return the zombified piglin, or null on Peaceful */
    public static EntityPigZombie convert(EntityPig pig) {
        if (pig.world.getDifficulty() == EnumDifficulty.PEACEFUL) {
            // Entity.thunderHit, what 1.16.5 calls through super.
            pig.attackEntityFrom(DamageSource.LIGHTNING_BOLT, 5.0F);
            if (!pig.isBurning()) {
                pig.setFire(8);
            }
            return null;
        }
        EntityPigZombie zombie = new EntityPigZombie(pig.world);
        zombie.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
        zombie.setLocationAndAngles(pig.posX, pig.posY, pig.posZ, pig.rotationYaw, pig.rotationPitch);
        zombie.setNoAI(pig.isAIDisabled());
        zombie.setChild(pig.isChild());
        if (pig.hasCustomName()) {
            zombie.setCustomNameTag(pig.getCustomNameTag());
            zombie.setAlwaysRenderNameTag(pig.getAlwaysRenderNameTag());
        }
        zombie.enablePersistence();
        pig.world.spawnEntity(zombie);
        pig.setDead();
        return zombie;
    }
}
