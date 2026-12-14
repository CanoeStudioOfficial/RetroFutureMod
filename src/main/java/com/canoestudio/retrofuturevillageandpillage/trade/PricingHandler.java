package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;
import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class PricingHandler {

    @SubscribeEvent
    public void onContainerClosed(PlayerContainerEvent.Close event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            com.canoestudio.retrofuturevillageandpillage.network.PacketRefillTrade.Handler
                    .forget((EntityPlayerMP) event.getEntityPlayer());
        }

        returnPayment(event);
    }

    private static void returnPayment(PlayerContainerEvent.Close event) {
        if (event.getEntityPlayer().world.isRemote
                || !(event.getContainer() instanceof net.minecraft.inventory.ContainerMerchant)) {
            return;
        }

        net.minecraft.inventory.InventoryMerchant payment =
                ((net.minecraft.inventory.ContainerMerchant) event.getContainer()).getMerchantInventory();

        for (int slot = 0; slot < 2; slot++) {
            net.minecraft.item.ItemStack held = payment.getStackInSlot(slot);
            if (held.isEmpty()) {
                continue;
            }

            net.minecraft.item.ItemStack rest = held.copy();
            event.getEntityPlayer().inventory.addItemStackToInventory(rest);
            payment.setInventorySlotContents(slot, rest.isEmpty() ? net.minecraft.item.ItemStack.EMPTY : rest);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityVillager)) {
            return;
        }

        // Prices belong to the server's copy of the trades; the client receives the result.
        if (event.getWorld().isRemote || event.isCanceled()) {
            return;
        }

        if (!VillagerAccess.isAvailable()) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getTarget();

        // A villager already serving someone else will not open a second screen, and its recipes
        // are mid-session with prices applied. Leave them alone.
        if (villager.getCustomer() != null || villager.isChild()) {
            return;
        }

        // A villager with a career but no trades yet gets its first level from this mod rather than
        // from vanilla, which would skip a level - see TradeTables.adopt. Here as well as on its
        // tick, so a player opening the screen straight after it spawned does not get there first.
        if (VillagerAccess.getBuyingList(villager) == null) {
            TradeTables.adopt(villager);
        }

        MerchantRecipeList recipes = VillagerAccess.getBuyingList(villager);

        // Send the level data before pricing, and independently of it. The two features are
        // separately switchable, and the client needs the experience figures whether or not prices
        // are being adjusted.
        if (ModConfig.display.showVillagerLevel && event.getEntityPlayer() instanceof EntityPlayerMP) {
            NetworkHandler.sendVillagerData(
                    (EntityPlayerMP) event.getEntityPlayer(),
                    VillagerTradeData.getXp(villager),
                    displayLevel(villager),
                    TradeXp.forList(villager, recipes),
                    TradeXp.usesList(recipes),
                    PriceEngine.baseList(villager, recipes));
        }

        if (!ModConfig.pricing.demandPricing || recipes == null) {
            // A null list means vanilla has not built one yet. It will when the screen opens, and
            // our next poll records the base prices; pricing starts from the interaction after this.
            return;
        }

        // What this villager thinks of this player, priced in. 1.14 works this out in
        // updateSpecialPrices immediately before setting the customer, for exactly this reason: the
        // discount belongs to the player who opened the screen, not to the trade.
        int reputation = Gossip.reputation(villager, event.getEntityPlayer());

        for (MerchantRecipe recipe : recipes) {
            int standing = Gossip.specialPriceFor(reputation, PriceEngine.multiplierFor(recipe));

            PriceEngine.applyPrice(villager, recipe, TradeKey.of(villager, recipe), standing,
                    event.getEntityPlayer());
        }
    }

    private int displayLevel(EntityVillager villager) {
        int applied = VillagerTradeData.getAppliedLevel(villager);
        return applied > 0 ? applied : VillagerLevel.levelFor(VillagerTradeData.getXp(villager));
    }
}
