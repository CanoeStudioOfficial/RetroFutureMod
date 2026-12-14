package com.canoestudio.retrofuturethewildupdate.items;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Random;
import java.util.UUID;

public enum Instrument {
    PONDER("ponder_goat_horn"),
    SING("sing_goat_horn"),
    SEEK("seek_goat_horn"),
    FEEL("feel_goat_horn"),
    ADMIRE("admire_goat_horn"),
    CALL("call_goat_horn"),
    YEARN("yearn_goat_horn"),
    DREAM("dream_goat_horn");

    public static final int DURATION = 140;
    public static final float RANGE = 256.0F;
    public static final String TAG = "instrument";

    public static final Instrument[] REGULAR = {PONDER, SING, SEEK, FEEL};
    public static final Instrument[] SCREAMING = {ADMIRE, CALL, YEARN, DREAM};

    public final String id;

    Instrument(String id) {
        this.id = id;
    }

    public String key() {
        return "minecraft:" + this.id;
    }

    public String soundName() {
        return "item.goat_horn.sound." + this.ordinal();
    }

    public String translationKey() {
        return "instrument.retrofuturethewildupdate." + this.id;
    }

    @Nullable
    public static Instrument byName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        ResourceLocation id = new ResourceLocation(name);
        if (!"minecraft".equals(id.getNamespace())) {
            return null;
        }
        for (Instrument i : values()) {
            if (i.id.equals(id.getPath())) {
                return i;
            }
        }
        return null;
    }

    public static Instrument of(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        Instrument found = tag == null ? null : byName(tag.getString(TAG));
        return found != null ? found : PONDER;
    }

    public void write(ItemStack stack) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        stack.getTagCompound().setString(TAG, this.key());
    }

    public static Instrument random(Instrument[] set, Random random) {
        return set[random.nextInt(set.length)];
    }

    public static Instrument forGoat(boolean screaming, UUID goat) {
        return random(screaming ? SCREAMING : REGULAR, new Random(goat.hashCode()));
    }
}
