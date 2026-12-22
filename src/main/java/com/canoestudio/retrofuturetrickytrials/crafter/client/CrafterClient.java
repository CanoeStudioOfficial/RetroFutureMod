package com.canoestudio.retrofuturetrickytrials.crafter.client;

import com.canoestudio.retrofuturetrickytrials.common.Guis;
import com.canoestudio.retrofuturetrickytrials.crafter.ContainerCrafter;
import com.canoestudio.retrofuturetrickytrials.crafter.CrafterContent;
import com.canoestudio.retrofuturetrickytrials.crafter.TileEntityCrafter;

import net.minecraft.tileentity.TileEntity;

/** The crafter's screen; called from the mod's pre-init on a client only. */
public final class CrafterClient {

    private CrafterClient() {
    }

    public static void init() {
        if (!CrafterContent.enabled()) {
            return;
        }
        Guis.screen(CrafterContent.GUI, (player, world, pos) -> {
            TileEntity te = world.getTileEntity(pos);
            return te instanceof TileEntityCrafter ? new GuiCrafter(player.inventory, new ContainerCrafter(player.inventory, (TileEntityCrafter) te)) : null;
        });
    }
}
