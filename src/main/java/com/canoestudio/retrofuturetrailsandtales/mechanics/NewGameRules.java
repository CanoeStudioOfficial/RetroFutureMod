package com.canoestudio.retrofuturetrailsandtales.mechanics;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class NewGameRules {

    public static final String PEARLS_VANISH = "enderPearlsVanishOnDeath";
    public static final String PROJECTILES_BREAK = "projectilesCanBreakBlocks";
    public static final String PORTAL_DELAY = "playersNetherPortalDefaultDelay";
    public static final String PORTAL_CREATIVE_DELAY = "playersNetherPortalCreativeDelay";
    public static final String SPAWN_CHUNK_RADIUS = "spawnChunkRadius";

    private NewGameRules() {
    }

    public static boolean enabled() {
        return ModConfig.mechanics.gameRules;
    }

    @SubscribeEvent
    public static void worldLoad(WorldEvent.Load event) {
        if (!event.getWorld().isRemote && enabled()) {
            add(event.getWorld().getGameRules());
        }
    }

    public static void add(GameRules rules) {
        add(rules, PEARLS_VANISH, "true", GameRules.ValueType.BOOLEAN_VALUE);
        add(rules, PROJECTILES_BREAK, "true", GameRules.ValueType.BOOLEAN_VALUE);
        add(rules, PORTAL_DELAY, "80", GameRules.ValueType.NUMERICAL_VALUE);
        add(rules, PORTAL_CREATIVE_DELAY, "0", GameRules.ValueType.NUMERICAL_VALUE);
        add(rules, SPAWN_CHUNK_RADIUS, "2", GameRules.ValueType.NUMERICAL_VALUE);
    }

    private static void add(GameRules rules, String name, String value, GameRules.ValueType type) {
        if (!rules.hasRule(name)) {
            rules.addGameRule(name, value, type);
        }
    }

    private static boolean bool(World world, String rule, boolean otherwise) {
        if (!enabled() || world == null || !world.getGameRules().hasRule(rule)) {
            return otherwise;
        }
        return world.getGameRules().getBoolean(rule);
    }

    private static int number(World world, String rule, int otherwise) {
        if (!enabled() || world == null || !world.getGameRules().hasRule(rule)) {
            return otherwise;
        }
        return world.getGameRules().getInt(rule);
    }

    public static boolean pearlOwnerAlive(EntityLivingBase thrower) {
        return thrower.isEntityAlive() || !bool(thrower.world, PEARLS_VANISH, true);
    }

    public static boolean projectilesCanBreakBlocks(World world) {
        return bool(world, PROJECTILES_BREAK, true);
    }

    public static int portalTime(EntityPlayer player) {
        boolean invulnerable = player.capabilities.disableDamage;
        if (!enabled() || !player.world.getGameRules().hasRule(PORTAL_DELAY)) {
            return invulnerable ? 1 : 80;
        }
        return Math.max(1, number(player.world, invulnerable ? PORTAL_CREATIVE_DELAY : PORTAL_DELAY, invulnerable ? 0 : 80));
    }

    public static int spawnChunkRadius(int fallback) {
        if (!enabled()) {
            return fallback;
        }
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        WorldServer overworld = server == null ? null : server.getWorld(0);
        if (overworld == null || !overworld.getGameRules().hasRule(SPAWN_CHUNK_RADIUS)) {
            return fallback;
        }
        return Math.max(0, Math.min(32, overworld.getGameRules().getInt(SPAWN_CHUNK_RADIUS)));
    }

    public static int precipitationRoll(Random random, int bound, World world) {
        if (!enabled()) {
            return random.nextInt(bound);
        }
        int speed = world.getGameRules().getInt("randomTickSpeed");
        if (speed <= 0) {
            return 1;
        }
        double chance = 1.0D - Math.pow(47.0D / 48.0D, speed);
        return random.nextDouble() < chance ? 0 : 1;
    }
}
