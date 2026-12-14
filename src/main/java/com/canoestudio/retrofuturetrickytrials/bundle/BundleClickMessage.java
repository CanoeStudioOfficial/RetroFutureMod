package com.canoestudio.retrofuturetrickytrials.bundle;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class BundleClickMessage implements IMessage {

    int windowId;
    int slot;
    boolean primary;

    public BundleClickMessage() {
    }

    public BundleClickMessage(int windowId, int slot, boolean primary) {
        this.windowId = windowId;
        this.slot = slot;
        this.primary = primary;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.windowId = buf.readInt();
        this.slot = buf.readShort();
        this.primary = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeShort(this.slot);
        buf.writeBoolean(this.primary);
    }

    public static boolean apply(EntityPlayerMP player, int windowId, int slot, boolean primary) {
        Container container = player.openContainer;
        if (container == null || container.windowId != windowId || slot < 0 || slot >= container.inventorySlots.size()
                || player.isSpectator()) {
            return false;
        }
        boolean done = BundleClicks.click(container.getSlot(slot), primary, player);
        if (done) {
            container.detectAndSendChanges();
            player.updateHeldItem();
        } else {
            // The client saw something else: give it the real slots and cursor.
            player.sendContainerToPlayer(container);
        }
        return done;
    }

    public static final class Handler implements IMessageHandler<BundleClickMessage, IMessage> {
        @Override
        public IMessage onMessage(final BundleClickMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(player, message.windowId, message.slot, message.primary));
            return null;
        }
    }
}
