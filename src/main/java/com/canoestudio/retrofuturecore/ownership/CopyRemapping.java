package com.canoestudio.retrofuturecore.ownership;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.settings.Family;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import javax.annotation.Nullable;

public final class CopyRemapping {

    public static volatile int remapped;

    @SubscribeEvent
    public void blocks(RegistryEvent.MissingMappings<Block> event) {
        for (RegistryEvent.MissingMappings.Mapping<Block> m : event.getAllMappings()) {
            Block owner = target(ForgeRegistries.BLOCKS, m.key, ownerOfBlock(m.key.getPath()));
            if (owner != null) {
                m.remap(owner);
                log(m.key, owner.getRegistryName());
            }
        }
    }

    @SubscribeEvent
    public void items(RegistryEvent.MissingMappings<Item> event) {
        for (RegistryEvent.MissingMappings.Mapping<Item> m : event.getAllMappings()) {
            String path = m.key.getPath();
            String ownerId = ItemOwnership.itemProvided(path) ? ItemOwnership.itemOwner(path) : ownerOfBlock(path);
            Item owner = target(ForgeRegistries.ITEMS, m.key, ownerId);
            if (owner != null) {
                m.remap(owner);
                log(m.key, owner.getRegistryName());
            }
        }
    }

    @SubscribeEvent
    public void effects(RegistryEvent.MissingMappings<Potion> event) {
        for (RegistryEvent.MissingMappings.Mapping<Potion> m : event.getAllMappings()) {
            String path = m.key.getPath();
            Potion owner = target(ForgeRegistries.POTIONS, m.key, "minecraft");
            if (owner == null) {
                owner = target(ForgeRegistries.POTIONS, m.key, ItemOwnership.effectProvided(path) ? ItemOwnership.effectOwner(path) : null);
            }
            if (owner != null) {
                m.remap(owner);
                log(m.key, owner.getRegistryName());
            }
        }
    }

    @SubscribeEvent
    public void potionTypes(RegistryEvent.MissingMappings<PotionType> event) {
        for (RegistryEvent.MissingMappings.Mapping<PotionType> m : event.getAllMappings()) {
            PotionType type = target(ForgeRegistries.POTION_TYPES, m.key, "minecraft");
            if (type != null) {
                m.remap(type);
                log(m.key, type.getRegistryName());
            }
        }
    }

    @Nullable
    private static String ownerOfBlock(String path) {
        return BlockOwnership.ownerProvides(path) ? BlockOwnership.owner(path) : null;
    }

    @Nullable
    public static <T extends IForgeRegistryEntry<T>> T target(IForgeRegistry<T> registry, ResourceLocation missing, @Nullable String ownerId) {
        if (ownerId == null || ownerId.equals(missing.getNamespace()) || Family.get(missing.getNamespace()) == null) {
            return null;
        }
        ResourceLocation id = new ResourceLocation(ownerId, missing.getPath());
        T value = registry.getValue(id);
        return value == null || !id.equals(value.getRegistryName()) ? null : value;
    }

    private static void log(ResourceLocation from, @Nullable ResourceLocation to) {
        remapped++;
        if (to != null && "minecraft".equals(to.getNamespace())) {
            RetroFutureCore.LOGGER.info("Ownership: {} goes by {} now (current Java's id).", from, to);
        } else {
            RetroFutureCore.LOGGER.info("Ownership: {} is {}'s now (its owner is installed).", from, to);
        }
    }
}
