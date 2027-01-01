package com.canoestudio.retrofuturevillageandpillage.crossbow;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * The player's crossbow: the item, its three enchantments and the projectiles it fires.
 *
 * <h2>Stepping aside</h2>
 * Future MC and Crossbows Backport can each add a crossbow of their own. When one does, this one
 * is not registered at all (unless {@code compat.crossbow} says otherwise), so a pack never has two:
 * everything here is then null, and pillagers, outposts and fletchers use theirs. The recipe and the
 * advancements carry a {@link CrossbowCondition} so they go with it.
 */
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class CrossbowContent {

    public enum Mode {
        AUTO, OURS, OFF
    }

    /** Network ids within this mod; the pillager and ravager have 100 and 101. */
    private static final int ARROW_ID = 102;
    private static final int SPECTRAL_ARROW_ID = 103;
    private static final int FIREWORK_ID = 104;

    @Nullable
    public static ItemCrossbow crossbow;
    @Nullable
    public static Enchantment quickCharge;
    @Nullable
    public static Enchantment multishot;
    @Nullable
    public static Enchantment piercing;

    private CrossbowContent() {
    }

    /** @return true if this mod adds the crossbow in this game - fixed for the whole session */
    public static boolean enabled() {
        switch (ModConfig.compat.crossbow) {
            case OURS:
                return true;
            case OFF:
                return false;
            default:
                return !futureMcHasCrossbow() && !ModIds.loaded("crossbows");
        }
    }

    @Nullable
    private static Boolean futureMcCrossbow;

    /**
     * @return true if Future MC is installed and registers its crossbow. Future MC 0.2.x never does: its
     * {@code villageAndPillage.crossbow} switch is a private final {@code false} with no config key. Stepping
     * aside for it there left a pack with no 1.14 crossbow at all (RLCraft Dregora: only Better Survival's).
     * A Future MC this cannot read is taken to have one, as before.
     */
    public static boolean futureMcHasCrossbow() {
        if (futureMcCrossbow == null) {
            futureMcCrossbow = readFutureMcCrossbow();
        }
        return futureMcCrossbow;
    }

    private static boolean readFutureMcCrossbow() {
        if (!ModIds.loaded("futuremc")) {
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

    /** @return the level of one of this mod's crossbow enchantments on a stack, 0 when it has none */
    public static int level(@Nullable Enchantment enchantment, net.minecraft.item.ItemStack stack) {
        return enchantment == null ? 0 : net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(enchantment, stack);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            RetroFutureVillageAndPillage.LOGGER.info("Another mod's crossbow is installed; this mod adds none (compat.crossbow).");
            return;
        }
        crossbow = new ItemCrossbow();
        crossbow.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "crossbow"));
        crossbow.setTranslationKey(RetroFutureVillageAndPillage.MOD_ID + ".crossbow");
        CreativePlacement.place(crossbow);
        event.getRegistry().register(crossbow);
    }

    /**
     * These enchantments go by vanilla's ids ({@code minecraft:quick_charge}), as current Java lists them: a world saved
     * with this mod's old ids keeps its enchanted items.
     */
    @SubscribeEvent
    public static void remapEnchantments(RegistryEvent.MissingMappings<Enchantment> event) {
        java.util.List<String> names = java.util.Arrays.asList("quick_charge", "multishot", "piercing");
        for (RegistryEvent.MissingMappings.Mapping<Enchantment> m : event.getAllMappings()) {
            if (m.key.getNamespace().equals(RetroFutureVillageAndPillage.MOD_ID) && names.contains(m.key.getPath())) {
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
        if (!enabled()) {
            return;
        }
        EnumEnchantmentType type = EnumHelper.addEnchantmentType("VILLAGERBACKPORT_CROSSBOW",
                item -> item instanceof ItemCrossbow);
        // Enchanted books of the three show in Combat with the bow's, as in vanilla.
        CreativePlacement.addEnchantmentType(net.minecraft.creativetab.CreativeTabs.COMBAT, type);

        // Current Java's numbers.
        quickCharge = new CrossbowEnchantment("quick_charge", Enchantment.Rarity.UNCOMMON, type, 3, 12, 20);
        multishot = new CrossbowEnchantment("multishot", Enchantment.Rarity.RARE, type, 1, 20, 0);
        piercing = new CrossbowEnchantment("piercing", Enchantment.Rarity.COMMON, type, 4, 1, 10);
        event.getRegistry().registerAll(quickCharge, multishot, piercing);
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().registerAll(
                EntityEntryBuilder.create().entity(EntityCrossbowArrow.class)
                        .id(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "crossbow_arrow"), ARROW_ID)
                        .name(RetroFutureVillageAndPillage.MOD_ID + ".crossbow_arrow").tracker(64, 20, true).build(),
                EntityEntryBuilder.create().entity(EntityCrossbowSpectralArrow.class)
                        .id(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "crossbow_spectral_arrow"), SPECTRAL_ARROW_ID)
                        .name(RetroFutureVillageAndPillage.MOD_ID + ".crossbow_spectral_arrow").tracker(64, 20, true).build(),
                EntityEntryBuilder.create().entity(EntityCrossbowFirework.class)
                        .id(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "crossbow_firework"), FIREWORK_ID)
                        .name(RetroFutureVillageAndPillage.MOD_ID + ".crossbow_firework").tracker(64, 10, true).build());
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void registerModels(ModelRegistryEvent event) {
        if (crossbow != null) {
            ModelLoader.setCustomModelResourceLocation(crossbow, 0,
                    new ModelResourceLocation(crossbow.getRegistryName(), "inventory"));
        }
    }
}
