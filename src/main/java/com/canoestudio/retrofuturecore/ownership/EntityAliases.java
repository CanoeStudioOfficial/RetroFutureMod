package com.canoestudio.retrofuturecore.ownership;

import net.minecraft.entity.EntityList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class EntityAliases {

    private EntityAliases() {
    }

    @Nullable
    public static ResourceLocation eggId(@Nullable ResourceLocation id) {
        if (id == null || EntityList.ENTITY_EGGS.containsKey(id)) {
            return id;
        }
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(id);
        ResourceLocation now = entry == null ? null : entry.getRegistryName();
        return now == null ? id : now;
    }
}
