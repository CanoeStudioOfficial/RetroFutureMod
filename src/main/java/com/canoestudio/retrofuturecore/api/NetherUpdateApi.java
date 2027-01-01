package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturenetherupdate.piglin.Bartering;

import com.canoestudio.retrofuturenetherupdate.biome.NetherApiCompat;

import java.util.List;

import net.minecraft.item.ItemStack;

import com.canoestudio.retrofuturenetherupdate.piglin.EntityPiglin;

import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomes;
import com.canoestudio.retrofuturenetherupdate.biome.WorldProviderNether;
import com.canoestudio.retrofuturenetherupdate.blocks.ItemLodestoneCompass;
import com.canoestudio.retrofuturenetherupdate.strider.ItemWarpedFungusOnAStick;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;

/**
 * Nether Update's Nether biomes for other mods: which Nether biome kind a biome is, which kind a position sits in,
 * and the client fog color hook for the Nether provider.
 */
public final class NetherUpdateApi {

    private NetherUpdateApi() {
    }

    /** @return the Nether biome kind of a biome, or null for a biome that is not one of the Nether Update's */
    @Nullable
    public static NetherBiomes.Kind kind(Biome biome) {
        return NetherBiomes.of(biome);
    }

    /** @return the registered biome of a kind, or null while it is not registered */
    @Nullable
    public static Biome biome(NetherBiomes.Kind kind) {
        return NetherBiomes.biome(kind);
    }

    /** @return the Nether biome kind at a position in a Nether world, or null */
    @Nullable
    public static NetherBiomes.Kind kindAt(World world, BlockPos pos) {
        return NetherBiomes.at(world, pos);
    }

    /** @return true when this world's Nether runs RetroFuture's Nether biomes */
    public static boolean isActive(World world) {
        return NetherBiomes.active(world);
    }

    /** Sets the base fog color source the Nether provider reads each frame on the client. */
    public static void setFogSource(WorldProviderNether.FogSource source) {
        WorldProviderNether.setFogSource(source);
    }

    // ------------------------------------------------------------------------------------------
    // Lodestone compass (in CompassItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in lodestone compass, or null while the lodestone stream is off */
    @Nullable
    public static ItemLodestoneCompass lodestoneCompass() {
        return CompassItem.builtIn();
    }

    /** Registers a lodestone compass of your own with the built-in binding, needle and client model (see {@link CompassItem}). */
    @Nullable
    public static ItemLodestoneCompass registerLodestoneCompass(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return CompassItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // Warped fungus on a stick (in OnAStickItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in warped fungus on a stick, or null while the striders stream is off */
    @Nullable
    public static ItemWarpedFungusOnAStick warpedFungusOnAStick() {
        return OnAStickItem.builtIn();
    }

    /** Registers a warped fungus on a stick of your own with the built-in steering, boost and client model (see {@link OnAStickItem}). */
    @Nullable
    public static ItemWarpedFungusOnAStick registerWarpedFungusOnAStick(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return OnAStickItem.register(event, id);
    }

    // ---- Nether API compatibility and bartering ----

    public static boolean netherApiLoaded() {
        return NetherApiCompat.loaded();
    }

    public static boolean netherApiHosts(World world) {
        return NetherApiCompat.hosts(world);
    }

    public static List<ItemStack> barteringRoll(EntityPiglin piglin) {
        return Bartering.roll(piglin);
    }
}
