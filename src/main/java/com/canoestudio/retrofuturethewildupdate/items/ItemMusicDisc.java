package com.canoestudio.retrofuturethewildupdate.items;

import net.minecraft.item.ItemRecord;
import net.minecraft.util.SoundEvent;

public final class ItemMusicDisc extends ItemRecord {

    private final SoundEvent music;
    private final int signal;

    public ItemMusicDisc(String name, SoundEvent sound, int signal) {
        super(name, sound);
        this.music = sound;
        this.signal = signal;
    }

    public int comparatorSignal() {
        return this.signal;
    }

    public SoundEvent music() {
        return this.music;
    }
}
