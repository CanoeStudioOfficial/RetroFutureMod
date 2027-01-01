package com.canoestudio.retrofuturenetherupdate.compat;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.netherite.NetheriteContent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;

/**
 * Extra Golems (modid {@code golems}) compat: a netherite golem, built like its other golems from four blocks of
 * netherite and a pumpkin. Extra Golems for 1.12.2 has no netherite (its own netherite golem is 1.16+), so this mod
 * adds one through its {@code GolemLookup}. Without Extra Golems nothing is registered and netherite builds nothing.
 * This class names no Extra Golems type; {@link ExtraGolemsContent} does, and is loaded only when the mod is present.
 */
@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class ExtraGolemsCompat {

    public static final String MOD_ID = "golems";

    private ExtraGolemsCompat() {
    }

    public static boolean active() {
        return ModIds.loaded(MOD_ID) && NetheriteContent.enabled();
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (active()) {
            ExtraGolemsContent.registerEntities(event.getRegistry());
        }
    }

    /** From the mod's init, once the netherite block exists. */
    public static void init() {
        if (active()) {
            ExtraGolemsContent.init();
        }
    }

    /** From the client setup (a client-only class, so a server never loads it). */
    public static void initClient() {
        if (active()) {
            ExtraGolemsClient.init();
        }
    }
}
