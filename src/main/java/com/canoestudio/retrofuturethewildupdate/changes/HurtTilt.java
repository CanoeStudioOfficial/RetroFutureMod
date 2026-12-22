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

/**
 * 1.19.4's directional hurt tilt (23w06a, MC-26678): the camera tilts away from where a hit came from. 1.12.2's
 * {@code hurtCameraEffect} already turns the tilt by {@code attackedAtYaw}, but only the server works that out; the
 * client's own player resets it to 0 on every hurt, so the tilt always leans the same way.
 *
 * <p>As 1.19.4's {@code ServerPlayer.indicateDamage}: when a player takes a fresh hit from an entity, not blocked by a
 * shield, the server sends that player the direction ({@code atan2(dz, dx)} in degrees less the player's yaw, the
 * same as 1.12.2's {@code attackedAtYaw}, packet 50). The client keeps the last one it was sent, as 1.19.4's
 * {@code Player.hurtDir}, so a hit with no attacker (a fall, fire) tilts the way the last one did; a new player
 * (respawn) starts at 0. Without this mod on the server, nothing is sent and the client tilts as 1.12.2's does.
 */
@Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class HurtTilt {

    /** Players whose hit is a fresh one (not within the half of the hurt cooldown that takes only the excess). */
    private static final Map<EntityPlayerMP, Boolean> FRESH = new WeakHashMap<EntityPlayerMP, Boolean>();

    private HurtTilt() {
    }

    public static boolean enabled() {
        return ChangesHooks.on(ModConfig.changes.hurtTilt);
    }

    /** 1.19.4's {@code hurtDir} for a hit from {@code dx}, {@code dz} away, at the player's {@code yaw}. */
    public static float direction(double dx, double dz, float yaw) {
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI) - (double) yaw);
    }

    /** Before 1.12.2's {@code attackEntityFrom} sorts the hit: whether it lands outside the hurt cooldown. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attack(LivingAttackEvent event) {
        if (event.isCanceled() || !(event.getEntityLiving() instanceof EntityPlayerMP) || event.getEntityLiving() instanceof FakePlayer) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        FRESH.put(player, (float) player.hurtResistantTime <= (float) player.maxHurtResistantTime / 2.0F);
    }

    /** The hit landed (a shield's block leaves 0): send the direction, as {@code indicateDamage} does. */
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

    /** Sends packet 50; the self-test swaps it to see what would be sent. */
    public static java.util.function.BiConsumer<EntityPlayerMP, Float> sender =
            (player, yaw) -> NetworkHandler.channel.sendTo(new Packet(yaw), player);

    // --- packet 50 ----------------------------------------------------------------------------

    /** Server to client (packet 50): the direction the player's last hit came from, 1.19.4's hurt animation yaw. */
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

    /** Hands the direction to the client, which sets {@link #client} in its pre-init; names no client type. */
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
