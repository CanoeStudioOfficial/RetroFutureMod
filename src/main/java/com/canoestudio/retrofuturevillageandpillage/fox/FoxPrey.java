package com.canoestudio.retrofuturevillageandpillage.fox;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemAppleGold;
import net.minecraft.item.ItemFishFood;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import javax.annotation.Nullable;

public final class FoxPrey {

    private static final String POTION = "field_77851_ca";
    private static final String CHANCE = "field_77858_cd";

    private FoxPrey() {
    }

    public static boolean isSchoolingFish(@Nullable Entity entity) {
        String path = path(entity);
        return "cod".equals(path) || "salmon".equals(path) || "tropical_fish".equals(path);
    }

    public static boolean isBabyTurtleOnLand(@Nullable Entity entity) {
        return "turtle".equals(path(entity)) && entity instanceof EntityLivingBase
                && ((EntityLivingBase) entity).isChild() && !entity.isInWater();
    }

    @Nullable
    private static String path(@Nullable Entity entity) {
        if (entity == null) {
            return null;
        }
        ResourceLocation name = EntityList.getKey(entity);
        return name == null ? null : name.getPath();
    }

    public static void foodEffects(EntityLivingBase eater, ItemStack eaten) {
        if (eater.world.isRemote || eaten.isEmpty()) {
            return;
        }
        Item item = eaten.getItem();
        if (item instanceof ItemAppleGold) {
            if (eaten.getMetadata() > 0) {
                eater.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 400, 1));
                eater.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 6000, 0));
                eater.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 6000, 0));
                eater.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 2400, 3));
            } else {
                eater.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 100, 1));
                eater.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 2400, 0));
            }
            return;
        }
        if (item instanceof ItemFishFood && ItemFishFood.FishType.byItemStack(eaten) == ItemFishFood.FishType.PUFFERFISH) {
            eater.addPotionEffect(new PotionEffect(MobEffects.POISON, 1200, 1));
            eater.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 300, 2));
            eater.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 300, 0));
            return;
        }
        if (item instanceof ItemFood) {
            PotionEffect effect = ObfuscationReflectionHelper.getPrivateValue(ItemFood.class, (ItemFood) item, POTION);
            Float chance = ObfuscationReflectionHelper.getPrivateValue(ItemFood.class, (ItemFood) item, CHANCE);
            if (effect != null && chance != null && eater.getRNG().nextFloat() < chance) {
                eater.addPotionEffect(new PotionEffect(effect));
            }
        }
    }
}
