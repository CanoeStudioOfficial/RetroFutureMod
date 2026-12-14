package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraftforge.client.event.sound.SoundSetupEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import paulscode.sound.SoundSystemConfig;

@SideOnly(Side.CLIENT)
public final class SoundChannels {

    public static final int NORMAL = 247;
    public static final int STREAMING = 8;

    private SoundChannels() {
    }

    public static boolean wanted() {
        return Presentation.isAtLeast(com.canoestudio.retrofuturecore.presentation.LookArea.MUSIC, "1.14");
    }

    public static boolean applied() {
        return SoundSystemConfig.getNumberNormalChannels() == NORMAL && SoundSystemConfig.getNumberStreamingChannels() == STREAMING;
    }

    private static boolean apply() {
        if (!wanted() || applied()) {
            return false;
        }
        SoundSystemConfig.setNumberNormalChannels(NORMAL);
        SoundSystemConfig.setNumberStreamingChannels(STREAMING);
        RetroFutureCore.LOGGER.info("Sound: 1.14's channels ({} for sounds, {} streamed) for {}", NORMAL, STREAMING, Presentation.newest());
        return true;
    }

    static void initLate(Minecraft mc) {
        if (!apply()) {
            return;
        }
        try {
            SoundManager manager = ReflectionHelper.getPrivateValue(SoundHandler.class, mc.getSoundHandler(), "sndManager", "field_147694_f");
            manager.reloadSoundSystem();
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Sound: could not restart the sound system for 1.14's channels; they apply from the next start", e);
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void onSetup(SoundSetupEvent event) {
            apply();
        }
    }
}
