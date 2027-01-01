package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturelushcave.amethyst.ItemSpyglass;
import com.canoestudio.retrofuturelushcave.glowsquid.ItemGlowItemFrame;
import com.canoestudio.retrofuturelushcave.height.HeightHooks;
import com.canoestudio.retrofuturelushcave.height.Heights;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;

/**
 * Caves &amp; Cliffs' extended world height (y -64 to 319) for other mods: read a world's actual range through
 * {@link Heights}, never vanilla's fixed 0..255. Every method works whether or not the world was extended (a vanilla
 * world answers 0, 256 and not extended).
 */
public final class CavesAndCliffsApi {

    private CavesAndCliffsApi() {
    }

    public static int minY(World world) {
        return Heights.minY(world);
    }

    public static int maxY(World world) {
        return Heights.maxY(world);
    }

    public static int topY(World world) {
        return Heights.topY(world);
    }

    /** @return true when this world runs at the extended range (y -64 to 319) */
    public static boolean isExtended(World world) {
        return Heights.isExtended(world);
    }

    /** @return true when the world has any extended sections (below 0 or above 255) */
    public static boolean isTall(World world) {
        return Heights.isTall(world);
    }

    /** {@code World.getHeight(x, z)} for an extended world: never below 0, since 0 means nothing in the column. */
    public static int surfaceHeight(int height) {
        return HeightHooks.surfaceHeight(height);
    }

    // ------------------------------------------------------------------------------------------
    // Spyglass (in SpyglassItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in spyglass, or null while the amethyst stream is off */
    @Nullable
    public static ItemSpyglass spyglass() {
        return SpyglassItem.builtIn();
    }

    /** Registers a spyglass of your own with the built-in spyglass's behaviour and client models (see {@link SpyglassItem}). */
    @Nullable
    public static ItemSpyglass registerSpyglass(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return SpyglassItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // Glow item frame (in GlowItemFrameItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in glow item frame, or null while the glow squid stream is off */
    @Nullable
    public static ItemGlowItemFrame glowItemFrame() {
        return GlowItemFrameItem.builtIn();
    }

    /** Registers a glow item frame of your own with the built-in placement, drops and client model (see {@link GlowItemFrameItem}). */
    @Nullable
    public static ItemGlowItemFrame registerGlowItemFrame(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return GlowItemFrameItem.register(event, id);
    }
}
