package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturetrickytrials.bundle.BundleContents;

import net.minecraft.item.ItemStack;

import com.canoestudio.retrofuturecore.api.trial.TrialChambers;
import com.canoestudio.retrofuturetrickytrials.breeze.ItemWindCharge;
import com.canoestudio.retrofuturetrickytrials.bundle.ItemBundle;
import com.canoestudio.retrofuturetrickytrials.coppergolem.BlockCopperChest;
import com.canoestudio.retrofuturetrickytrials.coppergolem.BlockCopperGolemStatue;
import com.canoestudio.retrofuturetrickytrials.coppergolem.ItemCopperChest;
import com.canoestudio.retrofuturetrickytrials.coppergolem.ItemCopperGolemStatue;
import com.canoestudio.retrofuturetrickytrials.decor.ItemTrimTemplate;
import com.canoestudio.retrofuturetrickytrials.ghast.ItemHarness;
import com.canoestudio.retrofuturetrickytrials.mace.ItemMace;
import com.canoestudio.retrofuturetrickytrials.nautilus.ItemNautilusArmor;
import com.canoestudio.retrofuturetrickytrials.nautilus.NautilusArmorTier;
import com.canoestudio.retrofuturetrickytrials.spear.ItemSpear;
import com.canoestudio.retrofuturetrickytrials.spear.SpearTier;
import com.canoestudio.retrofuturetrickytrials.trial.ItemOminousBottle;
import com.google.gson.JsonObject;

import net.minecraft.block.Block;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Tricky Trials' features for other mods: trial chamber configs, loot tables and rules (from {@link TrialChambers},
 * whose events live in {@code api.trial}), and the spears (from {@link SpearItem}).
 */
public final class TrickyTrialsApi {

    private TrickyTrialsApi() {
    }

    // ------------------------------------------------------------------------------------------
    // Trial chambers (in api.trial.TrialChambers)
    // ------------------------------------------------------------------------------------------

    /** Registers a trial spawner config, as a {@code trial_spawner} file (1.21.2's format). */
    public static void registerSpawnerConfig(ResourceLocation id, JsonObject json) {
        TrialChambers.registerSpawnerConfig(id, json);
    }

    /** Registers a loot table in 1.21's format, for a config's equipment, its ejected rewards, or a vault. */
    public static void registerLootTable(ResourceLocation id, JsonObject json) {
        TrialChambers.registerLootTable(id, json);
    }

    /** Adds rules in {@code chambers.json}'s format, checked after the pack's own. */
    public static void addChamberRules(String source, JsonObject rules) {
        TrialChambers.addChamberRules(source, rules);
    }

    /** @return true when a spawner config of that name exists and reads */
    public static boolean hasSpawnerConfig(String id) {
        return TrialChambers.hasSpawnerConfig(id);
    }

    /** @return the problems the last server start found in the packs' files and the rules */
    public static List<String> problems() {
        return TrialChambers.problems();
    }

    // ------------------------------------------------------------------------------------------
    // SpearItem (in SpearItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in spear of a tier, or null while the spear stream is off */
    @Nullable
    public static ItemSpear spear(SpearTier tier) {
        return SpearItem.builtIn(tier);
    }

    /** @return the seven built-in spears by tier, unmodifiable */
    public static Map<SpearTier, ItemSpear> spears() {
        return SpearItem.builtIn();
    }

    /**
     * Registers a spear of your own (item, stats from the template tier, and its client models). Same as
     * {@link SpearItem#register}.
     */
    @Nullable
    public static ItemSpear registerSpear(RegistryEvent.Register<Item> event, ResourceLocation id, SpearTier template,
                                          Supplier<Object> repair) {
        return SpearItem.register(event, id, template, repair);
    }

    // ------------------------------------------------------------------------------------------
    // MaceItem (in MaceItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in mace, or null while the mace stream is off */
    @Nullable
    public static ItemMace mace() {
        return MaceItem.builtIn();
    }

