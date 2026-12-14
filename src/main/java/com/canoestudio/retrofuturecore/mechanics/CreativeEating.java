package com.canoestudio.retrofuturecore.mechanics;

import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class CreativeEating {

    public static boolean active() {
        return Presentation.installedNewest().isAtLeast("1.15");
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void use(PlayerInteractEvent.RightClickItem event) {
        EntityPlayer player = event.getEntityPlayer();
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ItemFood) || !player.capabilities.disableDamage || player.isSpectator() || !active()) {
            return;
        }
        if (player.canEat(false)) {
            return; // vanilla starts it already
        }
        player.setActiveHand(event.getHand());
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void finish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        ItemStack before = event.getItem();
        if (!player.capabilities.isCreativeMode || !(before.getItem() instanceof ItemFood) || !active()) {
            return;
        }
        event.setResultStack(before.copy());
    }

    public static ItemStack kept(EntityPlayer player, ItemStack before, ItemStack after) {
        LivingEntityUseItemEvent.Finish event = new LivingEntityUseItemEvent.Finish(player, before, 0, after);
        new CreativeEating().finish(event);
        return event.getResultStack();
    }
}
