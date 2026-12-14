package com.canoestudio.retrofuturecore.recipe.book;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerFurnace;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class SmeltingBook {

    public static final ResourceLocation FURNACE = new ResourceLocation("minecraft", "furnace");

    public static final class Tab {
        public final List<ItemStack> icons;
        final Predicate<ItemStack> results;

        public Tab(Predicate<ItemStack> results, ItemStack... icons) {
            if (icons.length < 1 || icons.length > 2) {
                throw new IllegalArgumentException("a tab has one or two icons");
            }
            this.icons = Collections.unmodifiableList(Arrays.asList(icons));
            this.results = results;
        }
    }

    public final ResourceLocation id;
    final Predicate<Container> container;
    public final int inputSlot;
    public final int fuelSlot;
    public final int outputSlot;
    final Supplier<Map<ItemStack, ItemStack>> recipes;
    final Predicate<ItemStack> fuel;
    public final String filterKey;
    public final List<Tab> tabs;
    public final ItemStack toastIcon;

    private List<ItemStack> fuels;

    public SmeltingBook(ResourceLocation id, Predicate<Container> container, int inputSlot, int fuelSlot, int outputSlot,
            Supplier<Map<ItemStack, ItemStack>> recipes, Predicate<ItemStack> fuel, String filterKey, ItemStack toastIcon,
            Tab... tabs) {
        this.id = id;
        this.container = container;
        this.inputSlot = inputSlot;
        this.fuelSlot = fuelSlot;
        this.outputSlot = outputSlot;
        this.recipes = recipes;
        this.fuel = fuel;
        this.filterKey = filterKey;
        this.toastIcon = toastIcon;
        this.tabs = Collections.unmodifiableList(Arrays.asList(tabs));
    }

    public static SmeltingBook furnace() {
        return new SmeltingBook(FURNACE, c -> c.getClass() == ContainerFurnace.class, 0, 1, 2,
                () -> FurnaceRecipes.instance().getSmeltingList(), TileEntityFurnace::isItemFuel,
                "gui.recipebook.toggleRecipes.smeltable", new ItemStack(Blocks.FURNACE),
                new Tab(s -> s.getItem() instanceof ItemFood, new ItemStack(Items.PORKCHOP)),
                new Tab(s -> s.getItem() instanceof ItemBlock, new ItemStack(Blocks.STONE)),
                new Tab(s -> true, new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.EMERALD)));
    }

    public boolean isFor(Container c) {
        return c != null && this.container.test(c);
    }

    public int tabOf(ItemStack result) {
        for (int i = 0; i < this.tabs.size(); i++) {
            if (this.tabs.get(i).results.test(result)) {
                return i;
            }
        }
        return this.tabs.size() - 1;
    }

    public synchronized List<ItemStack> fuels() {
        if (this.fuels == null) {
            List<ItemStack> out = new ArrayList<ItemStack>();
            for (Item item : ForgeRegistries.ITEMS) {
                NonNullList<ItemStack> subs = NonNullList.create();
                try {
                    item.getSubItems(CreativeTabs.SEARCH, subs);
                } catch (RuntimeException e) {
                    continue;
                }
                // One per item, as 1.13 cycles through items.
                for (ItemStack s : subs) {
                    if (!s.isEmpty() && this.fuel.test(s)) {
                        out.add(s);
                        break;
                    }
                }
            }
            this.fuels = Collections.unmodifiableList(out);
        }
        return this.fuels;
    }
}
