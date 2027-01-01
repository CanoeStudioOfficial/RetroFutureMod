package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturegamedrops.sulfur.SulfurContent;

import com.canoestudio.retrofuturegamedrops.camps.CampSettings;

import com.canoestudio.retrofuturegamedrops.sulfurcube.ArchetypeItems;

import com.canoestudio.retrofuturegamedrops.frostbite.EntityIceBall;

import java.util.Set;

import java.util.List;

import net.minecraft.item.ItemStack;

import net.minecraft.entity.Entity;

import com.canoestudio.retrofuturegamedrops.frostbite.ItemIceBall;
import com.canoestudio.retrofuturegamedrops.poplar.wood.AxeStripping;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.function.Function;

/**
 * Game Drops' extension points for other mods: stripping logs with an axe, the same rule table Poplar logs use.
 * Add your own woods from pre-init or init so an axe right-click strips their logs (and plays the axis-aware
 * stripped block).
 */
public final class GameDropsApi {

    private GameDropsApi() {
    }

    /** Adds stripping pairs: each log block in the map strips to the block it maps to. */
    public static void addStripping(Map<Block, Block> pairs) {
        AxeStripping.add(pairs);
    }

    /** Adds one stripping rule: answers the stripped state for a log state, or null for anything else. */
    public static void addStrippingRule(Function<IBlockState, IBlockState> rule) {
        AxeStripping.addRule(rule);
    }

    /** @return the stripped state of a log state, or null when no rule strips it */
    public static IBlockState stripped(IBlockState state) {
        return AxeStripping.stripped(state);
    }

    // ------------------------------------------------------------------------------------------
    // Ice balls (in IceBallItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in ice ball, or null while the frostbite stream is off */
    @Nullable
    public static ItemIceBall iceBall() {
        return IceBallItem.builtIn();
    }

    /** Registers an ice ball of your own with the built-in throwing, impact, dispenser behaviour and client model (see {@link IceBallItem}). */
    @Nullable
    public static ItemIceBall registerIceBall(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return IceBallItem.register(event, id);
    }

    // ---- Ice ball, archetypes, camps and sulfur ----

    public static boolean iceBallDeflectedBy(Entity target) {
        return EntityIceBall.deflectedBy(target);
    }

    public static boolean archetypeSwallowable(ItemStack stack) {
        return ArchetypeItems.swallowable(stack);
    }

    public static Set<Item> archetypeItems() {
        return ArchetypeItems.items();
    }

    public static boolean archetypeExtra(String entry) {
        return ArchetypeItems.extra(entry);
    }

    public static void buildArchetypes() {
        ArchetypeItems.build();
    }

    public static CampSettings campSettings() {
        return CampSettings.get();
    }

    public static List<String> campStructureTag(String idOrTag) {
        return CampSettings.structureTag(idOrTag);
    }

    public static boolean sulfurEnabled() {
        return SulfurContent.enabled();
    }
}
