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

/**
 * What a fox hunts and what its food does to it, as 1.14 has it.
 *
 * <ul>
 *   <li>Fish: cod, salmon and tropical fish ({@code AbstractSchoolingFish}), whoever's mod adds them - Update
 *       Aquatic Backport's, say. Pufferfish are left alone.</li>
 *   <li>Baby turtles out of the water ({@code Turtle.BABY_ON_LAND_SELECTOR}).</li>
 *   <li>Food effects: 1.14's {@code LivingEntity.eat} gives any eater the food's effects. 1.12.2's foods give theirs
 *       to players only, so they are given here: each food's own effect at its own odds (rotten flesh, raw chicken,
 *       spider eyes, poisonous potatoes), golden apples' and pufferfish's at current Java's strengths. A chorus fruit
 *       already teleports the fox in 1.12.2.</li>
 * </ul>
 */
public final class FoxPrey {

    /** {@code ItemFood.potionId} and {@code potionEffectProbability}, private. */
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

    /** Gives a non-player eater what the food gives a player. */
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
