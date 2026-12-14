package com.canoestudio.retrofuturetrickytrials.decor;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;

public final class ItemDecorDisc extends ItemRecord {

    private final SoundEvent music;
    private final int signal;
    private final EnumRarity rarity;

    ItemDecorDisc(String name, SoundEvent sound, int signal, EnumRarity rarity) {
        super(name, sound);
        this.music = sound;
        this.signal = signal;
        this.rarity = rarity;
    }

    public int comparatorSignal() {
        return this.signal;
    }

    public SoundEvent music() {
        return this.music;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return this.rarity;
    }
}
