package com.canoestudio.retrofuturetrailsandtales.structure;

import net.minecraft.init.Items;
import net.minecraft.item.Item;

public final class JukeboxHooks {

    public static final int RELIC_SIGNAL = 14;

    private JukeboxHooks() {
    }

    public static int signal(int vanilla) {
        Item relic = StructuresContent.relic;
        if (relic == null || !StructuresContent.enabled()) {
            return vanilla;
        }
        return vanilla == Item.getIdFromItem(relic) + 1 - Item.getIdFromItem(Items.RECORD_13) ? RELIC_SIGNAL : vanilla;
    }
}
