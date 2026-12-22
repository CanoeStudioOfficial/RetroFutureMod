package com.canoestudio.retrofuturevillageandpillage.building;

import com.google.gson.JsonObject;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.JsonContext;

import java.util.function.BooleanSupplier;

/**
 * {@code retrofuturevillageandpillage:building} in a recipe's conditions: the recipe exists only while this mod adds 1.14's
 * building blocks - smooth stone among them, which the blast furnace's recipe asks for.
 */
public final class BuildingCondition implements IConditionFactory {

    @Override
    public BooleanSupplier parse(JsonContext context, JsonObject json) {
        return BuildingContent::enabled;
    }
}
