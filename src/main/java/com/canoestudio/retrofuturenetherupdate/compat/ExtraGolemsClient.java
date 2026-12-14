package com.canoestudio.retrofuturenetherupdate.compat;

import com.golems.renders.RenderGolem;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

/** Client half of {@link ExtraGolemsCompat}: Extra Golems' own golem renderer draws the netherite golem. */
final class ExtraGolemsClient {

    private ExtraGolemsClient() {
    }

    static void init() {
        RenderingRegistry.registerEntityRenderingHandler(EntityNetheriteGolem.class, RenderGolem::new);
    }
}
