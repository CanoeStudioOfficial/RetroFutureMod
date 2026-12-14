package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.OrderedSteps;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Random;

@SideOnly(Side.CLIENT)
public final class GameMusic {

    public static final class Track {
        public final SoundEvent event;
        public final int minDelay;
        public final int maxDelay;
        public final boolean replaceCurrent;

        public Track(SoundEvent event, int minDelay, int maxDelay, boolean replaceCurrent) {
            this.event = event;
            this.minDelay = minDelay;
            this.maxDelay = maxDelay;
            this.replaceCurrent = replaceCurrent;
        }

        public ResourceLocation name() {
            return this.event.getSoundName();
        }

        @Override
        public String toString() {
            return name() + "[" + this.minDelay + "-" + this.maxDelay + (this.replaceCurrent ? ", replaces" : "") + "]";
        }
    }

    public static final class Situation {
        public final Minecraft mc;
        public final MusicTicker.MusicType vanilla;
        private Track choice;
        private final CoreTicker ticker;

        Situation(Minecraft mc, MusicTicker.MusicType vanilla, Track choice, @Nullable CoreTicker ticker) {
            this.mc = mc;
            this.vanilla = vanilla;
            this.choice = choice;
            this.ticker = ticker;
        }

        public Track choice() {
            return this.choice;
        }

        public void choose(Track track) {
            this.choice = track;
        }

        public boolean isPlaying(SoundEvent event) {
            return this.ticker != null && this.ticker.isPlaying(event);
        }
    }

    public interface Step {
        void choose(Situation situation);
    }

    private static final OrderedSteps<Step> STEPS = new OrderedSteps<Step>(com.canoestudio.retrofuturecore.presentation.LookArea.MUSIC);
    private static boolean tried;
    @Nullable
    private static volatile SoundEvent underWater;

    public static void setUnderWater(SoundEvent event) {
        underWater = event;
    }

    @Nullable
    public static SoundEvent underWater() {
        return underWater;
    }
    public static volatile String lastChoice;

    private GameMusic() {
    }

    public static void add(String version, String name, Step step) {
        STEPS.add(version, name, step);
    }

    public static OrderedSteps<Step> steps() {
        return STEPS;
    }

    public static Track legacy(MusicTicker.MusicType type) {
        return new Track(type.getMusicLocation(), type.getMinDelay(), type.getMaxDelay(), true);
    }

    public static Track situational(Minecraft mc, @Nullable CoreTicker ticker) {
        MusicTicker.MusicType vanilla = mc.getAmbientMusicType();
        Situation s = new Situation(mc, vanilla, legacy(vanilla), ticker);
        for (Step step : STEPS.steps()) {
            step.choose(s);
        }
        lastChoice = s.choice.toString();
        return s.choice;
    }

