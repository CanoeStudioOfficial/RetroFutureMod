package com.canoestudio.retrofuturevillageandpillage.network;

import io.netty.buffer.ByteBuf;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.InventoryMerchant;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import javax.annotation.Nullable;

import java.lang.reflect.Field;

public class PacketRefillTrade implements IMessage {

    private int recipeIndex;

    private boolean replace;

    public PacketRefillTrade() {
    }

    public PacketRefillTrade(int recipeIndex, boolean replace) {
        this.recipeIndex = recipeIndex;
        this.replace = replace;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.recipeIndex = buf.readInt();
        this.replace = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.recipeIndex);
        buf.writeBoolean(this.replace);
    }

    public static class Handler implements IMessageHandler<PacketRefillTrade, IMessage> {

        public static void forget(EntityPlayerMP player) {
            LAST_INDEX.remove(player.getUniqueID());
        }

        private static final java.util.Map<java.util.UUID, Integer> LAST_INDEX =
                new java.util.HashMap<java.util.UUID, Integer>();

        @Nullable
        private static Field merchant;

        private static boolean resolved;

        @Override
        public IMessage onMessage(final PacketRefillTrade message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;

            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    refill(player, message.recipeIndex, message.replace);
                }
            });

            return null;
        }

        private static void refill(EntityPlayerMP player, int index, boolean replace) {
            if (!(player.openContainer instanceof ContainerMerchant)) {
                return;
            }

            // Not while the player is holding something on the cursor. Moving stacks underneath a
            // drag in progress is how an item ends up belonging to nobody.
            if (!player.inventory.getItemStack().isEmpty()) {
                return;
            }

            ContainerMerchant container = (ContainerMerchant) player.openContainer;
            InventoryMerchant inventory = container.getMerchantInventory();

            MerchantRecipeList recipes = recipesOf(inventory, player);
            if (recipes == null || index < 0 || index >= recipes.size()) {
                return;
            }

            MerchantRecipe recipe = recipes.get(index);

            // This very trade is loaded and ready to go, so there is nothing to do and nothing to
            // say.
            //
            // This is the whole difference between a refill that helps and one that fights the
            // player. Holding the key down asks this question many times a second; answering it by
            // moving items and re-sending the window each time overwrites whatever the client had
            // predicted for the click it just made, so the click appears to do nothing at all.
            //
            // It has to be this trade, though. 1.12.2 fills the result slot whenever the loaded
            // items pay for any trade at all, so testing only "is the result slot full" left a click
            // on trade B doing nothing while trade A's items sat in the slots. The game swaps.
            if (!inventory.getStackInSlot(2).isEmpty() && loadedFor(inventory, recipe)) {
                return;
            }

            // 1.14's moveFromInventoryToPaymentSlot, in order: empty both slots back to the player,
            // give up entirely if either will not fit, and only load the cost if both came away
            // empty. The leftovers matter - a slot holding sixteen paper against a trade that costs
            // twenty-four is why it has to clear before it fills.

            if (!giveBack(player, container, inventory, 0) || !giveBack(player, container, inventory, 1)) {
                return;
            }

            if (!inventory.getStackInSlot(0).isEmpty() || !inventory.getStackInSlot(1).isEmpty()) {
                return;
            }

            boolean moved = load(container, inventory, 0, recipe.getItemToBuy());
            moved |= load(container, inventory, 1, recipe.getSecondItemToBuy());

            if (!moved) {
                return;
            }

            container.setCurrentRecipeIndex(index);
            inventory.markDirty();
            container.detectAndSendChanges();

            // Said in full, because the client has been predicting clicks of its own and its idea of
            // these slots is now out of date. Only ever reached when something actually moved.
            player.sendContainerToPlayer(container);

        }

        public static void topUp(EntityPlayerMP player) {
            if (!ModConfig.display.autoRefillWhileTrading) {
                return;
            }

            if (!(player.openContainer instanceof ContainerMerchant)) {
                return;
            }

            Integer index = LAST_INDEX.get(player.getUniqueID());
            if (index != null) {
                // refill() returns immediately unless the trade actually cannot proceed.
                refill(player, index.intValue(), false);
            }
        }

        private static boolean loadedFully(InventoryMerchant inventory, int slot, ItemStack wanted) {
            if (wanted.isEmpty()) {
                return inventory.getStackInSlot(slot).isEmpty();
            }

            ItemStack held = inventory.getStackInSlot(slot);
            return !held.isEmpty() && matches(wanted, held)
                    && held.getCount() >= wanted.getMaxStackSize();
        }

        private static boolean giveBack(EntityPlayerMP player, ContainerMerchant container,
                                        InventoryMerchant inventory, int slot) {
            ItemStack held = inventory.getStackInSlot(slot);
            if (held.isEmpty()) {
                return true;
            }

            // Whatever does not fit stays in the slot. addItemStackToInventory answers true when
            // any part of the stack went in, so treating that as "all of it" and clearing the slot
            // deleted the remainder - which is what this did, to a player with a nearly full
            // inventory, every time they changed trade. 1.14's mergeItemStack leaves the rest where
            // it was and the move is abandoned, and so does this.
            ItemStack rest = held.copy();
            player.inventory.addItemStackToInventory(rest);

            inventory.setInventorySlotContents(slot, rest.isEmpty() ? ItemStack.EMPTY : rest);
            return rest.isEmpty();
        }

        private static boolean load(ContainerMerchant container, InventoryMerchant inventory,
                                    int slot, ItemStack wanted) {
            if (wanted.isEmpty()) {
                return false;
            }

            boolean moved = false;

            // Slots 3 to 38 are the player's inventory on this container - the same range 1.14
            // scans, and the reason armour and the offhand are left alone.
            for (int i = 3; i < 39; i++) {
                ItemStack candidate = container.inventorySlots.get(i).getStack();

                if (candidate.isEmpty() || !matches(wanted, candidate)) {
                    continue;
                }

                ItemStack held = inventory.getStackInSlot(slot);
                int have = held.isEmpty() ? 0 : held.getCount();
                int take = Math.min(wanted.getMaxStackSize() - have, candidate.getCount());

                if (take <= 0) {
                    break;
                }

                ItemStack filled = candidate.copy();
                filled.setCount(have + take);
                candidate.shrink(take);

                inventory.setInventorySlotContents(slot, filled);
                moved = true;

                if (have + take >= wanted.getMaxStackSize()) {
                    break;
                }
            }

            return moved;
        }

        @Nullable
        private static MerchantRecipeList recipesOf(InventoryMerchant inventory, EntityPlayerMP player) {
            Field field = merchantField();
            if (field == null) {
                return null;
            }

            try {
                IMerchant merchant = (IMerchant) field.get(inventory);
                return merchant == null ? null : merchant.getRecipes(player);
            } catch (IllegalAccessException e) {
                return null;
            }
        }

        @Nullable
        private static Field merchantField() {
            if (resolved) {
                return merchant;
            }

            resolved = true;

            for (Field field : InventoryMerchant.class.getDeclaredFields()) {
                if (IMerchant.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    merchant = field;
                    return merchant;
                }
            }

            RetroFutureVillageAndPillage.LOGGER.warn(
                    "Could not find the merchant behind a trade screen; refilling is off.");
            return null;
        }

        private static boolean matches(ItemStack wanted, ItemStack candidate) {
            return ItemStack.areItemsEqual(wanted, candidate)
                    && (!wanted.hasTagCompound() || candidate.hasTagCompound()
                        && net.minecraft.nbt.NBTUtil.areNBTEquals(
                                wanted.getTagCompound(), candidate.getTagCompound(), false));
        }

        private static boolean loadedFor(InventoryMerchant inventory, MerchantRecipe recipe) {
            ItemStack a = inventory.getStackInSlot(0);
            ItemStack b = inventory.getStackInSlot(1);
            ItemStack first = recipe.getItemToBuy();
            ItemStack second = recipe.getSecondItemToBuy();

            return pays(a, first) && pays(b, second) || pays(b, first) && pays(a, second);
        }

        private static boolean pays(ItemStack held, ItemStack wanted) {
            return wanted.isEmpty() ? held.isEmpty() : !held.isEmpty() && matches(wanted, held);
        }
    }
}
