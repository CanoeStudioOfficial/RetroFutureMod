package com.canoestudio.retrofuturenetherupdate.structure;

import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Owners;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

final class StructurePalette {

    private StructurePalette() {
    }

    static void preInit() {
        ModernPalette.map("minecraft:iron_chain", () -> Owners.ourBlock("chain"));
    }

    static void init() {
        entity("minecraft:hoglin", "hoglin");
        entity("minecraft:piglin", "piglin");
        entity("minecraft:piglin_brute", "piglin_brute");
    }

    private static void entity(String modern, String ours) {
        ResourceLocation id = new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, ours);
        if (ForgeRegistries.ENTITIES.containsKey(id)) {
            ModernPalette.entity(modern, id);
        }
    }
}
