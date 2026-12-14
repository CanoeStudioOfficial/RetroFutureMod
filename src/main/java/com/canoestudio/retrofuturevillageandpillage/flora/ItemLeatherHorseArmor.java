package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.HorseArmorType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.EnumHelper;

import javax.annotation.Nullable;

public class ItemLeatherHorseArmor extends Item {

    public static final int DEFAULT_COLOR = 0xA06540;

    private static final int ARMOR_POINTS = 3;

    private static HorseArmorType type;

    public ItemLeatherHorseArmor() {
        setMaxStackSize(1);
        // Added now, during item registration, so it takes the same ordinal on server and client.
        type();
    }

    public static synchronized HorseArmorType type() {
        if (type == null) {
            type = EnumHelper.addHorseArmor("RETROFUTUREVILLAGEANDPILLAGE_LEATHER",
                    RetroFutureVillageAndPillage.MOD_ID + ":textures/entity/horse/armor/horse_armor_leather.png", ARMOR_POINTS);
        }
        return type;
    }

    @Override
    public HorseArmorType getHorseArmorType(ItemStack stack) {
        return type();
    }

    @Override
    @Nullable
    public String getHorseArmorTexture(EntityLiving wearer, ItemStack stack) {
        return null;
    }

    public static boolean hasColor(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasKey("display", 10) && tag.getCompoundTag("display").hasKey("color", 3);
    }

    public static int getColor(ItemStack stack) {
        if (!hasColor(stack)) {
            return DEFAULT_COLOR;
        }
        return stack.getTagCompound().getCompoundTag("display").getInteger("color");
    }

    public static void setColor(ItemStack stack, int color) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        if (!tag.hasKey("display", 10)) {
            tag.setTag("display", new NBTTagCompound());
        }
        tag.getCompoundTag("display").setInteger("color", color);
    }

    public static void removeColor(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("display", 10)) {
            NBTTagCompound display = tag.getCompoundTag("display");
            display.removeTag("color");
            if (display.isEmpty()) {
                tag.removeTag("display");
            }
            if (tag.isEmpty()) {
                stack.setTagCompound(null);
            }
        }
    }
}