    public static final class Events {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.START || tried) {
                return;
            }
            tried = true;
            // 1.21.6's Music Frequency and Music Toast need Core's ticker too.
            if (STEPS.steps().isEmpty() && !MusicClient.active()) {
                return;
            }
            install(Minecraft.getMinecraft());
        }
    }

    static boolean install(Minecraft mc) {
        try {
            Field field = ReflectionHelper.findField(Minecraft.class, "musicTicker", "mcMusicTicker", "field_147126_aw");
            Object old = field.get(mc);
            if (old instanceof CoreTicker) {
                return true;
            }
            if (old == null || old.getClass() != MusicTicker.class) {
                RetroFutureCore.LOGGER.warn("Presentation: another mod has replaced the music ticker ({}); the versions' music is not applied.",
                        old == null ? "null" : old.getClass().getName());
                return false;
            }
            field.set(mc, new CoreTicker(mc));
            RetroFutureCore.LOGGER.info("Presentation: in-game music follows {}", STEPS.names(com.canoestudio.retrofuturecore.presentation.Presentation.newest(com.canoestudio.retrofuturecore.presentation.LookArea.MUSIC)));
            return true;
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Presentation: could not replace the music ticker; the versions' music is not applied.", e);
            return false;
        }
    }

    public static final class CoreTicker extends MusicTicker {
        private final Minecraft mc;
        private final Random random = new Random();
        @Nullable
        private ISound current;
        private int nextSongDelay = 100;

        CoreTicker(Minecraft mc) {
            super(mc);
            this.mc = mc;
        }

        @Override
        public void update() {
            if (MusicClient.active()) {
                update1216();
                return;
            }
            Track music = situational(this.mc, this);
            if (this.current != null) {
                if (!music.name().equals(this.current.getSoundLocation()) && music.replaceCurrent) {
                    this.mc.getSoundHandler().stopSound(this.current);
                    this.nextSongDelay = MathHelper.getInt(this.random, 0, music.minDelay / 2);
                }
                if (!this.mc.getSoundHandler().isSoundPlaying(this.current)) {
                    this.current = null;
                    this.nextSongDelay = Math.min(this.nextSongDelay, MathHelper.getInt(this.random, music.minDelay, music.maxDelay));
                }
            }
            this.nextSongDelay = Math.min(this.nextSongDelay, music.maxDelay);
            if (this.current == null && this.nextSongDelay-- <= 0) {
                play(music);
            }
        }

        private void update1216() {
            Track music = situational(this.mc, this);
            if (this.current != null) {
                if (!music.name().equals(this.current.getSoundLocation()) && music.replaceCurrent) {
                    this.mc.getSoundHandler().stopSound(this.current);
                    this.nextSongDelay = MathHelper.getInt(this.random, 0, music.minDelay / 2);
                }
                if (!this.mc.getSoundHandler().isSoundPlaying(this.current)) {
                    this.current = null;
                    this.nextSongDelay = Math.min(this.nextSongDelay, MusicClient.delay(music.minDelay, music.maxDelay, this.random));
                }
            }
            this.nextSongDelay = Math.min(this.nextSongDelay, MusicClient.delay(music.minDelay, music.maxDelay, this.random));
            if (this.current == null && this.nextSongDelay-- <= 0) {
                play(music);
            }
        }

        void frequencyChanged() {
            Track music = situational(this.mc, this);
            this.nextSongDelay = MusicClient.delay(music.minDelay, music.maxDelay, this.random);
        }

        private void play(Track music) {
            this.current = PositionedSoundRecord.getMusicRecord(music.event);
            // As 1.12.2's playMusic (and 1.16.5's startPlaying): the sound handler skips an event without sounds.
            this.mc.getSoundHandler().playSound(this.current);
            this.nextSongDelay = Integer.MAX_VALUE;
        }

        @Override
        public void playMusic(MusicTicker.MusicType type) {
            play(legacy(type));
        }

        public void stopMusic() {
            if (this.current != null) {
                this.mc.getSoundHandler().stopSound(this.current);
                this.current = null;
                this.nextSongDelay = 0;
            }
        }

        boolean isPlaying(SoundEvent event) {
            return this.current != null && event.getSoundName().equals(this.current.getSoundLocation());
        }

        @Nullable
        ISound current() {
            return this.current;
        }

        void setCurrent(ISound sound) {
            this.current = sound;
        }
    }

    @Nullable
    public static ISound currentTrack(Minecraft mc) {
        MusicTicker ticker = mc.getMusicTicker();
        if (ticker instanceof CoreTicker) {
            ISound s = ((CoreTicker) ticker).current();
            return s != null && mc.getSoundHandler().isSoundPlaying(s) ? s : null;
        }
        return null;
    }

    static void frequencyChanged() {
        MusicTicker ticker = Minecraft.getMinecraft().getMusicTicker();
        if (ticker instanceof CoreTicker) {
            ((CoreTicker) ticker).frequencyChanged();
        }
    }

    public static List<String> names() {
        return STEPS.names(com.canoestudio.retrofuturecore.presentation.Presentation.newest(com.canoestudio.retrofuturecore.presentation.LookArea.MUSIC));
    }
}
