package com.canoestudio.retrofuturecore.loot;

import com.canoestudio.retrofuturecore.structure.ModernItems;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

public final class ItemMatch implements Predicate<ItemStack> {

    public static final ItemMatch ANY = new ItemMatch(Collections.<Predicate<ItemStack>>emptyList(), "any");

    private final List<Predicate<ItemStack>> anyOf;
    private final String description;

    private ItemMatch(List<Predicate<ItemStack>> anyOf, String description) {
        this.anyOf = anyOf;
        this.description = description;
    }

    @Override
    public boolean test(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (this.anyOf.isEmpty()) {
            return true;
        }
        for (Predicate<ItemStack> p : this.anyOf) {
            if (p.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static ItemMatch of(Item item) {
        return new ItemMatch(Collections.<Predicate<ItemStack>>singletonList(s -> s.getItem() == item), String.valueOf(item.getRegistryName()));
    }

    public static ItemMatch of(ItemStack stack) {
        ItemStack copy = stack.copy();
        return new ItemMatch(Collections.<Predicate<ItemStack>>singletonList(s -> OreDictionary.itemMatches(copy, s, false)),
                copy.getItem().getRegistryName() + ":" + copy.getMetadata());
    }

    public static ItemMatch ore(String name) {
        return new ItemMatch(Collections.<Predicate<ItemStack>>singletonList(s -> {
            for (ItemStack o : OreDictionary.getOres(name, false)) {
                if (OreDictionary.itemMatches(o, s, false)) {
                    return true;
                }
            }
            return false;
        }), "ore:" + name);
    }

    public static ItemMatch fromJson(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return ANY;
        }
        List<Predicate<ItemStack>> out = new ArrayList<Predicate<ItemStack>>();
        if (json.isJsonPrimitive()) {
            out.add(name(json.getAsString(), -1));
        } else if (json.isJsonArray()) {
            for (JsonElement e : json.getAsJsonArray()) {
                out.addAll(fromJson(e).anyOf);
            }
        } else {
            JsonObject o = json.getAsJsonObject();
            int data = JsonUtils.getInt(o, "data", -1);
            List<Predicate<ItemStack>> items = new ArrayList<Predicate<ItemStack>>();
            for (String key : new String[] {"item", "items"}) {
                if (!o.has(key)) {
                    continue;
                }
                JsonElement e = o.get(key);
                JsonArray names = e.isJsonArray() ? e.getAsJsonArray() : null;
                if (names == null) {
                    items.add(name(JsonUtils.getString(e, key), data));
                } else {
                    for (JsonElement n : names) {
                        items.add(name(JsonUtils.getString(n, key), data));
                    }
                }
            }
            if (o.has("ore")) {
                items.addAll(ore(JsonUtils.getString(o, "ore")).anyOf);
            }
            if (items.isEmpty()) {
                items.add(s -> true);
            }
            NBTTagCompound nbt = o.has("nbt") ? nbt(o.get("nbt")) : null;
            if (nbt == null) {
                out.addAll(items);
            } else {
                for (Predicate<ItemStack> p : items) {
                    out.add(s -> p.test(s) && NBTUtil.areNBTEquals(nbt, s.getTagCompound(), true));
                }
            }
        }
        return new ItemMatch(out, json.toString());
    }

    private static Predicate<ItemStack> name(String name, int data) {
        ItemStack want = stack(name, data);
        Item legacy = Item.REGISTRY.getObject(new ResourceLocation(name));
        if (data < 0 && legacy == want.getItem()) {
            // 1.12.2's own name: every metadata, as a 1.12.2 recipe or loot table means it.
            return s -> s.getItem() == legacy;
        }
        return s -> s.getItem() == want.getItem() && (!want.getHasSubtypes() || s.getMetadata() == want.getMetadata());
    }

    public static ItemStack stack(String name, int data) {
        Item legacy = Item.REGISTRY.getObject(new ResourceLocation(name));
        if (legacy != null) {
            return new ItemStack(legacy, 1, Math.max(data, 0));
        }
        ItemStack modern = ModernItems.stack(name);
        if (modern.isEmpty()) {
            throw new JsonSyntaxException("Unknown item '" + name + "'");
        }
        if (data >= 0) {
            modern.setItemDamage(data);
        }
        return modern;
    }

    public static ItemStack stack(JsonElement json) {
        if (json.isJsonPrimitive()) {
            return stack(json.getAsString(), -1);
        }
        JsonObject o = JsonUtils.getJsonObject(json, "item");
        ItemStack s = stack(JsonUtils.getString(o, "item"), JsonUtils.getInt(o, "data", -1));
        if (o.has("nbt")) {
            s.setTagCompound(nbt(o.get("nbt")));
        }
        return s;
    }

    static NBTTagCompound nbt(JsonElement json) {
        String snbt = json.isJsonPrimitive() ? json.getAsString() : json.toString();
        try {
            return JsonToNBT.getTagFromJson(snbt);
        } catch (NBTException e) {
            throw new JsonSyntaxException("Invalid nbt " + snbt + ": " + e.getMessage());
        }
    }

    static RandomValueRange range(@Nullable JsonElement json, float fallback) {
        if (json == null || json.isJsonNull()) {
            return new RandomValueRange(fallback);
        }
        if (json.isJsonPrimitive()) {
            return new RandomValueRange(json.getAsFloat());
        }
        JsonObject o = json.getAsJsonObject();
        String type = JsonUtils.getString(o, "type", "minecraft:uniform");
        if (type.endsWith("constant")) {
            return new RandomValueRange(JsonUtils.getFloat(o, "value"));
        }
        if (!type.endsWith("uniform")) {
            throw new JsonSyntaxException("Unsupported number provider '" + type + "' (constant and uniform are)");
        }
        return new RandomValueRange(JsonUtils.getFloat(o, "min"), JsonUtils.getFloat(o, "max"));
    }

    @Override
    public String toString() {
        return this.description;
    }
}
