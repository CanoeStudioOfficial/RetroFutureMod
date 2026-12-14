package com.canoestudio.retrofuturenetherupdate.common;

import com.google.gson.JsonObject;

import net.minecraft.item.Item;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.function.BooleanSupplier;

public final class StreamCondition implements IConditionFactory {

    @Override
    public BooleanSupplier parse(JsonContext context, JsonObject json) {
        final String[] names = new String[JsonUtils.getJsonArray(json, "items").size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = JsonUtils.getJsonArray(json, "items").get(i).getAsString();
        }
        return new BooleanSupplier() {
            @Override
            public boolean getAsBoolean() {
                for (String name : names) {
                    Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(name));
                    if (item == null || !new ResourceLocation(name).equals(item.getRegistryName())) {
                        return false;
                    }
                }
                return true;
            }
        };
    }
}
