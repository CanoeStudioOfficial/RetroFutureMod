package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;
import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;
import com.canoestudio.retrofuturevillageandpillage.network.PacketTradeList;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

public final class TradeScreen {

    private TradeScreen() {
    }

    static void refresh(EntityVillager villager, int from) {
        EntityPlayer customer = villager.getCustomer();
        MerchantRecipeList recipes = VillagerAccess.getBuyingList(villager);
        if (!(customer instanceof EntityPlayerMP) || !(customer.openContainer instanceof ContainerMerchant) || recipes == null) {
            return;
        }
        if (ModConfig.pricing.demandPricing) {
            int reputation = Gossip.reputation(villager, customer);
            for (int i = Math.max(0, from); i < recipes.size(); i++) {
                MerchantRecipe recipe = recipes.get(i);
                PriceEngine.applyPrice(villager, recipe, TradeKey.of(villager, recipe),
                        Gossip.specialPriceFor(reputation, PriceEngine.multiplierFor(recipe)), customer);
            }
        }
        EntityPlayerMP player = (EntityPlayerMP) customer;
        // A fake player (another mod's machine, a test) has no connection to send on.
        if (player.connection == null || player instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        if (NetworkHandler.channel() != null) {
            NetworkHandler.channel().sendTo(new PacketTradeList(player.openContainer.windowId, recipes), player);
        }
        if (ModConfig.display.showVillagerLevel) {
            NetworkHandler.sendVillagerData(player,
                    VillagerTradeData.getXp(villager),
                    Math.max(VillagerLevel.MIN_LEVEL, VillagerTradeData.getAppliedLevel(villager)),
                    TradeXp.forList(villager, recipes),
                    TradeXp.usesList(recipes),
                    PriceEngine.baseList(villager, recipes));
        }
    }
}
