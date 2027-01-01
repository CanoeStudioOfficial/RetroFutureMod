package com.canoestudio.retrofuturecore.api;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;

import javax.annotation.Nullable;

/**
 * @deprecated superseded by {@link RecordItem}, its high-version name; kept as its base class so old uses compile.
 *
 * A music disc on 1.12.2's record item (jukebox, "Now Playing", tooltip, record stat) with the
 * song's own comparator signal, which Core's {@code JukeboxSignal} reads by name ({@code comparatorSignal()}, patch
 * P41). The record's description line is {@code item.record.<recordName>.desc}, as 1.12.2's records name theirs.
 */
@Deprecated
public class MusicDiscItem extends ItemRecord {

    private final SoundEvent music;
    private final int signal;
    @Nullable
    private final EnumRarity rarity;

    public MusicDiscItem(String recordName, SoundEvent music, int comparatorSignal, @Nullable EnumRarity rarity) {
        super(recordName, music);
        this.music = music;
        this.signal = comparatorSignal;
        this.rarity = rarity;
    }

    /** @return the comparator signal from a jukebox playing this disc, 0 to 15 */
    public int comparatorSignal() {
        return this.signal;
    }

    /** @return the disc's sound event */
    public SoundEvent music() {
        return this.music;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return this.rarity == null ? super.getRarity(stack) : this.rarity;
    }
}
