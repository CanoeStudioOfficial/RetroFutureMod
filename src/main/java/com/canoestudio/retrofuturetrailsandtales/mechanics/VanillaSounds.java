package com.canoestudio.retrofuturetrailsandtales.mechanics;

import com.canoestudio.retrofuturecore.sound.ModernSounds;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * What 1.19.3 to 1.20.6 changed in the sounds 1.12.2 already has (RetroFutureCore's {@code lookAndFeel.sounds}): doors,
 * trapdoors and fence gates at volume 0.9, the gold and iron pressure plates' pitch ({@link BlockSounds} has their metal
 * sounds), and slimes on the Hostile slider.
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class VanillaSounds {

    private VanillaSounds() {
    }

    public static void init() {
        for (String block : new String[] {"wooden_door", "wooden_trapdoor", "iron_door", "iron_trapdoor", "fence_gate"}) {
            ModernSounds.version("1.19.3").volume(0.9F, "block." + block + ".open", "block." + block + ".close");
        }
        ModernSounds.version("1.20.2").entityCategory(EntitySlime.class, SoundCategory.HOSTILE);
    }

    /** 1.19.3's {@code block.metal_pressure_plate.click_on} and {@code click_off} (1.12.2: 0.9 and 0.75). */
    @SubscribeEvent
    public static void onSound(PlaySoundAtEntityEvent event) {
        SoundEvent sound = event.getSound();
        if (sound == SoundEvents.BLOCK_METAL_PRESSPLATE_CLICK_ON && event.getPitch() == 0.90000004F && ModernSounds.on()) {
            event.setPitch(0.75F);
        } else if (sound == SoundEvents.BLOCK_METAL_PRESSPLATE_CLICK_OFF && event.getPitch() == 0.75F && ModernSounds.on()) {
            event.setPitch(0.65F);
        }
    }
}
