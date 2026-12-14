package com.canoestudio.retrofuturenetherupdate.biome;

import com.canoestudio.retrofuturenetherupdate.common.Triggers;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate.MOD_ID)
public final class BiomeVisits {

    private BiomeVisits() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)
                || event.player.dimension != -1 || event.player.ticksExisted % 20 != 0) {
            return;
        }
        NetherBiomes.Kind kind = NetherBiomes.at(event.player.world, new BlockPos(event.player));
        if (kind != null && kind != NetherBiomes.Kind.NETHER_WASTES) {
            Triggers.fire(event.player, "visit_" + kind.id);
        }
    }
}
