package com.canoestudio.retrofuturecore.pose;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;
import com.google.common.collect.MapMaker;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.LoaderState;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

public final class Swimming {

    public static final String CORE = RetroFutureCore.MOD_ID;

    private static final Map<String, BooleanSupplier> OWNERS = new ConcurrentHashMap<String, BooleanSupplier>();
    private static final Set<EntityPlayer> SWIMMING = Collections.newSetFromMap(new MapMaker().weakKeys().<EntityPlayer, Boolean>makeMap());
    private static final Set<UUID> CORE_CLIENTS = Collections.newSetFromMap(new ConcurrentHashMap<UUID, Boolean>());

    private static volatile Boolean serverSwitch;

    private static Boolean legacy;
    private static Potion dolphinsGrace;
    private static Potion slowFalling;

    private static final PoseRules RULES = new PoseRules() {
        @Override
        public boolean enabled() {
            return on();
        }

        @Override
        public void tick(EntityPlayer player) {
            boolean can = allowed(player) && player.isSprinting() && player.isInWater() && !player.isRiding()
                    && !player.capabilities.isFlying && !player.isSpectator();
            boolean now = SWIMMING.contains(player) ? can : can && eyesInWater(player);
            if (now) {
                SWIMMING.add(player);
            } else {
                SWIMMING.remove(player);
            }
        }

        @Override
        public boolean isSwimming(EntityPlayer player) {
            return SWIMMING.contains(player);
        }
    };

    private Swimming() {
    }

    public static void init() {
        Poses.register(RULES);
        Poses.registerMovement(new SwimMovement());
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    public static void postInit() {
        dolphinsGrace = uaEffect("dolphins_grace");
        slowFalling = uaEffect("slow_falling");
    }

    private static Potion uaEffect(String name) {
        Potion p = Potion.REGISTRY.getObject(new ResourceLocation("minecraft", name));
        return p != null ? p : Potion.REGISTRY.getObject(new ResourceLocation("retrofutureupdateaquatic", name));
    }

    static synchronized void enable(String owner, BooleanSupplier on) {
        if (owner == null || on == null) {
            throw new IllegalArgumentException("RetroFutureCore: swimming needs an owner and a switch");
        }
        OWNERS.put(owner, on);
    }

    // ------------------------------------------------------------------------------------------------
    // Switches
    // ------------------------------------------------------------------------------------------------

    public static boolean on() {
        if (legacy()) {
            return false;
        }
        if (OWNERS.isEmpty()) {
            return coreSwitch();
        }
        for (BooleanSupplier on : OWNERS.values()) {
            if (on.getAsBoolean()) {
                return true;
            }
        }
        return false;
    }

    public static boolean on(String owner) {
        if (CORE.equals(owner)) {
            return byCore() && coreSwitch();
        }
        BooleanSupplier on = OWNERS.get(owner);
        return on != null && on.getAsBoolean();
    }

    public static boolean asked(String owner) {
        return OWNERS.containsKey(owner);
    }

    public static boolean byCore() {
        return OWNERS.isEmpty() && !legacy();
    }

    private static boolean coreSwitch() {
        Boolean server = serverSwitch;
        if (server != null && FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
            return server;
        }
        return CoreConfig.movement.swimming;
    }

    static boolean legacy() {
        Boolean known = legacy;
        if (known != null) {
            return known;
        }
        boolean now = Loader.isModLoaded("retrofutureupdateaquatic") && !OWNERS.containsKey("retrofutureupdateaquatic");
        if (Loader.instance().hasReachedState(LoaderState.POSTINITIALIZATION)) {
            legacy = now;
            if (now) {
                RetroFutureCore.LOGGER.info("Swimming: an older RetroFuture Update Aquatic swims by its own rules; RetroFutureCore's stand aside.");
            }
        }
        return now;
    }

    static boolean allowed(EntityPlayer player) {
        if (!byCore() || player.world.isRemote) {
            return true;
        }
        return CORE_CLIENTS.contains(player.getUniqueID());
    }

    // ------------------------------------------------------------------------------------------------
    // The connection
    // ------------------------------------------------------------------------------------------------

    public static void markCoreClient(EntityPlayerMP player) {
        CORE_CLIENTS.add(player.getUniqueID());
    }

    public static void forgetClient(EntityPlayer player) {
        CORE_CLIENTS.remove(player.getUniqueID());
    }

    public static void receivedServerSwitch(Boolean on) {
        serverSwitch = on;
    }

    // ------------------------------------------------------------------------------------------------
    // The state
    // ------------------------------------------------------------------------------------------------

    public static boolean isSwimming(EntityPlayer player) {
        return SWIMMING.contains(player) && on();
    }

    public static boolean eyesInWater(EntityPlayer player) {
        return player.isInsideOfMaterial(Material.WATER);
    }

    public static boolean canSwim(EntityPlayer player) {
        return player.isInWater() && eyesInWater(player);
    }

    static boolean moves(EntityPlayer player) {
        return on() && allowed(player);
    }

    public static final class Events {

        @SubscribeEvent
        public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.player instanceof EntityPlayerMP) {
                PoseNetwork.sendSwimSwitch((EntityPlayerMP) event.player);
            }
        }

        @SubscribeEvent
        public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            forgetClient(event.player);
            CoreMoves.forgetClient(event.player);
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            if (RetroFutureCore.MOD_ID.equals(event.getModID()) && server != null) {
                server.addScheduledTask(() -> {
                    for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                        PoseNetwork.sendSwimSwitch(player);
                    }
                });
            }
        }
    }

    static Potion dolphinsGrace() {
        return dolphinsGrace;
    }

    static Potion slowFalling() {
        return slowFalling;
    }
}
