package com.canoestudio.retrofuturevillageandpillage.illager;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class Crossbows {

    private Crossbows() {
    }

    public static ItemStack newCrossbow() {
        Item ours = com.canoestudio.retrofuturevillageandpillage.crossbow.CrossbowContent.crossbow;
        for (String name : ModConfig.raids.crossbows) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(name.trim()));
            if (item != null && item != Items.AIR) {
                // A list from before this mod had a crossbow of its own ends at the stand-in.
                return new ItemStack(item == IllagerContent.pillagerCrossbow && ours != null ? ours : item);
            }
        }
        return new ItemStack(ours != null ? ours : IllagerContent.pillagerCrossbow);
    }

    public static boolean isCrossbow(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation name = stack.getItem().getRegistryName();
        return name != null && name.getPath().contains("crossbow");
    }

    public static boolean isOurs(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == IllagerContent.pillagerCrossbow;
    }

    public static void setCharged(ItemStack stack, boolean charged) {
        if (!isCrossbow(stack)) {
            return;
        }
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        if ("spartanweaponry".equals(namespace(stack))) {
            tag.setBoolean("isLoaded", charged);
        } else {
            tag.setBoolean("Charged", charged);
            NBTTagList projectiles = new NBTTagList();
            if (charged) {
                projectiles.appendTag(new ItemStack(Items.ARROW).writeToNBT(new NBTTagCompound()));
            }
            tag.setTag("ChargedProjectiles", projectiles);
        }
        stack.setTagCompound(tag);
    }

    public static boolean isCharged(ItemStack stack) {
        return stack.hasTagCompound() && (stack.getTagCompound().getBoolean("Charged") || stack.getTagCompound().getBoolean("isLoaded"));
    }

    @Nullable
    private static String namespace(ItemStack stack) {
        ResourceLocation name = stack.getItem().getRegistryName();
        return name == null ? null : name.getNamespace();
    }
}
