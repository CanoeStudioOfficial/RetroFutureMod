package com.canoestudio.retrofuturenetherupdate.changes;

import com.canoestudio.retrofuturecore.sound.ModernSounds;
import com.canoestudio.retrofuturecore.sound.ModernSounds.Entry;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * What 1.16 changed in the sounds 1.12.2 already has (RetroFutureCore's {@code lookAndFeel.sounds}): rain falls and sounds
 * evenly around you and is heard with Minimal particles, the smallest slimes are heard (1.12.2 lists no file for them)
 * and the smallest slimes and magma cubes jump at a higher pitch, a snow golem throws at a lower one, and a nether
 * portal's trigger and travel sounds follow the Ambient slider.
 */
@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class VanillaSounds {

    /** {@code Slime.getSoundPitch}: 1.4 for the smallest, 0.8 for the others (1.12.2: 0.8 for all). */
    public static final float TINY_JUMP = 1.4F / 0.8F;
    /** {@code EntitySlime.getSoundVolume} of size 1. */
    private static final float TINY_VOLUME = 0.4F;
    /** 1.12.2 plays 1 / (0.8 to 1.2), 1.16 0.4 / (0.8 to 1.2). */
    public static final float SNOWBALL = 0.4F;

    private VanillaSounds() {
    }

    public static void init() {
        ModernSounds.use(ModernSounds.Rule.EVEN_RAIN);
        Entry[] small = new Entry[5];
        for (int i = 0; i < small.length; i++) {
            small[i] = ModernSounds.entry("mob/slime/small" + (i + 1));
        }
        ModernSounds.version("1.16")
                .entries("entity.small_slime.jump", small)
                .entries("entity.small_slime.squish", small)
                .category(SoundCategory.MASTER, SoundCategory.AMBIENT, "block.portal.trigger", "block.portal.travel");
    }

    @SubscribeEvent
    public static void onSound(PlaySoundAtEntityEvent event) {
        SoundEvent sound = event.getSound();
        if (sound == SoundEvents.ENTITY_SMALL_SLIME_JUMP || sound == SoundEvents.ENTITY_MAGMACUBE_JUMP && event.getVolume() == TINY_VOLUME) {
            if (ModernSounds.on()) {
                event.setPitch(event.getPitch() * TINY_JUMP);
            }
        } else if (sound == SoundEvents.ENTITY_SNOWMAN_SHOOT && ModernSounds.on()) {
            event.setPitch(event.getPitch() * SNOWBALL);
        }
    }
}
