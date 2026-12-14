package com.canoestudio.retrofuturenetherupdate.music;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

import javax.annotation.Nullable;
import java.util.Random;

public final class MusicPlayer {

    public interface Speaker {
        Object play(SoundEvent event);

        void stop(Object handle);

        boolean isPlaying(Object handle);
    }

    private final Random random;
    private final Speaker speaker;
    @Nullable
    private Object current;
    @Nullable
    private ResourceLocation currentName;
    private int nextSongDelay = 100;

    public MusicPlayer(Random random, Speaker speaker) {
        this.random = random;
        this.speaker = speaker;
    }

    public void tick(MusicChoice.Track track) {
        if (this.current != null) {
            if (!same(track.name(), this.currentName) && track.replaceCurrent) {
                this.speaker.stop(this.current);
                this.nextSongDelay = nextInt(0, track.minDelay / 2);
            }
            if (!this.speaker.isPlaying(this.current)) {
                this.current = null;
                this.currentName = null;
                this.nextSongDelay = Math.min(this.nextSongDelay, nextInt(track.minDelay, track.maxDelay));
            }
        }
        this.nextSongDelay = Math.min(this.nextSongDelay, track.maxDelay);
        if (this.current == null && this.nextSongDelay-- <= 0) {
            start(track);
        }
    }

    public void start(MusicChoice.Track track) {
        this.currentName = track.name();
        this.current = this.speaker.play(track.event);
        this.nextSongDelay = Integer.MAX_VALUE;
    }

    public void stop() {
        if (this.current != null) {
            this.speaker.stop(this.current);
            this.current = null;
            this.currentName = null;
        }
        this.nextSongDelay += 100;
    }

    public boolean isPlaying(MusicChoice.Track track) {
        return this.current != null && same(track.name(), this.currentName);
    }

    @Nullable
    public Object current() {
        return this.current;
    }

    public int delay() {
        return this.nextSongDelay;
    }

    private int nextInt(int min, int max) {
        return min >= max ? min : this.random.nextInt(max - min + 1) + min;
    }

    private static boolean same(@Nullable ResourceLocation a, @Nullable ResourceLocation b) {
        return a == null ? b == null : a.equals(b);
    }
}
