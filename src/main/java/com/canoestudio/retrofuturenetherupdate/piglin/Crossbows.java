package com.canoestudio.retrofuturenetherupdate.piglin;

import com.canoestudio.retrofuturenetherupdate.common.Owners;
import com.canoestudio.retrofuturenetherupdate.owned.ItemCrossbow;
import com.canoestudio.retrofuturenetherupdate.owned.OwnedContent;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class Crossbows {

    private static final String[] NAMES = {Owners.VILLAGE_AND_PILLAGE + ":crossbow", "retrofuturenetherupdate:crossbow",
            "futuremc:crossbow", "crossbows:crossbow"};

    private Crossbows() {
    }

    @Nullable
    public static Item item() {
        for (String name : NAMES) {
            ResourceLocation id = new ResourceLocation(name);
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (item != null && id.equals(item.getRegistryName())) {
                return item;
            }
        }
        return null;
    }

    public static boolean isCrossbow(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation name = stack.getItem().getRegistryName();
        return name != null && name.getPath().contains("crossbow");
    }

    public static void setCharged(ItemStack stack, boolean charged) {
        if (!isCrossbow(stack)) {
            return;
        }
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setBoolean("Charged", charged);
        NBTTagList projectiles = new NBTTagList();
        if (charged) {
            projectiles.appendTag(new ItemStack(Items.ARROW).writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("ChargedProjectiles", projectiles);
        stack.setTagCompound(tag);
    }

    public static boolean isCharged(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().getBoolean("Charged");
    }

    public static int chargeTicks(ItemStack stack) {
        return stack.getItem() instanceof ItemCrossbow ? ItemCrossbow.chargeTicks(stack) : 25;
    }

    public static boolean multishot(ItemStack stack) {
        return stack.getItem() instanceof ItemCrossbow && OwnedContent.level(OwnedContent.multishot, stack) > 0;
    }

    public static EntityArrow arrow(World world, EntityLivingBase shooter, ItemStack crossbow) {
        if (crossbow.getItem() instanceof ItemCrossbow) {
            return ItemCrossbow.arrow(world, shooter, crossbow, new ItemStack(Items.ARROW));
        }
        EntityTippedArrow arrow = new EntityTippedArrow(world, shooter);
        arrow.setPotionEffect(new ItemStack(Items.ARROW));
        return arrow;
    }
}
