package com.canoestudio.retrofuturetrailsandtales.wolf;

import com.canoestudio.retrofuturetrailsandtales.network.NetworkHandler;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Stream W's packets (ids 70 and 71 of its block 70-74).
 *
 * <ul>
 *   <li>70, {@link State}: a wolf's variant and body armor, which 1.20 keeps in synced entity data. Sent to a
 *       player who starts tracking the wolf and to every tracker when either changes.</li>
 *   <li>71, {@link ArmorBroke}: the body armor broke - 1.20's entity event 65 (break sound and item particles,
 *       played by each client).</li>
 * </ul>
 * Handlers run on the client thread through {@code wolf.client.WolfClient}, named only inside method bodies.
 */
public final class WolfNetwork {

    public static final int STATE = 70;
    public static final int ARMOR_BROKE = 71;

    private WolfNetwork() {
    }

    public static void register(SimpleNetworkWrapper channel) {
        channel.registerMessage(State.Handler.class, State.class, STATE, Side.CLIENT);
        channel.registerMessage(ArmorBroke.Handler.class, ArmorBroke.class, ARMOR_BROKE, Side.CLIENT);
    }

    static void sendState(EntityWolf wolf, EntityPlayerMP to) {
        WolfData data = WolfData.of(wolf);
        if (data != null && NetworkHandler.channel != null) {
            NetworkHandler.channel.sendTo(new State(wolf.getEntityId(), data.variantIdOrPale(), data.armor), to);
        }
    }

    /**
     * Sends the wolf's state to every player tracking it: through the channel, which gives each player a copy. One
     * FMLProxyPacket sent to two players disconnects the second (its buffer is released by the first).
     */
    static void broadcastState(EntityWolf wolf) {
        WolfData data = WolfData.of(wolf);
        if (data != null && wolf.world instanceof WorldServer && NetworkHandler.channel != null) {
            NetworkHandler.channel.sendToAllTracking(new State(wolf.getEntityId(), data.variantIdOrPale(), data.armor), wolf);
        }
    }

    static void broadcastArmorBroke(EntityWolf wolf, ItemStack broken) {
        if (wolf.world instanceof WorldServer && NetworkHandler.channel != null) {
            NetworkHandler.channel.sendToAllTracking(new ArmorBroke(wolf.getEntityId(), broken), wolf);
        }
    }

    public static final class State implements IMessage {
        public int entity;
        /** The variant's id: a data pack's has no fixed place (RetroFutureCore 1.9.0). */
        public String variant = WolfVariant.PALE.id();
        public ItemStack armor = ItemStack.EMPTY;

        public State() {
        }

        State(int entity, String variant, ItemStack armor) {
            this.entity = entity;
            this.variant = variant;
            this.armor = armor.copy();
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entity = buf.readInt();
            this.variant = ByteBufUtils.readUTF8String(buf);
            this.armor = ByteBufUtils.readItemStack(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entity);
            ByteBufUtils.writeUTF8String(buf, this.variant);
            ByteBufUtils.writeItemStack(buf, this.armor);
        }

        public static final class Handler implements IMessageHandler<State, IMessage> {
            @Override
            public IMessage onMessage(State message, MessageContext ctx) {
                com.canoestudio.retrofuturetrailsandtales.wolf.client.WolfClient.state(message.entity,
                        message.variant, message.armor);
                return null;
            }
        }
    }

    public static final class ArmorBroke implements IMessage {
        public int entity;
        public ItemStack armor = ItemStack.EMPTY;

        public ArmorBroke() {
        }

        ArmorBroke(int entity, ItemStack armor) {
            this.entity = entity;
            this.armor = armor.copy();
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entity = buf.readInt();
            this.armor = ByteBufUtils.readItemStack(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entity);
            ByteBufUtils.writeItemStack(buf, this.armor);
        }

        public static final class Handler implements IMessageHandler<ArmorBroke, IMessage> {
            @Override
            public IMessage onMessage(ArmorBroke message, MessageContext ctx) {
                com.canoestudio.retrofuturetrailsandtales.wolf.client.WolfClient.armorBroke(message.entity, message.armor);
                return null;
            }
        }
    }
}
