package com.canoestudio.retrofuturenetherupdate.owned;

import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.common.Owners;
import com.canoestudio.retrofuturenetherupdate.common.Sounds;

import com.canoestudio.retrofuturenetherupdate.common.shape.BlockNetherSlab;
import com.canoestudio.retrofuturenetherupdate.common.shape.Shapes;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

import javax.annotation.Nullable;
import java.util.Arrays;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class OwnedContent {

    static final SoundEvent SMITHING_USE = Sounds.event("block.smithing_table.use");

    static final SoundEvent CROSSBOW_SHOOT = Sounds.event("item.crossbow.shoot");
    static final SoundEvent CROSSBOW_LOADING_START = Sounds.event("item.crossbow.loading_start");
    static final SoundEvent CROSSBOW_LOADING_MIDDLE = Sounds.event("item.crossbow.loading_middle");
    static final SoundEvent CROSSBOW_LOADING_END = Sounds.event("item.crossbow.loading_end");
    static final SoundEvent[] CROSSBOW_QUICK_CHARGE = {Sounds.event("item.crossbow.quick_charge_1"),
            Sounds.event("item.crossbow.quick_charge_2"), Sounds.event("item.crossbow.quick_charge_3")};

    public static Block smithingTable;
    public static Block lantern;
    public static Block smoothQuartzSlab;
    public static Block stoneBrickWall;
    public static Block mossyStoneBrickStairs;
    public static Block mossyStoneBrickSlab;
    public static Block mossyStoneBrickWall;

    @Nullable
    public static ItemCrossbow crossbow;
    @Nullable
    public static Enchantment quickCharge;
    @Nullable
    public static Enchantment multishot;
    @Nullable
    public static Enchantment piercing;

    private OwnedContent() {
    }

    public static boolean copies() {
        return !Loader.isModLoaded(Owners.VILLAGE_AND_PILLAGE);
    }

    public static boolean crossbowCopy() {
        return copies() && !futureMcHasCrossbow() && !Loader.isModLoaded("crossbows");
    }

    @Nullable
    private static Boolean futureMcCrossbow;

    /**
     * @return true if Future MC is installed and registers its crossbow. Future MC 0.2.x never does: its
     * {@code villageAndPillage.crossbow} switch is a private final {@code false} with no config key. A Future MC
     * this cannot read is taken to have one. Same check as Village &amp; Pillage's.
     */
    private static boolean futureMcHasCrossbow() {
        if (futureMcCrossbow == null) {
            futureMcCrossbow = readFutureMcCrossbow();
        }
        return futureMcCrossbow;
    }

    private static boolean readFutureMcCrossbow() {
        if (!Loader.isModLoaded("futuremc")) {
            return false;
        }
        try {
            Class<?> config = Class.forName("thedarkcolour.futuremc.config.FConfig");
            Object instance = config.getField("INSTANCE").get(null);
            Object villageAndPillage = config.getMethod("getVillageAndPillage").invoke(instance);
            Object on = villageAndPillage.getClass().getMethod("getCrossbow").invoke(villageAndPillage);
            return Boolean.TRUE.equals(on);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return true;
        }
    }

    public static int level(@Nullable Enchantment enchantment, ItemStack stack) {
        return enchantment == null ? 0 : EnchantmentHelper.getEnchantmentLevel(enchantment, stack);
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (copies()) {
            smithingTable = Content.block(event.getRegistry(), "smithing_table", new BlockSmithingTable(), "axe");
            lantern = Content.block(event.getRegistry(), "lantern", new BlockLantern(), "pickaxe");
            // Village & Pillage's smooth quartz slab: strength from its smooth quartz, a copy of 1.12.2's quartz block.
            IBlockState quartz = Blocks.QUARTZ_BLOCK.getDefaultState();
            BlockNetherSlab.Half half = new BlockNetherSlab.Half(Blocks.QUARTZ_BLOCK, quartz, 0.8F, 0.8F);
            BlockNetherSlab.Double full = new BlockNetherSlab.Double(Blocks.QUARTZ_BLOCK, quartz, 0.8F, 0.8F, half);
            smoothQuartzSlab = Content.slab(event.getRegistry(), "smooth_quartz_slab", half, full, "pickaxe");
            stoneBrickWall = Content.block(event.getRegistry(), "stone_brick_wall", new Shapes.Wall(Blocks.STONEBRICK), "pickaxe");
            Content.multipart(stoneBrickWall);
            IBlockState mossy = Blocks.STONEBRICK.getStateFromMeta(1);
            mossyStoneBrickStairs = Content.block(event.getRegistry(), "mossy_stone_brick_stairs", new Shapes.Stairs(mossy), "pickaxe");
            BlockNetherSlab.Half mossyHalf = new BlockNetherSlab.Half(Blocks.STONEBRICK, mossy, 1.5F, 6.0F);
            BlockNetherSlab.Double mossyFull = new BlockNetherSlab.Double(Blocks.STONEBRICK, mossy, 1.5F, 6.0F, mossyHalf);
            mossyStoneBrickSlab = Content.slab(event.getRegistry(), "mossy_stone_brick_slab", mossyHalf, mossyFull, "pickaxe");
            mossyStoneBrickWall = Content.block(event.getRegistry(), "mossy_stone_brick_wall", new Shapes.Wall(Blocks.STONEBRICK), "pickaxe");
            Content.multipart(mossyStoneBrickWall);
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (smithingTable != null) {
            Content.registerBlockItem(event.getRegistry(), smithingTable);
            Content.registerBlockItem(event.getRegistry(), lantern);
            Content.registerBlockItem(event.getRegistry(), smoothQuartzSlab);
            Content.registerBlockItem(event.getRegistry(), stoneBrickWall);
            Content.registerBlockItem(event.getRegistry(), mossyStoneBrickStairs);
            Content.registerBlockItem(event.getRegistry(), mossyStoneBrickSlab);
            Content.registerBlockItem(event.getRegistry(), mossyStoneBrickWall);
        }
        if (crossbowCopy()) {
            crossbow = Content.item(event.getRegistry(), "crossbow", new ItemCrossbow());
        }
    }

    @SubscribeEvent
    public static void remapEnchantments(RegistryEvent.MissingMappings<Enchantment> event) {
        java.util.List<String> names = java.util.Arrays.asList("quick_charge", "multishot", "piercing");
        for (RegistryEvent.MissingMappings.Mapping<Enchantment> m : event.getAllMappings()) {
            if (m.key.getNamespace().equals(RetroFutureNetherUpdate.MOD_ID) && names.contains(m.key.getPath())) {
                Enchantment e = net.minecraftforge.fml.common.registry.ForgeRegistries.ENCHANTMENTS
                        .getValue(new net.minecraft.util.ResourceLocation("minecraft", m.key.getPath()));
                if (e != null) {
                    m.remap(e);
                }
            }
        }
    }

    @SubscribeEvent
    public static void registerEnchantments(RegistryEvent.Register<Enchantment> event) {
        if (!crossbowCopy()) {
            return;
        }
        EnumEnchantmentType type = EnumHelper.addEnchantmentType("RETROFUTURENETHERUPDATE_CROSSBOW",
                item -> item instanceof ItemCrossbow);
        // The books of the three show in Combat with the bow's, as in vanilla.
        com.canoestudio.retrofuturecore.creative.CreativePlacement.addEnchantmentType(
                net.minecraft.creativetab.CreativeTabs.COMBAT, type);

        // Village & Pillage's (current Java's) numbers.
        quickCharge = new CrossbowEnchantment("quick_charge", Enchantment.Rarity.UNCOMMON, type, 3, 12, 20);
        multishot = new CrossbowEnchantment("multishot", Enchantment.Rarity.RARE, type, 1, 20, 0);
        piercing = new CrossbowEnchantment("piercing", Enchantment.Rarity.COMMON, type, 4, 1, 10);
        event.getRegistry().registerAll(quickCharge, multishot, piercing);
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!crossbowCopy()) {
            return;
        }
        event.getRegistry().registerAll(
                EntityEntryBuilder.create().entity(EntityCrossbowArrow.class).id(Content.id("crossbow_arrow"), 40)
                        .name(RetroFutureNetherUpdate.MOD_ID + ".crossbow_arrow").tracker(64, 20, true).build(),
                EntityEntryBuilder.create().entity(EntityCrossbowSpectralArrow.class).id(Content.id("crossbow_spectral_arrow"), 41)
                        .name(RetroFutureNetherUpdate.MOD_ID + ".crossbow_spectral_arrow").tracker(64, 20, true).build(),
                EntityEntryBuilder.create().entity(EntityCrossbowFirework.class).id(Content.id("crossbow_firework"), 42)
                        .name(RetroFutureNetherUpdate.MOD_ID + ".crossbow_firework").tracker(64, 10, true).build());
    }

    public static void preInit() {
        if (copies()) {
            SmithingUpgrades.configure(() -> true, () -> true, () -> false);
        }
    }
}
