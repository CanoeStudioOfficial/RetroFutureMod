package com.canoestudio.retrofuturevillageandpillage.network;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class NetworkHandler {

    private static final String CHANNEL = RetroFutureVillageAndPillage.MOD_ID;

    private static SimpleNetworkWrapper channel;

    private NetworkHandler() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(PacketVillagerData.Handler.class, PacketVillagerData.class, 0, Side.CLIENT);
        channel.registerMessage(PacketVillagerLevel.Handler.class, PacketVillagerLevel.class, 1, Side.CLIENT);
        channel.registerMessage(PacketLecternEdit.Handler.class, PacketLecternEdit.class, 2, Side.SERVER);
        channel.registerMessage(PacketRefillTrade.Handler.class, PacketRefillTrade.class, 3, Side.SERVER);
        channel.registerMessage(PacketVillagerSleep.Handler.class, PacketVillagerSleep.class, 4, Side.CLIENT);
        channel.registerMessage(PacketVillageOutline.Handler.class, PacketVillageOutline.class, 5, Side.CLIENT);
        channel.registerMessage(PacketVillagerShake.Handler.class, PacketVillagerShake.class, 6, Side.CLIENT);
        // 26.3: a trade list sent again to an open trade screen. See trade.TradeScreen.
        channel.registerMessage(PacketTradeList.Handler.class, PacketTradeList.class, 7, Side.CLIENT);
        // 1.14 completion streams own ids 10-19 (docs/V14_COMPLETION_PLAN.md).
        // 18 was the campfire's dowsing burst, Backport Core's since 2.8.1 (its own channel).
        // flora: which mooshrooms are brown. See flora.Mooshrooms.
        channel.registerMessage(com.canoestudio.retrofuturevillageandpillage.flora.PacketMooshroomType.Handler.class,
                com.canoestudio.retrofuturevillageandpillage.flora.PacketMooshroomType.class, 19, Side.CLIENT);
    }

    public static SimpleNetworkWrapper channel() {
        return channel;
    }

    public static void sendLecternEdit(net.minecraft.util.math.BlockPos pos,
                                       net.minecraft.nbt.NBTTagList pages) {
        if (channel != null) {
            channel.sendToServer(new PacketLecternEdit(pos, pages));
        }
    }

    public static void sendVillagerData(EntityPlayerMP player, int xp, int level, int[] tradeXp,
                                       int[] tradeUses, int[] basePrices) {
        if (channel != null) {
            channel.sendTo(new PacketVillagerData(xp, level, tradeXp, tradeUses, basePrices), player);
        }
    }

    public static void requestRefill(int recipeIndex, boolean replace) {
        if (channel != null) {
            channel.sendToServer(new PacketRefillTrade(recipeIndex, replace));
        }
    }

    public static void sendVillagerLevel(EntityPlayerMP player, Entity villager, int level, int careerId, int type) {
        if (channel != null) {
            channel.sendTo(new PacketVillagerLevel(villager.getEntityId(), level, careerId, type), player);
        }
    }

    public static void sendVillageOutline(EntityPlayerMP player,
                                          java.util.List<net.minecraft.util.math.BlockPos> beds,
                                          java.util.List<net.minecraft.util.math.BlockPos> claimed,
                                          int seconds) {
        if (channel != null) {
            channel.sendTo(new PacketVillageOutline(beds, claimed, seconds), player);
        }
    }

    public static void sendVillagerSleepTo(EntityPlayerMP player, Entity villager, boolean sleeping,
                                           net.minecraft.util.math.BlockPos bed) {
        if (channel != null) {
            channel.sendTo(new PacketVillagerSleep(villager.getEntityId(), sleeping,
                    bed.getX(), bed.getY(), bed.getZ()), player);
        }
    }

    public static void sendVillagerSleep(Entity villager, boolean sleeping,
                                         net.minecraft.util.math.BlockPos bed, double range) {
        if (channel == null) {
            return;
        }

        channel.sendToAllAround(
                new PacketVillagerSleep(villager.getEntityId(), sleeping,
                        bed.getX(), bed.getY(), bed.getZ()),
                new NetworkRegistry.TargetPoint(villager.world.provider.getDimension(),
                        villager.posX, villager.posY, villager.posZ, range));
    }

    public static void sendVillagerShake(Entity villager, double range) {
        if (channel == null) {
            return;
        }

        channel.sendToAllAround(new PacketVillagerShake(villager.getEntityId()),
                new NetworkRegistry.TargetPoint(villager.world.provider.getDimension(),
                        villager.posX, villager.posY, villager.posZ, range));
    }

    public static void sendVillagerLevelNearby(Entity villager, int level, int careerId, int type, double range) {
        if (channel == null) {
            return;
        }

        channel.sendToAllAround(
                new PacketVillagerLevel(villager.getEntityId(), level, careerId, type),
                new NetworkRegistry.TargetPoint(villager.world.provider.getDimension(),
                        villager.posX, villager.posY, villager.posZ, range));
    }

    public static void sendFlora(net.minecraftforge.fml.common.network.simpleimpl.IMessage message,
                                 EntityPlayerMP player) {
        if (channel != null) {
            channel.sendTo(message, player);
        }
    }
}
