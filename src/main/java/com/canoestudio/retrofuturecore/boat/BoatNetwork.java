package com.canoestudio.retrofuturecore.boat;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class BoatNetwork {

    public static final String CHANNEL = "retrofuturecore_boat";

    private static SimpleNetworkWrapper channel;

    private BoatNetwork() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(OpenHandler.class, OpenVehicleInventory.class, 0, Side.SERVER);
        channel.registerMessage(LeashHandler.class, LeashSync.class, 1, Side.CLIENT);
    }

    static void leashChanged(Entity boat, int holderId) {
        if (channel != null && !boat.world.isRemote) {
            channel.sendToAllTracking(new LeashSync(boat.getEntityId(), holderId), boat);
        }
    }

    static void leashTo(EntityPlayerMP player, Entity boat, int holderId) {
        if (channel != null) {
            channel.sendTo(new LeashSync(boat.getEntityId(), holderId), player);
        }
    }

    public static final class LeashSync implements IMessage {
        int boat;
        int holder;

        public LeashSync() {
        }

        LeashSync(int boat, int holder) {
            this.boat = boat;
            this.holder = holder;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.boat = buf.readInt();
            this.holder = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.boat);
            buf.writeInt(this.holder);
        }
    }

    public static final class LeashHandler implements IMessageHandler<LeashSync, IMessage> {
        @Override
        public IMessage onMessage(final LeashSync message, MessageContext ctx) {
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
                if (message.holder < 0) {
                    BoatLeash.CLIENT_HOLDERS.remove(message.boat);
                } else {
                    BoatLeash.CLIENT_HOLDERS.put(message.boat, message.holder);
                }
            });
            return null;
        }
    }

    public static void openVehicleInventory() {
        if (channel != null) {
            channel.sendToServer(new OpenVehicleInventory());
        }
    }

    public static boolean open(EntityPlayerMP player) {
        Entity vehicle = player.getRidingEntity();
        if (!(vehicle instanceof EntityWoodChestBoat) || vehicle.isDead) {
            return false;
        }
        player.displayGUIChest((EntityWoodChestBoat) vehicle);
        return true;
    }

    public static final class OpenVehicleInventory implements IMessage {
        public OpenVehicleInventory() {
        }

        @Override
        public void fromBytes(ByteBuf buf) {
        }

        @Override
        public void toBytes(ByteBuf buf) {
        }
    }

    public static final class OpenHandler implements IMessageHandler<OpenVehicleInventory, IMessage> {
        @Override
        public IMessage onMessage(OpenVehicleInventory message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> open(player));
            return null;
        }
    }
}
