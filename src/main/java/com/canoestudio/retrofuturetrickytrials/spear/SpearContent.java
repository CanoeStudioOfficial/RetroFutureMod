package com.canoestudio.retrofuturetrickytrials.spear;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;
import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.Owners;
import com.canoestudio.retrofuturetrickytrials.common.ValueTrigger;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.oredict.ShapedOreRecipe;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class SpearContent {

    public static final EnumEnchantmentType SPEAR = EnumHelper.addEnchantmentType("TRICKYTRIALSBACKPORT_SPEAR",
            item -> item instanceof ItemSpear);

    public static final ValueTrigger MOB_KABOB = new ValueTrigger(Content.id("spear_mobs"), "count");

    static final String[] SOUNDS = {"item.spear.attack", "item.spear.hit", "item.spear.use", "item.spear.lunge_1",
            "item.spear.lunge_2", "item.spear.lunge_3", "item.spear_wood.attack", "item.spear_wood.hit", "item.spear_wood.use"};

    private static final Set<Enchantment> MELEE = new HashSet<Enchantment>(Arrays.asList(Enchantments.SHARPNESS, Enchantments.SMITE,
            Enchantments.BANE_OF_ARTHROPODS, Enchantments.KNOCKBACK, Enchantments.FIRE_ASPECT, Enchantments.LOOTING));

    public static final Map<SpearTier, ItemSpear> SPEARS = new EnumMap<SpearTier, ItemSpear>(SpearTier.class);
    public static EnchantmentLunge lunge;

    private SpearContent() {
    }

    public static boolean enabled() {
        return ModConfig.spears.enabled;
    }

    public static ItemSpear spear(SpearTier tier) {
        return SPEARS.get(tier);
    }

    public static Map<SpearTier, ItemSpear> spears() {
        return Collections.unmodifiableMap(SPEARS);
    }

    static boolean fireproofItem() {
        return enabled();
    }

    static boolean atTable(Enchantment e) {
        return MELEE.contains(e) || e.type != null && e.type.canEnchantItem(SPEARS.get(SpearTier.IRON));
    }

    public static boolean takes(Enchantment e) {
        return atTable(e);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        for (String sound : SOUNDS) {
            Content.sound(sound);
        }
        add(event, SpearTier.WOOD, () -> "plankWood");
        add(event, SpearTier.STONE, () -> "cobblestone");
        add(event, SpearTier.COPPER, () -> Owners.item(Owners.CAVES_AND_CLIFFS, "copper_ingot"));
        add(event, SpearTier.IRON, () -> "ingotIron");
        add(event, SpearTier.GOLD, () -> "ingotGold");
        add(event, SpearTier.DIAMOND, () -> "gemDiamond");
        add(event, SpearTier.NETHERITE, () -> SmithingUpgrades.INGOT_ORE);
        MOB_KABOB.register();
    }

    private static void add(RegistryEvent.Register<Item> event, SpearTier tier, Supplier<Object> repair) {
        SPEARS.put(tier, Content.item(event.getRegistry(), tier.itemName, new ItemSpear(tier, repair)));
    }

    @SubscribeEvent
    public static void registerEnchantments(RegistryEvent.Register<Enchantment> event) {
        if (!enabled()) {
            return;
        }
        lunge = new EnchantmentLunge(SPEAR);
        event.getRegistry().register(lunge);
        // Lunge books in the Combat tab, next to the other weapon books.
        CreativePlacement.addEnchantmentType(CreativeTabs.COMBAT, SPEAR);
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityFireproofItem.class)
                .id(Content.id("fireproof_item"), 55).name(Content.MOD_ID + ".fireproof_item").tracker(64, 20, true).build());
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!enabled()) {
            return;
        }
        recipe(event, SpearTier.WOOD, "plankWood");
        recipe(event, SpearTier.STONE, "cobblestone");
        Item copper = Owners.item(Owners.CAVES_AND_CLIFFS, "copper_ingot");
        if (copper != null) {
            recipe(event, SpearTier.COPPER, copper);
        } else {
            RetroFutureTrickyTrials.LOGGER.info("No copper ingot (Caves & Cliffs absent and the copper stream off): the copper spear has no recipe.");
        }
        recipe(event, SpearTier.IRON, "ingotIron");
        recipe(event, SpearTier.GOLD, "ingotGold");
        recipe(event, SpearTier.DIAMOND, "gemDiamond");
        nugget(SPEARS.get(SpearTier.COPPER), com.canoestudio.retrofuturetrickytrials.coppergear.CopperGearContent.nugget);
        nugget(SPEARS.get(SpearTier.IRON), Items.IRON_NUGGET);
        nugget(SPEARS.get(SpearTier.GOLD), Items.GOLD_NUGGET);
        // 1.21.11's netherite_spear_smithing; Core's table finds it when a netherite mod and a smithing table exist.
        SmithingUpgrades.add(SPEARS.get(SpearTier.DIAMOND), null, new ItemStack(SPEARS.get(SpearTier.NETHERITE)), RetroFutureTrickyTrials.MOD_ID);
    }

    public static void nugget(Item gear, Item nugget) {
        if (gear != null && nugget != null) {
            net.minecraftforge.fml.common.registry.GameRegistry.addSmelting(gear, new ItemStack(nugget), 0.1F);
        }
    }

    private static void recipe(RegistryEvent.Register<IRecipe> event, SpearTier tier, Object material) {
        ShapedOreRecipe r = new ShapedOreRecipe(null, new ItemStack(SPEARS.get(tier)), "  X", " # ", "#  ", 'X', material, '#', Items.STICK);
        r.setRegistryName(Content.id(tier.itemName));
        event.getRegistry().register(r);
    }

    public static boolean holdsSpear(Entity e) {
        return e instanceof net.minecraft.entity.EntityLivingBase
                && ((net.minecraft.entity.EntityLivingBase) e).getHeldItemMainhand().getItem() instanceof ItemSpear;
    }
}
