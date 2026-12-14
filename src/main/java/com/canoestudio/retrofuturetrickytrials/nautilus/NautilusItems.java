package com.canoestudio.retrofuturetrickytrials.nautilus;

import com.canoestudio.retrofuturetrickytrials.common.Owners;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFishFood;
import net.minecraft.item.ItemStack;

public final class NautilusItems {

    public static final String[] BUCKETS = {"pufferfish_bucket", "cod_bucket", "salmon_bucket", "tropical_fish_bucket"};

    public static java.util.function.Function<String, Item> uaItem = NautilusItems::updateAquatic;

    private NautilusItems() {
    }

    @javax.annotation.Nullable
    public static Item updateAquatic(String name) {
        return Owners.present(Owners.UPDATE_AQUATIC) ? Owners.item(Owners.UPDATE_AQUATIC, name) : null;
    }

    public static boolean isTamingItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == Items.FISH && stack.getMetadata() == ItemFishFood.FishType.PUFFERFISH.getMetadata()) {
            return true;
        }
        Item bucket = uaItem.apply("pufferfish_bucket");
        return bucket != null && stack.getItem() == bucket;
    }

    public static boolean isFood(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() == Items.FISH || stack.getItem() == Items.COOKED_FISH || isBucketFood(stack));
    }

    public static boolean isBucketFood(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (String name : BUCKETS) {
            Item bucket = uaItem.apply(name);
            if (bucket != null && stack.getItem() == bucket) {
                return true;
            }
        }
        return false;
    }
}