    /** Registers a mace of your own with the built-in mace's stats, smash attack and client model (see {@link MaceItem}). */
    @Nullable
    public static ItemMace registerMace(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return MaceItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // BundleItem (in BundleItem)
    // ------------------------------------------------------------------------------------------

    /** @return the plain built-in bundle, or null while the bundle stream is off */
    @Nullable
    public static ItemBundle bundle() {
        return BundleItem.builtIn();
    }

    /** Registers a plain bundle of your own with its client models (see {@link BundleItem}). */
    @Nullable
    public static ItemBundle registerBundle(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return BundleItem.register(event, id);
    }

    /** Registers a bundle of your own, optionally dyed like the sixteen colored bundles (see {@link BundleItem}). */
    @Nullable
    public static ItemBundle registerBundle(RegistryEvent.Register<Item> event, ResourceLocation id, @Nullable EnumDyeColor color) {
        return BundleItem.register(event, id, color);
    }

    // ------------------------------------------------------------------------------------------
    // Wind charges (in WindChargeItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in wind charge, or null while the breeze stream is off */
    @Nullable
    public static ItemWindCharge windCharge() {
        return WindChargeItem.builtIn();
    }

    /** Registers a wind charge of your own with the built-in throwing, dispenser behaviour and client model (see {@link WindChargeItem}). */
    @Nullable
    public static ItemWindCharge registerWindCharge(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return WindChargeItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // Ominous bottles (in OminousBottleItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in ominous bottle, or null while the trials stream is off */
    @Nullable
    public static ItemOminousBottle ominousBottle() {
        return OminousBottleItem.builtIn();
    }

    /** Registers an ominous bottle of your own with its five levels and client model (see {@link OminousBottleItem}). */
    @Nullable
    public static ItemOminousBottle registerOminousBottle(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return OminousBottleItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // HarnessItem (in HarnessItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in harness of a color, or null while the happy ghast stream is off */
    @Nullable
    public static ItemHarness harness(EnumDyeColor color) {
        return HarnessItem.builtIn(color);
    }

    /** Registers a harness of your own with the built-in behaviour and client model (see {@link HarnessItem}). */
    @Nullable
    public static ItemHarness registerHarness(RegistryEvent.Register<Item> event, ResourceLocation id, EnumDyeColor color) {
        return HarnessItem.register(event, id, color);
    }

    // ------------------------------------------------------------------------------------------
    // Nautilus armors (in NautilusArmorItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in nautilus armor of a tier, or null while the nautilus stream is off */
    @Nullable
    public static ItemNautilusArmor nautilusArmor(NautilusArmorTier tier) {
        return NautilusArmorItem.builtIn(tier);
    }

    /** Registers a nautilus armor of your own using a built-in tier as its template (see {@link NautilusArmorItem}). */
    @Nullable
    public static ItemNautilusArmor registerNautilusArmor(RegistryEvent.Register<Item> event, ResourceLocation id, NautilusArmorTier template) {
        return NautilusArmorItem.register(event, id, template);
    }

    // ------------------------------------------------------------------------------------------
    // Copper chests and golem statues (in CopperChestItem, CopperGolemStatueItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in copper chest of an oxidation stage (0 to 3), waxed or not; null while the stream is off */
    @Nullable
    public static ItemCopperChest copperChest(boolean waxed, int stage) {
        return CopperChestItem.builtIn(waxed, stage);
    }

    /** Registers the item of a copper chest block already registered under the same id (see {@link CopperChestItem}). */
    @Nullable
    public static ItemCopperChest registerCopperChest(RegistryEvent.Register<Item> event, ResourceLocation id, BlockCopperChest block) {
        return CopperChestItem.register(event, id, block);
    }

    /** @return the built-in copper golem statue of an oxidation stage (0 to 3), waxed or not; null while the stream is off */
    @Nullable
    public static ItemCopperGolemStatue copperGolemStatue(boolean waxed, int stage) {
        return CopperGolemStatueItem.builtIn(waxed, stage);
    }

    /** Registers the item of a copper golem statue block already registered under the same id (see {@link CopperGolemStatueItem}). */
    @Nullable
    public static ItemCopperGolemStatue registerCopperGolemStatue(RegistryEvent.Register<Item> event, ResourceLocation id, BlockCopperGolemStatue block) {
        return CopperGolemStatueItem.register(event, id, block);
    }

    // ------------------------------------------------------------------------------------------
    // Pottery sherds and trim templates (in PotterySherdItem, SmithingTemplateItem)
    // ------------------------------------------------------------------------------------------

    /** Registers a pottery sherd, uncommon by default (see {@link PotterySherdItem}). */
    public static Item registerPotterySherd(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return PotterySherdItem.register(event, id);
    }

    /** Registers an armor trim template and its pattern (see {@link SmithingTemplateItem}). */
    public static ItemTrimTemplate registerTrimTemplate(RegistryEvent.Register<Item> event, ResourceLocation patternId) {
        return SmithingTemplateItem.register(event, patternId);
    }

    /** Registers an armor trim template and its pattern, with 1.20's decal flag. */
    public static ItemTrimTemplate registerTrimTemplate(RegistryEvent.Register<Item> event, ResourceLocation patternId, boolean decal) {
        return SmithingTemplateItem.register(event, patternId, decal);
    }

    // ---- Bundle contents helpers ----

    public static List<ItemStack> bundleItems(ItemStack bundle) {
        return BundleContents.items(bundle);
    }

    public static boolean canItemBeInBundle(ItemStack stack) {
        return BundleContents.canItemBeInBundle(stack);
    }

    public static int bundleSelectedItem(ItemStack bundle) {
        return BundleContents.selectedItem(bundle);
    }

    public static ItemStack bundleSelectedStack(ItemStack bundle) {
        return BundleContents.selectedStack(bundle);
    }

    public static void bundleToggleSelected(ItemStack bundle, int index) {
        BundleContents.toggleSelectedItem(bundle, index);
    }

    public static int bundleItemsToShow(int size) {
        return BundleContents.numberOfItemsToShow(size);
    }

    public static int bundleNextScroll(double amount, int current, int count) {
        return BundleContents.nextScrollWheelSelection(amount, current, count);
    }
}
