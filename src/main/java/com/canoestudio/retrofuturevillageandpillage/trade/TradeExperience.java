package com.canoestudio.retrofuturevillageandpillage.trade;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;

public final class TradeExperience {

    private static final int LEVEL_UP_BONUS = 5;

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityXPOrb)) {
            return;
        }

        EntityXPOrb orb = (EntityXPOrb) event.getEntity();

        // 1.12.2 drops a trade's orb exactly half a block above a villager that is mid-trade. Nothing
        // else puts an orb in that spot at that moment.
        AxisAlignedBB at = new AxisAlignedBB(orb.posX, orb.posY - 0.5D, orb.posZ,
                orb.posX, orb.posY - 0.5D, orb.posZ).grow(0.01D);
        List<EntityVillager> villagers = event.getWorld().getEntitiesWithinAABB(EntityVillager.class, at);

        for (EntityVillager villager : villagers) {
            if (villager.getCustomer() != null && Math.abs(villager.posY + 0.5D - orb.posY) < 0.01D) {
                orb.xpValue = 3 + villager.getRNG().nextInt(4);
                return;
            }
        }
    }

    static void levelUpBonus(EntityVillager villager) {
        villager.world.spawnEntity(new EntityXPOrb(villager.world,
                villager.posX, villager.posY + 0.5D, villager.posZ, LEVEL_UP_BONUS));
    }
}
