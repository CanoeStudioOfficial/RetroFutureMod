package com.canoestudio.retrofuturetrailsandtales.smithing;

import com.canoestudio.retrofuturecore.smithing.ArmorTrims;
import com.canoestudio.retrofuturecore.smithing.SmithingTemplates;
import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class SmithingContent {

    @Nullable
    public static BlockSmithingTable table;
    @Nullable
    static SoundEvent use;

    private SmithingContent() {
    }

    public static boolean enabled() {
        return ModConfig.smithing.enabled;
    }

    public static boolean registersTable() {
        return enabled() && !Loader.isModLoaded(Owners.NETHER_UPDATE) && Owners.shouldRegisterCopy("smithing_table");
    }

    public static void preInit() {
        if (!enabled()) {
            return;
        }
        // Our container is the 1.20 table, on every smithing table (SmithingTables).
        SmithingTemplates.declareTableSupport(RetroFutureTrailsAndTales.MOD_ID);
        registerMaterials();
        SmithingTables.preInit();
        com.canoestudio.retrofuturetrailsandtales.smithing.copy.CopperCopies.preInit();
        com.canoestudio.retrofuturetrailsandtales.smithing.copy.AmethystCopies.preInit();
    }

    public static void init() {
        if (enabled()) {
            NetworkRegistry.INSTANCE.registerGuiHandler(RetroFutureTrailsAndTales.instance, new SmithingGui());
            SmithingLoot.register();
        }
        com.canoestudio.retrofuturetrailsandtales.smithing.copy.CopperCopies.init();
        com.canoestudio.retrofuturetrailsandtales.smithing.copy.AmethystCopies.init();
    }

    public static void postInit() {
        if (enabled()) {
            SmithingUpgrades.registerIngots();
        }
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        ResourceLocation id = Content.id("block.smithing_table.use");
        use = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(use);
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (registersTable()) {
            table = Content.block(event.getRegistry(), "smithing_table", new BlockSmithingTable(), "axe");
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        IForgeRegistry<Item> r = event.getRegistry();
        if (table != null) {
            Content.registerBlockItem(r, table);
        }
        for (Templates t : Templates.values()) {
            t.item = Content.item(r, t.itemName(), new ItemSmithingTemplate(t));
            // Tricky Trials' bolt and flow templates carry the same name (its decor stream).
            OreDictionary.registerOre("armorTrimTemplate", t.item);
        }
        final Item upgrade = Templates.NETHERITE_UPGRADE.item;
        SmithingTemplates.requireForUpgrades(RetroFutureTrailsAndTales.MOD_ID, Ingredient.fromItem(upgrade),
                () -> ModConfig.smithing.netheriteNeedsTemplate);
        for (final Templates t : Templates.values()) {
            if (t.isTrim()) {
                ArmorTrims.registerPattern(Content.id(t.pattern), () -> t.item, Content.id(t.pattern), false);
            }
        }
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!enabled()) {
            return;
        }
        IForgeRegistry<IRecipe> r = event.getRegistry();
        int left = 0;
        for (Templates t : Templates.values()) {
            ItemStack block = t.duplicationBlock();
            if (block.isEmpty()) {
                left++;
                continue;
            }
            shaped(r, t.itemName(), new ItemStack(t.item, 2), "#S#", "#C#", "###",
                    '#', Items.DIAMOND, 'S', t.item, 'C', block);
        }
        if (left > 0) {
            RetroFutureTrailsAndTales.LOGGER.info("Smithing: {} template duplication recipes wait for the mod that owns their block.", left);
        }
        if (table != null) {
            // 1.14's smithing table: two iron ingots over four planks.
            shaped(r, "smithing_table", new ItemStack(table), "@@", "##", "##", '@', "ingotIron", '#', "plankWood");
        }
    }

    private static void shaped(IForgeRegistry<IRecipe> r, String name, ItemStack out, Object... recipe) {
        ResourceLocation id = Content.id(name);
        r.register(new ShapedOreRecipe(id, out, recipe).setRegistryName(id));
    }

    // ---------------------------------------------------------------------------------------------
    // Materials
    // ---------------------------------------------------------------------------------------------

    static void registerMaterials() {
        material("quartz", item(Items.QUARTZ, 0), 0xE3D4C4, stacks(Items.QUARTZ, 0));
        material("iron", item(Items.IRON_INGOT, 0), 0xECECEC, stacks(Items.IRON_INGOT, 0))
                .darkerOn(armorOf(ItemArmor.ArmorMaterial.IRON), Content.id("iron_darker"));
        material("netherite", SmithingUpgrades::isIngot, 0x625859, SmithingUpgrades::ingots)
                .darkerOn(s -> s.getItem() instanceof ItemArmor && s.getItem().getRegistryName().getPath().contains("netherite"),
                        Content.id("netherite_darker"));
        material("redstone", item(Items.REDSTONE, 0), 0x971607, stacks(Items.REDSTONE, 0));
        material("copper", ore("ingotCopper"), 0xB4684D, ores("ingotCopper"));
        material("gold", item(Items.GOLD_INGOT, 0), 0xDEB12D, stacks(Items.GOLD_INGOT, 0))
                .darkerOn(armorOf(ItemArmor.ArmorMaterial.GOLD), Content.id("gold_darker"));
        material("emerald", item(Items.EMERALD, 0), 0x11A036, stacks(Items.EMERALD, 0));
        material("diamond", item(Items.DIAMOND, 0), 0x6EECD2, stacks(Items.DIAMOND, 0))
                .darkerOn(armorOf(ItemArmor.ArmorMaterial.DIAMOND), Content.id("diamond_darker"));
        int lapis = EnumDyeColor.BLUE.getDyeDamage();
        material("lapis", item(Items.DYE, lapis), 0x416E97, stacks(Items.DYE, lapis));
        material("amethyst", ore("gemAmethyst"), 0x9A5CC6, ores("gemAmethyst"));
        // Update Aquatic's turtle shell is drawn in vanilla's shape, so its icon takes the overlay (1.20 has its models).
        ArmorTrims.drawOnIcon(i -> i.getRegistryName() != null && Owners.UPDATE_AQUATIC.equals(i.getRegistryName().getNamespace())
                && "turtle_helmet".equals(i.getRegistryName().getPath()));
    }

    private static ArmorTrims.Material material(String name, Predicate<ItemStack> item, int color, Supplier<List<ItemStack>> examples) {
        return ArmorTrims.registerMaterial(Content.id(name), item, examples, Content.id(name), color);
    }

    private static Predicate<ItemStack> item(final Item item, final int meta) {
        return s -> s.getItem() == item && s.getMetadata() == meta;
    }

    private static Supplier<List<ItemStack>> stacks(final Item item, final int meta) {
        return () -> Collections.singletonList(new ItemStack(item, 1, meta));
    }

    private static Predicate<ItemStack> ore(final String ore) {
        return s -> {
            if (s.isEmpty()) {
                return false;
            }
            int wanted = OreDictionary.getOreID(ore);
            for (int id : OreDictionary.getOreIDs(s)) {
                if (id == wanted) {
                    return true;
                }
            }
            return false;
        };
    }

    private static Supplier<List<ItemStack>> ores(final String ore) {
        return () -> new ArrayList<ItemStack>(OreDictionary.getOres(ore, false));
    }

    private static Predicate<ItemStack> armorOf(final ItemArmor.ArmorMaterial material) {
        return s -> s.getItem() instanceof ItemArmor && ((ItemArmor) s.getItem()).getArmorMaterial() == material;
    }
}
