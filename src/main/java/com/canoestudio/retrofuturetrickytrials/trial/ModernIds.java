package com.canoestudio.retrofuturetrickytrials.trial;

import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.Owners;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import javax.annotation.Nullable;

public final class ModernIds {

    private static final String[] NAMESPACES = {Content.MOD_ID, Owners.VILLAGE_AND_PILLAGE, Owners.UPDATE_AQUATIC,
            Owners.BUZZY_BEES, Owners.NETHER_UPDATE, Owners.CAVES_AND_CLIFFS, Owners.WILD_UPDATE, Owners.TRAILS_AND_TALES};

    private ModernIds() {
    }

    @Nullable
    public static ItemStack stack(String id) {
        ResourceLocation rl = new ResourceLocation(id);
        if ("minecraft".equals(rl.getNamespace())) {
            // Renamed by 1.13's flattening.
            if ("enchanted_golden_apple".equals(rl.getPath())) {
                return new ItemStack(Items.GOLDEN_APPLE, 1, 1);
            }
            if ("ominous_bottle".equals(rl.getPath())) {
                Item bottle = Owners.ours("ominous_bottle");
                return bottle == null ? null : new ItemStack(bottle);
            }
        }
        Item item = find(ForgeRegistries.ITEMS, rl);
        return item == null ? null : new ItemStack(item);
    }

    @Nullable
    public static Enchantment enchantment(String id) {
        return find(ForgeRegistries.ENCHANTMENTS, new ResourceLocation(id));
    }

    @Nullable
    public static PotionType potion(String id) {
        return find(ForgeRegistries.POTION_TYPES, new ResourceLocation(id));
    }

    @Nullable
    public static ResourceLocation entity(String id) {
        ResourceLocation rl = new ResourceLocation(id);
        if (EntityList.isRegistered(rl)) {
            return rl;
        }
        if ("minecraft".equals(rl.getNamespace())) {
            for (String ns : NAMESPACES) {
                ResourceLocation other = new ResourceLocation(ns, rl.getPath());
                if (EntityList.isRegistered(other)) {
                    return other;
                }
            }
        }
        return null;
    }

    @Nullable
    private static <T extends IForgeRegistryEntry<T>> T find(IForgeRegistry<T> registry, ResourceLocation rl) {
        T found = exact(registry, rl);
        if (found != null || !"minecraft".equals(rl.getNamespace())) {
            return found;
        }
        for (String ns : NAMESPACES) {
            found = exact(registry, new ResourceLocation(ns, rl.getPath()));
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Nullable
    private static <T extends IForgeRegistryEntry<T>> T exact(IForgeRegistry<T> registry, ResourceLocation rl) {
        if (!registry.containsKey(rl)) {
            return null;
        }
        T value = registry.getValue(rl);
        return value != null && rl.equals(value.getRegistryName()) ? value : null;
    }
}
