package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturecore.sound.ModernSounds;
import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * What 1.21 to 1.21.11 changed in the sounds 1.12.2 already has (RetroFutureCore's {@code lookAndFeel.sounds}).
 *
 * <p>Mojang's later files of these sounds are the same recordings, only quieter; each number is the later file's
 * strength against 1.12.2's, measured sample against sample.
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class VanillaSounds {

    private static SoundEvent untied;
    private static SoundEvent zombieHorseAngry;

    private VanillaSounds() {
    }

    /** From pre-init, before the sound registry event. */
    public static void preInit() {
        untied = Content.sound("item.lead.untied");
        zombieHorseAngry = Content.sound("entity.zombie_horse.angry");
        ModernSounds.use(ModernSounds.Rule.RAIN_RADIUS);
        ModernSounds.version("1.21").when(() -> Tweaks.on(ModConfig.tweaks.quietPistons))
                .file(0.6087F, "tile/piston/in").file(0.6037F, "tile/piston/out");
        ModernSounds.version("1.21.2")
                .file(0.8628F, "dig/sand1").file(0.8709F, "dig/sand2").file(0.8640F, "dig/sand3").file(0.8516F, "dig/sand4")
                .file(0.9076F, "note/xylobone");
        ModernSounds.version("1.21.5")
                .file(0.2015F, "dig/grass1").file(0.1594F, "dig/grass2").file(0.2331F, "dig/grass3").file(0.1763F, "dig/grass4")
                .category(SoundCategory.BLOCKS, SoundCategory.AMBIENT, "block.water.ambient", "block.lava.ambient", "block.lava.pop");
        ModernSounds.version("1.21.6")
                .file(0.4569F, "dig/gravel1").file(0.4713F, "dig/gravel2").file(0.4527F, "dig/gravel3").file(0.4539F, "dig/gravel4")
                .file(0.3480F, "step/gravel1").file(0.3491F, "step/gravel2").file(0.3585F, "step/gravel3").file(0.3514F, "step/gravel4")
                .volume(1.0F, "entity.guardian.ambient");
        ModernSounds.version("1.21.9")
                .file(0.4190F, "block/chest/open").file(0.6363F, "block/chest/close").file(0.5755F, "block/chest/close2")
                .file(0.5734F, "block/chest/close3")
                .distance(12, "block.chest.open", "block.chest.close");
        ModernSounds.version("1.21.11").volume(0.5F, "block.anvil.destroy", "block.anvil.land", "block.anvil.place", "block.anvil.use");
    }

    /** 1.21.11's {@code ZombieHorse.getAngrySound}; null, 1.12.2's silence, with the newer sounds off. */
    @Nullable
    public static SoundEvent zombieHorseAngry() {
        return ModernSounds.on() ? zombieHorseAngry : null;
    }

    @SubscribeEvent
    public static void onSound(PlaySoundAtEntityEvent event) {
        SoundEvent sound = event.getSound();
        if (sound == SoundEvents.ENTITY_ENDEREYE_LAUNCH) {
            // 1.21: a thrown eye of ender at full volume.
            if (event.getVolume() == 0.5F && ModernSounds.on()) {
                event.setVolume(1.0F);
            }
        } else if (sound == SoundEvents.ENTITY_LEASHKNOT_BREAK && ModernSounds.on()) {
            event.setSound(untied);
        } else if (sound == SoundEvents.ENCHANT_THORNS_HIT && event.getEntity() instanceof EntityPlayer && event.getEntity().world.isRemote
                && ModernSounds.on()) {
            event.setPitch(1.0F);
        }
    }

    /** 1.21.6's {@code Entity.interact}: taking your lead off a mob. 1.12.2 does that right after this event. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUntie(PlayerInteractEvent.EntityInteract event) {
        if (event.getWorld().isRemote || !(event.getTarget() instanceof EntityLiving) || !ModernSounds.on()) {
            return;
        }
        EntityLiving mob = (EntityLiving) event.getTarget();
        if (mob.isEntityAlive() && mob.getLeashed() && mob.getLeashHolder() == event.getEntityPlayer()) {
            mob.playSound(untied, 1.0F, 1.0F);
        }
    }

    /**
     * 1.21.5's {@code LivingEntity.playSecondaryHurtSound}: everyone near hears Thorns hit back. In 1.12.2 each client
     * plays it, and of those only a hurt player's own client is let through, so that player is left out here.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingDamageEvent event) {
        EntityLivingBase hurt = event.getEntityLiving();
        if (hurt.world.isRemote || !(event.getSource() instanceof EntityDamageSource)
                || !((EntityDamageSource) event.getSource()).getIsThornsDamage()
                // Damage added inside the moment of safety after a hit makes no sound.
                || hurt.hurtResistantTime != hurt.maxHurtResistantTime || !ModernSounds.on()) {
            return;
        }
        EntityPlayer player = hurt instanceof EntityPlayer ? (EntityPlayer) hurt : null;
        hurt.world.playSound(player, hurt.posX, hurt.posY, hurt.posZ, SoundEvents.ENCHANT_THORNS_HIT,
                player != null ? SoundCategory.PLAYERS : SoundCategory.HOSTILE, 1.0F, 1.0F);
    }
}
