package com.canoestudio.retrofuturevillageandpillage.fox;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class FoxEvents {

    @Nullable
    private static Entity pricking;

    private static boolean spawnsChecked;

    private FoxEvents() {
    }

    static void hurtByThorns(Entity entity) {
        pricking = entity;
        try {
            entity.attackEntityFrom(BlockSweetBerryBush.THORNS, 1.0F);
        } finally {
            pricking = null;
        }
    }

    @SubscribeEvent
    public static void onSound(PlaySoundAtEntityEvent event) {
        if (pricking != null && event.getSound() == SoundEvents.ENTITY_PLAYER_HURT) {
            event.setSound(FoxContent.sound("thorns"));
        }
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        if (!spawnsChecked && !event.getWorld().isRemote) {
            spawnsChecked = true;
            FoxContent.removeDuplicateSpawns();
        }
    }
}
