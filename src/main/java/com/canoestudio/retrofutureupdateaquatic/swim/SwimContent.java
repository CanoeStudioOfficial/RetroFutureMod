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

public final class SwimContent {

    private static volatile Boolean serverEnabled;
    private static volatile Boolean serverCrawling;

    private SwimContent() {
    }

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

    public static boolean swimmingOn() {
        Boolean server = serverEnabled;
        return server != null ? server : ModConfig.swimming.enabled;
    }

    public static boolean crawlingOn() {
        Boolean server = serverCrawling;
        return swimmingOn() && (server != null ? server : ModConfig.swimming.crawling);
    }

    static void receivedServerRules(boolean enabled, boolean crawling) {
        serverEnabled = enabled;
        serverCrawling = crawling;
    }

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

        @SubscribeEvent
        public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            if (RetroFutureUpdateAquatic.MOD_ID.equals(event.getModID()) && server != null && NetworkHandler.channel != null) {
                server.addScheduledTask(() -> NetworkHandler.channel.sendToAll(ownRules()));
            }
        }
    }
}
