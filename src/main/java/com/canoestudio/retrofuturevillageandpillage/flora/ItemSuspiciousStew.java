package com.canoestudio.retrofuturevillageandpillage.flora;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemSoup;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class ItemSuspiciousStew extends ItemSoup {

    private static final String EFFECTS = "Effects";
    private static final String EFFECT_ID = "EffectId";
    private static final String DURATION = "EffectDuration";

    public ItemSuspiciousStew() {
        super(6);
        setAlwaysEdible();
    }

    public static ItemStack create(@Nullable Potion effect, int ticks) {
        ItemStack stack = new ItemStack(FloraContent.suspiciousStew);
        if (effect != null) {
            addEffect(stack, effect, ticks);
        }
        return stack;
    }

    public static void addEffect(ItemStack stack, Potion effect, int ticks) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        NBTTagList list = tag.getTagList(EFFECTS, 10);
        NBTTagCompound entry = new NBTTagCompound();
        entry.setByte(EFFECT_ID, (byte) Potion.getIdFromPotion(effect));
        entry.setInteger(DURATION, ticks);
        list.appendTag(entry);
        tag.setTag(EFFECTS, list);
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        super.onFoodEaten(stack, world, player);

        if (world.isRemote || !stack.hasTagCompound()) {
            return;
        }

        NBTTagList list = stack.getTagCompound().getTagList(EFFECTS, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int ticks = entry.hasKey(DURATION, 3) ? entry.getInteger(DURATION) : 160;
            Potion effect = Potion.getPotionById(entry.getByte(EFFECT_ID) & 255);
            if (effect != null) {
                player.addPotionEffect(new PotionEffect(effect, ticks));
            }
        }
        // A Future MC stew, kept in vanilla's potion layout, from a world Future MC was removed from.
        for (PotionEffect effect : net.minecraft.potion.PotionUtils.getEffectsFromStack(stack)) {
            player.addPotionEffect(new PotionEffect(effect));
        }
    }
}
