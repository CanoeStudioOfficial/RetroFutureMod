package com.canoestudio.retrofuturegamedrops.sulfur;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;

public final class ItemSulfurDisc extends ItemRecord {

    public static final int SIGNAL = 8;

    private final SoundEvent music;

    ItemSulfurDisc(String name, SoundEvent sound) {
        super(name, sound);
        this.music = sound;
    }

    public int comparatorSignal() {
        return SIGNAL;
    }

    public SoundEvent music() {
        return this.music;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.UNCOMMON;
    }
}
