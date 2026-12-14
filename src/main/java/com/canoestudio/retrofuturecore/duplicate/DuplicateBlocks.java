package com.canoestudio.retrofuturecore.duplicate;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.util.BlockStates;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class DuplicateBlocks {

    public enum Keep {
        OURS,
        THEIRS,
        BOTH
    }

    private static final List<Source> SOURCES = new ArrayList<Source>();
    private static final List<Supplier<? extends Collection<Item>>> ITEMS = new ArrayList<Supplier<? extends Collection<Item>>>();

    private static Map<Block, Block> hidden;

    private DuplicateBlocks() {
    }

    public static synchronized void register(String ourModId, String theirModId, Supplier<Keep> keep,
                                             Supplier<? extends Collection<String[]>> pairs) {
        SOURCES.add(new Source(ourModId, theirModId, keep, pairs));
        hidden = null;
    }

    public static synchronized void registerItems(Supplier<? extends Collection<Item>> items) {
        ITEMS.add(items);
    }

    public static boolean isHidden(Block block) {
        return hidden().containsKey(block);
    }

    public static Block preferred(Block block) {
        Block twin = hidden().get(block);
        return twin == null ? block : twin;
    }

    public static IBlockState preferred(IBlockState state, @Nullable Map<String, String> extra) {
        Block twin = hidden().get(state.getBlock());
        if (twin == null) {
            return state;
        }
        IBlockState out = twin.getDefaultState();
        Set<String> set = new HashSet<String>();
        for (Map.Entry<IProperty<?>, Comparable<?>> entry : state.getProperties().entrySet()) {
            String name = entry.getKey().getName();
            out = BlockStates.withOrSame(out, name, BlockStates.valueName(entry.getKey(), entry.getValue()));
            set.add(name);
        }
        if (extra != null) {
            for (Map.Entry<String, String> entry : extra.entrySet()) {
                if (!set.contains(entry.getKey())) {
                    out = BlockStates.withOrSame(out, entry.getKey(), entry.getValue());
                }
            }
        }
        return out;
    }

    public static Set<Item> hiddenItems() {
        Set<Item> items = new LinkedHashSet<Item>();

        for (Block block : hidden().keySet()) {
            Item item = Item.getItemFromBlock(block);
            if (item == null || item == Items.AIR) {
                item = pickedItem(block);
            }
            // Only ever the hidden block's own mod's item. One mod's sign is picked as vanilla's sign
            // item, and hiding that would take the oak sign's recipe out of the game.
            if (item != null && item != Items.AIR && sameMod(item, block)) {
                items.add(item);
            }
        }
        for (Supplier<? extends Collection<Item>> extra : ITEMS) {
            items.addAll(extra.get());
        }

        return items;
    }

    private static boolean sameMod(Item item, Block block) {
        return item.getRegistryName() != null && block.getRegistryName() != null
                && item.getRegistryName().getNamespace().equals(block.getRegistryName().getNamespace());
    }

    @Nullable
    @SuppressWarnings("deprecation")
    private static Item pickedItem(Block block) {
        try {
            // Signs answer this without looking at the world, which is not there to pass.
            ItemStack picked = block.getItem(null, null, block.getDefaultState());
            return picked.isEmpty() ? null : picked.getItem();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static synchronized Map<Block, Block> hidden() {
        if (hidden != null) {
            return hidden;
        }

        Map<Block, Block> pairs = new HashMap<Block, Block>();
        for (Source source : SOURCES) {
            Keep keep = source.keep.get();
            if (keep == Keep.BOTH || !Loader.isModLoaded(source.theirModId)) {
                continue;
            }
            int found = 0;
            for (String[] pair : source.pairs.get()) {
                Block ours = block(source.ourModId, pair[0]);
                Block theirs = block(source.theirModId, pair[1]);
                // Only a pair if both halves exist; the other mod may switch each of its blocks off.
                if (ours == null || theirs == null) {
                    continue;
                }
                if (keep == Keep.THEIRS) {
                    pairs.put(ours, theirs);
                } else {
                    pairs.put(theirs, ours);
                }
                found++;
            }
            source.found = found;
        }

        hidden = pairs;
        return hidden;
    }

    @Nullable
    private static Block block(String modId, String path) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(modId, path));
        return block == null || block == Blocks.AIR ? null : block;
    }

    public static void hideFromCreative() {
        for (Block block : hidden().keySet()) {
            try {
                block.setCreativeTab(null);
            } catch (RuntimeException refused) {
                clearField(Block.class, block, block.getRegistryName(), "displayOnCreativeTab", "field_149772_a");
            }
        }
        // Signs are listed by their item, not their block.
        for (Item item : hiddenItems()) {
            hideItem(item);
        }

        for (Source source : SOURCES) {
            if (source.found > 0) {
                Keep keep = source.keep.get();
                RetroFutureCore.LOGGER.info("{} is installed too; hid {} blocks {} also adds (keeping {}'s).",
                        name(source.theirModId), source.found, name(source.ourModId),
                        name(keep == Keep.THEIRS ? source.theirModId : source.ourModId));
            }
        }
    }

    public static boolean hideItem(Item item) {
        try {
            item.setCreativeTab(null);
            return true;
        } catch (RuntimeException refused) {
            return clearField(Item.class, item, item.getRegistryName(), "tabToDisplayOn", "field_77701_a");
        }
    }

    private static boolean clearField(Class<?> owner, Object target, @Nullable ResourceLocation name, String mcp, String srg) {
        try {
            ReflectionHelper.findField(owner, mcp, srg).set(target, null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Could not take {} out of the creative menu.", name, e);
            return false;
        }
    }

    // ---- World generators ----

    public static synchronized void registerGenerator(String ourModId, String theirModId, Supplier<Keep> keep, String theirClassName) {
        GENERATORS.add(new Generator(ourModId, theirModId, keep, theirClassName));
    }

    private static final List<Generator> GENERATORS = new ArrayList<Generator>();

    public static synchronized void removeGenerators() {
        for (Generator g : GENERATORS) {
            if (g.keep.get() != Keep.OURS || !Loader.isModLoaded(g.theirModId)) {
                continue;
            }
            int removed = removeGenerators(g.className);
            if (removed > 0) {
                RetroFutureCore.LOGGER.info("{}'s duplicates are hidden; removed {} of its world generators ({}), {} generates instead.",
                        name(g.theirModId), removed, g.className, name(g.ourModId));
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static int removeGenerators(String className) {
        int removed = 0;
        try {
            Field setField = GameRegistry.class.getDeclaredField("worldGenerators");
            Field indexField = GameRegistry.class.getDeclaredField("worldGeneratorIndex");
            Field sortedField = GameRegistry.class.getDeclaredField("sortedGeneratorList");
            setField.setAccessible(true);
            indexField.setAccessible(true);
            sortedField.setAccessible(true);
            Collection<IWorldGenerator> set = (Collection<IWorldGenerator>) setField.get(null);
            Map<IWorldGenerator, Integer> index = (Map<IWorldGenerator, Integer>) indexField.get(null);
            for (Iterator<IWorldGenerator> it = set.iterator(); it.hasNext(); ) {
                IWorldGenerator generator = it.next();
                if (generator.getClass().getName().equals(className)) {
                    it.remove();
                    index.remove(generator);
                    removed++;
                }
            }
            if (removed > 0) {
                // Forge rebuilds the sorted list from the set the next time a chunk is decorated.
                sortedField.set(null, null);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("Could not take out another mod's world generator {}.", className, e);
        }
        return removed;
    }

    private static final class Generator {
        final String ourModId;
        final String theirModId;
        final Supplier<Keep> keep;
        final String className;

        Generator(String ourModId, String theirModId, Supplier<Keep> keep, String className) {
            this.ourModId = ourModId;
            this.theirModId = theirModId;
            this.keep = keep;
            this.className = className;
        }
    }

    private static String name(String modId) {
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        return mod == null ? modId : mod.getName();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void removeRecipes(RegistryEvent.Register<IRecipe> event) {
        removeRecipes(event.getRegistry());
    }

    public static void removeLateRecipes() {
        removeRecipes(ForgeRegistries.RECIPES);
        removeSmelting();
    }

    private static void removeSmelting() {
        Set<Item> items = hiddenItems();
        if (items.isEmpty()) {
            return;
        }
        int removed = 0;
        Iterator<Map.Entry<ItemStack, ItemStack>> it = FurnaceRecipes.instance().getSmeltingList().entrySet().iterator();
        while (it.hasNext()) {
            if (items.contains(it.next().getValue().getItem())) {
                it.remove();
                removed++;
            }
        }
        if (removed > 0) {
            RetroFutureCore.LOGGER.info("Removed {} smelting recipes for hidden duplicates.", removed);
        }
    }

    private static void removeRecipes(IForgeRegistry<IRecipe> registry) {
        Set<Item> items = hiddenItems();

        if (items.isEmpty() || !(registry instanceof IForgeRegistryModifiable)) {
            return;
        }

        List<ResourceLocation> doomed = new ArrayList<ResourceLocation>();

        for (IRecipe recipe : registry) {
            ItemStack output = recipe.getRecipeOutput();

            if (!output.isEmpty() && items.contains(output.getItem())) {
                doomed.add(recipe.getRegistryName());
            }
        }

        for (ResourceLocation name : doomed) {
            ((IForgeRegistryModifiable<IRecipe>) registry).remove(name);
        }

        if (!doomed.isEmpty()) {
            RetroFutureCore.LOGGER.info("Removed {} recipes for hidden duplicates: {}", doomed.size(), doomed);
        }
    }

    private static final class Source {
        final String ourModId;
        final String theirModId;
        final Supplier<Keep> keep;
        final Supplier<? extends Collection<String[]>> pairs;
        int found;

        Source(String ourModId, String theirModId, Supplier<Keep> keep, Supplier<? extends Collection<String[]>> pairs) {
            this.ourModId = ourModId;
            this.theirModId = theirModId;
            this.keep = keep;
            this.pairs = pairs;
        }
    }
}
