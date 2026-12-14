package com.canoestudio.retrofuturecore.locate;

import com.canoestudio.retrofuturecore.structure.NetherStructureSlots;
import com.canoestudio.retrofuturecore.structure.VanillaPlacements;
import com.canoestudio.retrofuturecore.worldgen.ModernTemples;
import com.canoestudio.retrofuturecore.worldgen.StructurePlacements;

public final class VanillaLocate {

    private VanillaLocate() {
    }

    public static void register() {
        legacy("minecraft:stronghold", "Stronghold");
        legacy("minecraft:monument", "Monument");
        legacy("minecraft:mansion", "Mansion");
        legacy("minecraft:end_city", "EndCity");
        legacy("minecraft:mineshaft", "Mineshaft");
        legacy("#minecraft:village", "Village");

        StructureLocate.placement("minecraft:nether_complexes/fortress", world -> {
            if (world.provider.getDimension() != -1 || !NetherStructureSlots.fortressRuleActive()
                    || !NetherStructureSlots.drives(world)) {
                return null;
            }
            return new StructureLocate.Grid(VanillaPlacements.V1_16_5.NETHER_BRIDGE,
                    (x, z) -> NetherStructureSlots.fortressStartsAt(world, x, z) ? "minecraft:fortress" : null);
        }, "minecraft:fortress");
        legacy("minecraft:fortress", "Fortress");

        if (StructurePlacements.isAtLeast("1.13")) {
            String[] ids = ModernTemples.ids();
            for (int i = 0; i < ids.length; i++) {
                final int kind = i;
                final String id = ids[i];
                StructureLocate.placement(id + "s", world -> {
                    ModernTemples temples = ModernTemples.of(world);
                    return temples == null ? null
                            : new StructureLocate.Grid(temples.grid(kind), (x, z) -> temples.kindAt(world, x, z) == kind ? id : null);
                }, id);
            }
        }
    }

    private static void legacy(String idOrTag, final String name) {
        StructureLocate.finder(idOrTag, (world, from) -> world.findNearestStructure(name, from, false));
    }
}
