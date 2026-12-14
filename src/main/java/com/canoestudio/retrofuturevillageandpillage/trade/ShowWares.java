package com.canoestudio.retrofuturevillageandpillage.trade;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;
import com.canoestudio.retrofuturevillageandpillage.home.HomeSite;
import com.canoestudio.retrofuturevillageandpillage.home.PanicWatch;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class ShowWares {

    private static final double FOCUS_RANGE_SQ = 16.0D;

    private static final double KEEP_RANGE_SQ = 17.0D;

    private static final int SHOWING_TICKS = 900;
    private static final int IDLE_TICKS = 40;

    private static final int CYCLE_TICKS = 40;

    private static final Map<EntityVillager, Showing> SHOWING = new WeakHashMap<EntityVillager, Showing>();

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof EntityVillager) || event.getEntity().world.isRemote) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();
        Showing showing = SHOWING.get(villager);

        if (!mayShow(villager)) {
            if (showing != null || !villager.getHeldItemMainhand().isEmpty()) {
                stop(villager);
            }
            return;
        }

        if (showing == null) {
            EntityPlayer player = playerToFocusOn(villager);
            if (player == null) {
                // Nobody to show anything to. Also clears an item left in the hand by a save made
                // mid-show, which the world remembers and this does not.
                if (!villager.getHeldItemMainhand().isEmpty()) {
                    stop(villager);
                }
                return;
            }
            showing = new Showing(player);
            SHOWING.put(villager, showing);
        }

        EntityPlayer player = showing.player;
        if (!player.isEntityAlive() || player.world != villager.world
                || player.getDistanceSq(villager) > KEEP_RANGE_SQ || showing.remaining <= 0) {
            stop(villager);
            return;
        }

        villager.getLookHelper().setLookPositionWithEntity(player, 30.0F, 30.0F);
        showing.update(villager, player.getHeldItemMainhand());
        showing.remaining--;
    }

    private static boolean mayShow(EntityVillager villager) {
        return ModConfig.display.showTradeItems
                && villager.isEntityAlive()
                && !villager.isChild()
                && villager.getCustomer() == null
                && !HomeSite.isSleeping(villager)
                && !com.canoestudio.retrofuturevillageandpillage.home.EntityAISleep.isBedtime(villager)
                && !PanicWatch.isPanicking(villager);
    }

    @Nullable
    private static EntityPlayer playerToFocusOn(EntityVillager villager) {
        EntityPlayer nearest = villager.world.getClosestPlayerToEntity(villager, Math.sqrt(FOCUS_RANGE_SQ));
        if (nearest == null || nearest.isSpectator() || !villager.canEntityBeSeen(nearest)) {
            return null;
        }
        return nearest;
    }

    private static void stop(EntityVillager villager) {
        SHOWING.remove(villager);
        villager.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    private static final class Showing {
        final EntityPlayer player;
        ItemStack lastHeld = ItemStack.EMPTY;
        boolean seen;
        final List<ItemStack> wares = new ArrayList<ItemStack>();
        int remaining = IDLE_TICKS;
        int cycle;
        int index;

        Showing(EntityPlayer player) {
            this.player = player;
        }

        void update(EntityVillager villager, ItemStack held) {
            if (!this.seen || !ItemStack.areItemsEqual(this.lastHeld, held)) {
                this.seen = true;
                this.lastHeld = held.copy();
                this.wares.clear();
                this.cycle = 0;
                this.index = 0;

                if (!held.isEmpty()) {
                    findWares(villager, held);
                    if (!this.wares.isEmpty()) {
                        this.remaining = SHOWING_TICKS;
                        hold(villager, this.wares.get(0));
                    }
                }
            }

            if (this.wares.isEmpty()) {
                villager.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
                this.remaining = Math.min(this.remaining, IDLE_TICKS);
                return;
            }

            if (this.wares.size() >= 2 && ++this.cycle >= CYCLE_TICKS) {
                this.cycle = 0;
                this.index = (this.index + 1) % this.wares.size();
                hold(villager, this.wares.get(this.index));
            }
        }

        private void findWares(EntityVillager villager, ItemStack held) {
            MerchantRecipeList recipes = VillagerAccess.getBuyingList(villager);
            if (recipes == null) {
                return;
            }

            for (MerchantRecipe recipe : recipes) {
                if (recipe.isRecipeDisabled()) {
                    continue;
                }
                if (ItemStack.areItemsEqual(held, recipe.getItemToBuy())
                        || ItemStack.areItemsEqual(held, recipe.getSecondItemToBuy())) {
                    this.wares.add(recipe.getItemToSell().copy());
                }
            }
        }

        private static void hold(EntityVillager villager, ItemStack stack) {
            villager.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, stack.copy());
            // On show only: the game never drops a trade item a villager is holding up.
            villager.setDropChance(EntityEquipmentSlot.MAINHAND, 0.0F);
        }
    }
}
