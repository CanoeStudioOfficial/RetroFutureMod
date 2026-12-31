package com.canoestudio.retrofuturegamedrops.changes;

import com.canoestudio.retrofuturecore.sound.ModernSounds;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * What 26.1 to 26.4 changed in the sounds 1.12.2 already has (RetroFutureCore's {@code lookAndFeel.sounds}): ender chests,
 * chickens and their steps are quieter, so is fire put out, and dyeing a pet's collar has a sound.
 */
@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class VanillaSounds {

    public static SoundEvent dye;

    private VanillaSounds() {
    }

    public static void init() {
        ModernSounds.version("26.1")
                .volume(0.7F, "block.enderchest.open", "block.enderchest.close")
                .volume(0.8F, "entity.chicken.ambient")
                .volume(0.5F, "entity.chicken.step");
        // 0.5 in 26.4, whose file is 1 dB louder than 1.12.2's.
        ModernSounds.version("26.4").entries("block.fire.extinguish", ModernSounds.entry("random/fizz", 0.55F, 1.85F, 1),
                ModernSounds.entry("random/fizz", 0.55F, 1.95F, 3), ModernSounds.entry("random/fizz", 0.55F, 2.0F, 10));
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        ResourceLocation id = new ResourceLocation(RetroFutureGameDrops.MOD_ID, "item.dye.use");
        dye = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(dye);
    }

    /** 26.4's {@code Wolf.mobInteract} and {@code Cat.mobInteract}. The collar is dyed after this event. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDye(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        Entity target = event.getTarget();
        if (event.getWorld().isRemote || stack.getItem() != Items.DYE || !(target instanceof EntityTameable)
                || !((EntityTameable) target).isOwner(event.getEntityPlayer()) || !ModernSounds.on()) {
            return;
        }
        EnumDyeColor collar = collar((EntityTameable) target);
        if (collar != null && collar != EnumDyeColor.byDyeDamage(stack.getMetadata())) {
            target.world.playSound(null, target.posX, target.posY, target.posZ, dye, SoundCategory.PLAYERS, 1.0F, 1.0F);
        }
    }

    /** @return the collar of a tamed wolf, or of Village &amp; Pillage's cat (by name: that mod is optional) */
    @Nullable
    private static EnumDyeColor collar(EntityTameable pet) {
        if (!pet.isTamed()) {
            return null;
        }
        if (pet instanceof EntityWolf) {
            return ((EntityWolf) pet).getCollarColor();
        }
        if (pet.getClass().getName().startsWith("com.canoestudio.")) {
            try {
                return (EnumDyeColor) pet.getClass().getMethod("getCollarColor").invoke(pet);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }
}
