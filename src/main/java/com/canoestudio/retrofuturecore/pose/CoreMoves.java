package com.canoestudio.retrofuturecore.pose;

import com.canoestudio.retrofuturecore.CoreConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CoreMoves {

    static final String SINCE = "1.6.1";

    private static final Set<UUID> CLIENTS = Collections.newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());

    private static volatile Boolean serverCrawl;
    private static volatile Boolean serverCrouch;
    private static volatile boolean serverCrawlKey;

    private static final PoseRules CROUCH = new PoseRules() {
        @Override
        public boolean enabled() {
            return crouch();
        }

        @Override
        public boolean shortCrouch() {
            return true;
        }

        @Override
        public boolean appliesTo(EntityPlayer player) {
            return allowed(player);
        }
    };

    private CoreMoves() {
    }

    public static void init() {
        Crawling.init();
        Poses.register(CROUCH);
    }

    static boolean crawlByCore() {
        return !Loader.isModLoaded("retrofuturevillageandpillage") && !Loader.isModLoaded("retrofutureupdateaquatic");
    }

    static boolean crouchByCore() {
        return !Loader.isModLoaded("retrofuturevillageandpillage");
    }

    static boolean crawl() {
        return crawlByCore() && value(CoreConfig.movement.crawling, serverCrawl);
    }

    static boolean crouch() {
        return crouchByCore() && value(CoreConfig.movement.shortCrouch, serverCrouch);
    }

    private static boolean value(boolean config, Boolean server) {
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            return server != null && server;
        }
        return config;
    }

    static boolean allowed(EntityPlayer player) {
        return player.world.isRemote || CLIENTS.contains(player.getUniqueID());
    }

    public static void markClient(EntityPlayerMP player) {
        CLIENTS.add(player.getUniqueID());
    }

    public static void forgetClient(EntityPlayer player) {
        CLIENTS.remove(player.getUniqueID());
    }

    public static void receivedServerSwitches(Boolean crawl, Boolean crouch) {
        serverCrawl = crawl;
        serverCrouch = crouch;
        serverCrawlKey = false;
    }

    public static void receivedCrawlKey(boolean takes) {
        serverCrawlKey = takes;
    }

    public static boolean serverTakesCrawlKey() {
        return serverCrawlKey;
    }
}
