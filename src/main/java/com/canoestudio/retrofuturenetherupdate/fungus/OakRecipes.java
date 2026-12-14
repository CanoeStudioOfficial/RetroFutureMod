package com.canoestudio.retrofuturenetherupdate.fungus;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class OakRecipes {

    private static final String[] NAMES = {"sign", "trapdoor", "wooden_button", "wooden_pressure_plate", "wooden_door",
            "fence", "fence_gate", "oak_wooden_slab", "oak_stairs", "boat"};

    private OakRecipes() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void narrow(RegistryEvent.Register<IRecipe> event) {
        if (!FungusContent.enabled()) {
            return;
        }
        final List<ItemStack> planks = new ArrayList<ItemStack>();
        for (NetherWood w : NetherWood.values()) {
            planks.add(new ItemStack(FungusContent.block(w.name + "_planks")));
        }
        List<String> changed = new ArrayList<String>();
        for (String name : NAMES) {
            IRecipe recipe = event.getRegistry().getValue(new ResourceLocation("minecraft", name));
            if (recipe == null) {
                continue;
            }
            NonNullList<Ingredient> slots = recipe.getIngredients();
            boolean any = false;
            for (int i = 0; i < slots.size(); i++) {
                Ingredient slot = slots.get(i);
                if (slot != Ingredient.EMPTY && takes(slot, planks)) {
                    try {
                        slots.set(i, new Without(slot, planks));
                        any = true;
                    } catch (UnsupportedOperationException e) {
                        RetroFutureNetherUpdate.LOGGER.warn("minecraft:{} cannot be changed; nether planks make it too.", name);
                        break;
                    }
                }
            }
            if (any) {
                changed.add(name);
            }
        }
        RetroFutureNetherUpdate.LOGGER.debug("Vanilla recipes no longer taking nether planks: {}", changed);
    }

    private static boolean takes(Ingredient ingredient, List<ItemStack> stacks) {
        for (ItemStack s : stacks) {
            if (ingredient.apply(s)) {
                return true;
            }
        }
        return false;
    }

    static final class Without extends Ingredient {
        private final Ingredient base;
        private final List<ItemStack> excluded;

        Without(Ingredient base, List<ItemStack> excluded) {
            super(0);
            this.base = base;
            this.excluded = excluded;
        }

        @Override
        public boolean apply(ItemStack stack) {
            if (stack == null) {
                return false;
            }
            for (ItemStack e : this.excluded) {
                if (stack.getItem() == e.getItem()) {
                    return false;
                }
            }
            return this.base.apply(stack);
        }

        @Override
        public ItemStack[] getMatchingStacks() {
            List<ItemStack> out = new ArrayList<ItemStack>();
            for (ItemStack s : this.base.getMatchingStacks()) {
                if (apply(s)) {
                    out.add(s);
                }
            }
            return out.toArray(new ItemStack[0]);
        }

        @Override
        public boolean isSimple() {
            return false;
        }
    }
}
