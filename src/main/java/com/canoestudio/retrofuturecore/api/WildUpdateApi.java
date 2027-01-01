package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturethewildupdate.frog.FrogSpawns;

import com.canoestudio.retrofuturethewildupdate.frog.FrogVariant;

import java.util.List;

import net.minecraft.world.biome.Biome;

import net.minecraft.world.World;

import net.minecraft.util.math.BlockPos;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturethewildupdate.items.GoatHorns;
import com.canoestudio.retrofuturethewildupdate.items.ItemGoatHorn;
import com.canoestudio.retrofuturethewildupdate.sculk.SculkTags;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Wild Update's extension points for other mods: goat horns and the sculk replaceability rule.
 */
public final class WildUpdateApi {

    private WildUpdateApi() {
    }

    /** @return a goat horn item stack; screaming for a screaming goat's horn, goat the goat's UUID (may be null) */
    public static ItemStack createGoatHorn(boolean screaming, UUID goat) {
        return GoatHorns.create(screaming, goat);
    }

    /** Drops a goat horn from a goat that just rammed a block. */
    public static EntityItem dropGoatHorn(EntityLivingBase goat, boolean screaming) {
        return GoatHorns.drop(goat, screaming);
    }

    /** @return true when a state may be replaced by sculk during world generation (or by a catalyst in play) */
    public static boolean isSculkReplaceable(IBlockState state, boolean worldGen) {
        return SculkTags.replaceable(state, worldGen);
    }

    // ------------------------------------------------------------------------------------------
    // Goat horns (in InstrumentItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in goat horn, or null while the items stream is off */
    @Nullable
    public static ItemGoatHorn goatHorn() {
        return InstrumentItem.builtIn();
    }

    /** Registers a goat horn of your own with the built-in goat horn's behaviour and client model (see {@link InstrumentItem}). */
    @Nullable
    public static ItemGoatHorn registerGoatHorn(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return InstrumentItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // Recovery compass (in RecoveryCompassItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in recovery compass, or null while the items stream is off */
    @Nullable
    public static Item recoveryCompass() {
        return RecoveryCompassItem.builtIn();
    }

    /** Registers a recovery compass of your own with the built-in needle and client model (see {@link RecoveryCompassItem}). */
    @Nullable
    public static Item registerRecoveryCompass(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return RecoveryCompassItem.register(event, id);
    }

    // ---- Frogs ----

    public static FrogVariant frogVariant(int index) {
        return FrogVariant.byIndex(index);
    }

    public static FrogVariant frogVariant(String id) {
        return FrogVariant.byId(id);
    }

    public static FrogVariant frogVariantFor(Biome biome) {
        return FrogSpawns.variantFor(biome);
    }

    public static boolean frogSpawnsIn(Biome biome) {
        return FrogSpawns.spawnsIn(biome);
    }

    public static void addFrogSpawns(Biome biome) {
        FrogSpawns.addSpawns(biome);
    }

    public static List<Biome> frogSpawnBiomes() {
        return FrogSpawns.spawnBiomes();
    }

    public static boolean frogSpawnableOn(Block block) {
        return FrogSpawns.spawnableOn(block);
    }

    public static boolean frogCanSpawnAt(World world, BlockPos pos) {
        return FrogSpawns.canSpawnAt(world, pos);
    }
}
