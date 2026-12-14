package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.home.HomeSite;
import com.canoestudio.retrofuturevillageandpillage.job.Employment;
import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;


public final class RefusalHandler {

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getWorld().isRemote || event.getHand() != EnumHand.MAIN_HAND
                || !(event.getTarget() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getTarget();

        // Name tags and spawn eggs do their own thing before trading is ever considered, in both
        // versions. A sleeping villager is BedInteraction's to answer.
        Item held = event.getItemStack().getItem();
        if (held == Items.NAME_TAG || held == Items.SPAWN_EGG || !villager.isEntityAlive()
                || villager.getCustomer() != null || HomeSite.isSleeping(villager)) {
            return;
        }

        if (!villager.isChild() && !Employment.isNitwit(villager) && !Employment.isUnemployed(villager)) {
            return;
        }

        // A villager's own pitch: a little random, and higher for a child.
        float pitch = (villager.getRNG().nextFloat() - villager.getRNG().nextFloat()) * 0.2F
                + (villager.isChild() ? 1.5F : 1.0F);

        villager.world.playSound(null, villager.posX, villager.posY, villager.posZ,
                SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 1.0F, pitch);
        NetworkHandler.sendVillagerShake(villager, 64.0D);
    }
}
