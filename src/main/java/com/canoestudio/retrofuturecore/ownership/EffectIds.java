package com.canoestudio.retrofuturecore.ownership;

import com.canoestudio.retrofuturecore.settings.Family;

import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class EffectIds {

    private EffectIds() {
    }

    @Nullable
    public static Potion resolve(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        ResourceLocation id;
        try {
            id = new ResourceLocation(name);
        } catch (RuntimeException e) {
            return null;
        }
        Potion p = ForgeRegistries.POTIONS.getValue(id);
        if (p != null) {
            return p;
        }
        if (Family.get(id.getNamespace()) != null) {
            return ForgeRegistries.POTIONS.getValue(new ResourceLocation("minecraft", id.getPath()));
        }
        return null;
    }

    public static List<ResourceLocation> names() {
        List<ResourceLocation> out = new ArrayList<ResourceLocation>(ForgeRegistries.POTIONS.getKeys());
        out.sort((a, b) -> a.toString().compareTo(b.toString()));
        return out;
    }
}
