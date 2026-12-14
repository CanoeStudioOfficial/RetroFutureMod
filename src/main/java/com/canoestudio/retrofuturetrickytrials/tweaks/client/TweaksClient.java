package com.canoestudio.retrofuturetrickytrials.tweaks.client;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.tweaks.Tweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import paulscode.sound.SoundSystem;

@SideOnly(Side.CLIENT)
public final class TweaksClient {

    public static final float PISTON_DISTANCE = 8.0F;

    public static volatile int pistonsQuieted;

    private TweaksClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(TweaksClient.class);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.side.isClient() && event.player == Minecraft.getMinecraft().player
                && event.player.isElytraFlying() && event.player.isSprinting() && Tweaks.on(ModConfig.tweaks.elytraEndsSprint)) {
            event.player.setSprinting(false);
        }
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundSourceEvent event) {
        ISound sound = event.getSound();
        if (sound.getAttenuationType() != ISound.AttenuationType.LINEAR || !isPiston(sound.getSoundLocation())
                || !Tweaks.on(ModConfig.tweaks.quietPistons)) {
            return;
        }
        try {
            SoundSystem system = ReflectionHelper.getPrivateValue(SoundManager.class, event.getManager(), "sndSystem", "field_148620_e");
            system.setDistOrRoll(event.getUuid(), Math.max(sound.getVolume(), 1.0F) * PISTON_DISTANCE);
            pistonsQuieted++;
        } catch (RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.debug("Quiet pistons: could not set the distance ({})", e.toString());
        }
    }

    static boolean isPiston(ResourceLocation id) {
        return SoundEvents.BLOCK_PISTON_EXTEND.getSoundName().equals(id) || SoundEvents.BLOCK_PISTON_CONTRACT.getSoundName().equals(id);
    }
}
