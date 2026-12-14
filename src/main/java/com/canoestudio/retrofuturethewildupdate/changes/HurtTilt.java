package com.canoestudio.retrofuturethewildupdate.changes;

import com.canoestudio.retrofuturethewildupdate.ModConfig;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.network.NetworkHandler;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class HurtTilt {

    private static final Map<EntityPlayerMP, Boolean> FRESH = new WeakHashMap<EntityPlayerMP, Boolean>();

    private HurtTilt() {
    }

    public static boolean enabled() {
        return ChangesHooks.on(ModConfig.changes.hurtTilt);
    }

    public static float direction(double dx, double dz, float yaw) {
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI) - (double) yaw);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attack(LivingAttackEvent event) {
        if (event.isCanceled() || !(event.getEntityLiving() instanceof EntityPlayerMP) || event.getEntityLiving() instanceof FakePlayer) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        FRESH.put(player, (float) player.hurtResistantTime <= (float) player.maxHurtResistantTime / 2.0F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hurt(LivingHurtEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0.0F || !(event.getEntityLiving() instanceof EntityPlayerMP)
                || event.getEntityLiving() instanceof FakePlayer || !enabled()) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        Boolean fresh = FRESH.remove(player);
        Entity source = event.getSource().getTrueSource();
        if (fresh == null || !fresh || source == null || player.connection == null) {
            return;
        }
        double dx = source.posX - player.posX;
        double dz = source.posZ - player.posZ;
        while (dx * dx + dz * dz < 1.0E-4D) {
            dx = (Math.random() - Math.random()) * 0.01D;
            dz = (Math.random() - Math.random()) * 0.01D;
        }
        sender.accept(player, direction(dx, dz, player.rotationYaw));
    }

    public static java.util.function.BiConsumer<EntityPlayerMP, Float> sender =
            (player, yaw) -> NetworkHandler.channel.sendTo(new Packet(yaw), player);

    // --- packet 50 ----------------------------------------------------------------------------

    public static class Packet implements IMessage {

        public float yaw;

        public Packet() {
        }

        public Packet(float yaw) {
            this.yaw = yaw;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.yaw = buf.readFloat();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeFloat(this.yaw);
        }
    }

    public static class Handler implements IMessageHandler<Packet, IMessage> {
        public static Consumer<Float> client = yaw -> {
        };

        @Override
        public IMessage onMessage(Packet message, MessageContext ctx) {
            client.accept(message.yaw);
            return null;
        }
    }
}
