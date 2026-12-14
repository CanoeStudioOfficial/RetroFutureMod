package com.canoestudio.retrofuturecore.mechanics;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class CooldownInteract {

    private CooldownInteract() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void entity(PlayerInteractEvent.EntityInteract event) {
        if (onCooldown(event)) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.PASS);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void entityAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (onCooldown(event)) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.PASS);
        }
    }

    private static boolean onCooldown(PlayerInteractEvent event) {
        ItemStack stack = event.getItemStack();
        return !stack.isEmpty() && event.getEntityPlayer().getCooldownTracker().hasCooldown(stack.getItem())
                && Presentation.installedNewest().isAtLeast("26.4");
    }
}
