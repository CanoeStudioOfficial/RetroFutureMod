package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofutureupdateaquatic.conduit.BlockConduit;

import com.canoestudio.retrofutureupdateaquatic.conduit.ConduitContent;

import com.canoestudio.retrofutureupdateaquatic.trident.EnchantmentTrident;
import com.canoestudio.retrofutureupdateaquatic.trident.ItemTrident;
import com.canoestudio.retrofutureupdateaquatic.trident.TridentContent;

import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;

/**
 * Update Aquatic's trident for other mods: the registered trident item, its enchantment type and the four trident
 * enchantments, their levels on a stack, and the trident death message.
 */
public final class UpdateAquaticApi {

    private UpdateAquaticApi() {
    }

    /** @return true while the trident stream is enabled */
    public static boolean enabled() {
        return TridentContent.enabled();
    }

    /** @return the registered trident item, or null while the stream is off */
    @Nullable
    public static ItemTrident trident() {
        return TridentContent.trident();
    }

    /** @return the enchantment type only tridents take (Loyalty, Riptide, Impaling, Channeling) */
    public static EnumEnchantmentType tridentType() {
        return TridentContent.tridentType();
    }

    @Nullable
    public static EnchantmentTrident loyalty() {
        return TridentContent.loyalty();
    }

    @Nullable
    public static EnchantmentTrident riptide() {
        return TridentContent.riptide();
    }

    @Nullable
    public static EnchantmentTrident impaling() {
        return TridentContent.impaling();
    }

    @Nullable
    public static EnchantmentTrident channeling() {
        return TridentContent.channeling();
    }

    public static int loyaltyLevel(ItemStack stack) {
        return TridentContent.loyaltyLevel(stack);
    }

    public static int riptideLevel(ItemStack stack) {
        return TridentContent.riptideLevel(stack);
    }

    public static int impalingLevel(ItemStack stack) {
        return TridentContent.impalingLevel(stack);
    }

    public static int channelingLevel(ItemStack stack) {
        return TridentContent.channelingLevel(stack);
    }

    /** 1.14.4's {@code DamageSource.causeTridentDamage}: death messages "death.attack.trident". */
    public static DamageSource tridentDamage(Entity trident, Entity thrower) {
        return TridentContent.tridentDamage(trident, thrower);
    }

    /**
     * Registers a trident of your own with the built-in trident's stats and its client models (see {@link TridentItem}).
     * Same as {@link TridentItem#register}.
     */
    @Nullable
    public static ItemTrident registerTrident(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return TridentItem.register(event, id);
    }

    /** @return true for any trident item, built-in or registered through this API */
    public static boolean isTrident(ItemStack stack) {
        return TridentItem.isTrident(stack);
    }

    // ---- Conduit ----

    public static boolean conduitEnabled() {
        return ConduitContent.enabled();
    }

    public static BlockConduit conduit() {
        return ConduitContent.conduit();
    }

    public static Item nautilusShell() {
        return ConduitContent.nautilusShell();
    }

    public static Item heartOfTheSea() {
        return ConduitContent.heartOfTheSea();
    }
}
