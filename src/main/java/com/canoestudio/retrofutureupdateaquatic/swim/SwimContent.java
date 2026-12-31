package com.canoestudio.retrofutureupdateaquatic.swim;

import com.canoestudio.retrofuturecore.pose.PoseRules;
import com.canoestudio.retrofuturecore.pose.Poses;
import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.network.NetworkHandler;
import com.canoestudio.retrofutureupdateaquatic.trident.TridentContent;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Swimming and crawling (1.13's swimming, 1.14's crawling): this mod's switches for RetroFutureCore's rules. Core owns
 * the pose engine (the pose, the hitbox, the eyes, sending poses to other players and drawing them), swimming itself
 * ({@code PoseRules.enableSwimming}, since Core 1.6.0: the swimming state, the movement in water and the sprint
 * rules) and crawling. Without this mod, Core's own {@code movement.swimming} decides; with it, this mod's
 * {@code swimming.enabled} does.
 *
 * <p>Crawling itself is RetroFutureCore's rule ({@code PoseRules.enableCrawling}), shared with Village & Pillage
 * Backport: it is on while either mod's switch is on. This mod's switch is {@code swimming.crawling}, and only
 * counts with {@code swimming.enabled} on.
 *
 * <p>Config {@code swimming}: {@code enabled} and {@code crawling}, both live. A server's own values win on
 * its clients while they are connected (sent at login, packet 75), because the server checks movement
 * against the box these rules give.
 */
public final class SwimContent {

    /** The connected server's switches, on its clients; null when not connected (or the server never said). */
    private static volatile Boolean serverEnabled;
    private static volatile Boolean serverCrawling;

    private SwimContent() {
    }

    /** From the mod's pre-init. */
    public static void preInit(boolean client) {
        // Riptide's spin pose is this mod's own rule.
        Poses.register(new SwimRules());
        // 1.13's swimming is Core's rule (Core 1.6.0): once this mod asks, swimming.enabled decides, not Core's own
        // movement.swimming, and with several backports asking it is on while any one's switch is on.
        PoseRules.enableSwimming(RetroFutureUpdateAquatic.MOD_ID, SwimContent::swimmingOn);
        // 1.14's crawling is Core's rule, shared with Village & Pillage Backport: on while either mod has it on.
        PoseRules.enableCrawling(RetroFutureUpdateAquatic.MOD_ID, SwimContent::crawlingOn);
        MinecraftForge.EVENT_BUS.register(new Events());
        if (client) {
            com.canoestudio.retrofutureupdateaquatic.swim.client.SwimClient.init();
        }
    }

    /** @return true while swimming is on (the connected server's switch on a client) */
    public static boolean swimmingOn() {
        Boolean server = serverEnabled;
        return server != null ? server : ModConfig.swimming.enabled;
    }

    /**
     * @return true while this mod wants players to crawl where they cannot stand (needs swimming on). Crawling is
     * on while this or another backport's switch is on ({@code retrofuturecore.pose.Crawling.on()}).
     */
    public static boolean crawlingOn() {
        Boolean server = serverCrawling;
        return swimmingOn() && (server != null ? server : ModConfig.swimming.crawling);
    }

    /** Client: what the server said (packet 75). */
    static void receivedServerRules(boolean enabled, boolean crawling) {
        serverEnabled = enabled;
        serverCrawling = crawling;
    }

    /** Client: left the server; our own config counts again. */
    public static void clearServerRules() {
        serverEnabled = null;
        serverCrawling = null;
    }

    static PacketSwimRules ownRules() {
        return new PacketSwimRules(ModConfig.swimming.enabled, ModConfig.swimming.crawling);
    }

    public static final class Events {

        @SubscribeEvent
        public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.player instanceof EntityPlayerMP && TridentContent.connected((EntityPlayerMP) event.player)) {
                NetworkHandler.channel.sendTo(ownRules(), (EntityPlayerMP) event.player);
            }
        }

        /** The in-game config screen of a world this game is hosting: its players get the new switches. */
        @SubscribeEvent
        public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            if (RetroFutureUpdateAquatic.MOD_ID.equals(event.getModID()) && server != null && NetworkHandler.channel != null) {
                server.addScheduledTask(() -> NetworkHandler.channel.sendToAll(ownRules()));
            }
        }
    }
}
