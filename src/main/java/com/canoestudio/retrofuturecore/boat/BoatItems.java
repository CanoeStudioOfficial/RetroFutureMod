package com.canoestudio.retrofuturecore.boat;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class BoatItems {

    public interface ItemRegistrar {
        Item item(IForgeRegistry<Item> registry, String name, Item item);
    }

    private static final class Wood {
        final String name;
        final boolean raft;
        final Supplier<ItemStack> planks;
        final BooleanSupplier present;

        Wood(String name, boolean raft, Supplier<ItemStack> planks, BooleanSupplier present) {
            this.name = name;
            this.raft = raft;
            this.planks = planks;
            this.present = present;
        }
    }

    private final String namespace;
    private final List<Wood> woods = new ArrayList<Wood>();
    private final Map<String, Item> items = new HashMap<String, Item>();

    public BoatItems(String namespace) {
        this.namespace = namespace;
    }

    public BoatItems wood(String name, boolean raft, Supplier<ItemStack> planks, BooleanSupplier present) {
        this.woods.add(new Wood(name, raft, planks, present));
        return this;
    }

    public static String itemName(String name, boolean raft, boolean chest) {
        return name + (chest ? "_chest" : "") + (raft ? "_raft" : "_boat");
    }

    private ResourceLocation id(String path) {
        return new ResourceLocation(this.namespace, path);
    }

    public void registerItems(IForgeRegistry<Item> registry, ItemRegistrar registrar, boolean chestBoats) {
        for (final Wood w : this.woods) {
            if (!w.present.getAsBoolean()) {
                continue;
            }
            BoatWood wood = BoatWood.register(id(w.name), w.planks, w.raft)
                    .setTextures(id("textures/entity/boat/" + w.name + ".png"), id("textures/entity/chest_boat/" + w.name + ".png"));
            for (boolean chest : chestBoats ? new boolean[] {false, true} : new boolean[] {false}) {
                String name = itemName(w.name, w.raft, chest);
                Item item = registrar.item(registry, name, new ItemWoodBoat(wood, chest));
                this.items.put(name, item);
                if (chest) {
                    wood.setChestBoatItem(item);
                } else {
                    wood.setBoatItem(item);
                }
            }
        }
    }

    public void registerRecipes(IForgeRegistry<IRecipe> registry) {
        for (Wood w : this.woods) {
            Item boat = item(w.name, false);
            Item chestBoat = item(w.name, true);
            ItemStack planks = w.planks.get();
            if (boat == null || planks == null) {
                continue;
            }
            ResourceLocation id = id(itemName(w.name, w.raft, false));
            registry.register(new ShapedOreRecipe(id, new ItemStack(boat), "# #", "###", '#', planks).setRegistryName(id));
            if (chestBoat == null) {
                continue;
            }
            ResourceLocation cid = id(itemName(w.name, w.raft, true));
            registry.register(new ShapelessOreRecipe(cid, new ItemStack(chestBoat), Blocks.CHEST, boat).setRegistryName(cid));
        }
    }

    @Nullable
    public Item item(String wood, boolean chest) {
        for (Wood w : this.woods) {
            if (w.name.equals(wood)) {
                return this.items.get(itemName(w.name, w.raft, chest));
            }
        }
        return null;
    }

    @Nullable
    public BoatWood core(String wood) {
        return BoatWood.find(this.namespace + ":" + wood);
    }
}
