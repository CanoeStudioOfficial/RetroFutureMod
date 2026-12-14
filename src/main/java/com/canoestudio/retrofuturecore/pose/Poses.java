package com.canoestudio.retrofuturecore.pose;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.google.common.collect.MapMaker;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

public final class Poses {

    private static final String[] RESIZERS = {"aquaacrobatics", "morph", "metamorph", "chiseled_me"};
    private static final String[] REDRAWERS = {"mobends"};

    static final float SWIM_EYE_BASE = 0.48F;

    public static final float CROUCH_HEIGHT = 1.5F;
    public static final float CROUCH_EYES = 1.27F;

    private static final List<PoseRules> RULES = new CopyOnWriteArrayList<PoseRules>();
    private static final List<PlayerMovement> MOVEMENT = new CopyOnWriteArrayList<PlayerMovement>();
    private static final Map<EntityPlayer, PoseState> STATES = new MapMaker().weakKeys().makeMap();

    static Predicate<EntityPlayer> ownPlayer = p -> false;

    private static Boolean standsDown;
    private static Boolean drawStandsDown;
    private static Method setSize;

    private Poses() {
    }

    // ------------------------------------------------------------------------------------------------
    // For backports
    // ------------------------------------------------------------------------------------------------

    public static void register(PoseRules rules) {
        RULES.add(rules);
    }

    public static void registerMovement(PlayerMovement movement) {
        MOVEMENT.add(movement);
    }

    public static boolean active() {
        if (standsDown()) {
            return false;
        }
        for (PoseRules rules : RULES) {
            if (rules.enabled()) {
                return true;
            }
        }
        return false;
    }

    public static boolean shortCrouch() {
        if (standsDown()) {
            return false;
        }
        for (PoseRules rules : RULES) {
            if (rules.enabled() && rules.shortCrouch()) {
                return true;
            }
        }
        return false;
    }

    public static boolean shortCrouch(EntityPlayer player) {
        if (standsDown()) {
            return false;
        }
        for (PoseRules rules : RULES) {
            if (rules.enabled() && rules.shortCrouch() && rules.appliesTo(player)) {
                return true;
            }
        }
        return false;
    }

    public static float height(Pose pose) {
        return pose == Pose.SNEAKING && shortCrouch() ? CROUCH_HEIGHT : pose.height;
    }

    public static float height(EntityPlayer player, Pose pose) {
        return pose == Pose.SNEAKING && shortCrouch(player) ? CROUCH_HEIGHT : pose.height;
    }

    static boolean resized(EntityPlayer player, Pose pose) {
        return pose.resized() || pose == Pose.SNEAKING && shortCrouch(player);
    }

    public static boolean isVisuallySneaking(EntityPlayer player) {
        return shortCrouch(player) ? get(player) == Pose.SNEAKING : player.isSneaking();
    }

    public static boolean standsDown() {
        if (standsDown == null) {
            standsDown = anyLoaded(RESIZERS);
            if (standsDown) {
                RetroFutureCore.LOGGER.info("Player poses: another installed mod resizes players; RetroFutureCore leaves them alone.");
            }
        }
        return standsDown;
    }

    public static boolean drawn() {
        if (drawStandsDown == null) {
            drawStandsDown = anyLoaded(REDRAWERS);
        }
        return !drawStandsDown && active();
    }

    public static Pose get(EntityPlayer player) {
        PoseState state = STATES.get(player);
        return state == null ? Pose.STANDING : state.pose;
    }

    public static boolean isCrawling(EntityPlayer player) {
        return get(player) == Pose.SWIMMING && !player.isInWater();
    }

    public static float swimAmount(EntityPlayer player, float partialTicks) {
        PoseState state = STATES.get(player);
        return state == null ? 0.0F : state.swim(partialTicks);
    }

    public static AxisAlignedBB box(EntityPlayer player, Pose pose) {
        float scale = com.canoestudio.retrofuturecore.attribute.CoreAttributes.scale(player);
        double half = pose.width * scale / 2.0D;
        return new AxisAlignedBB(player.posX - half, player.posY, player.posZ - half,
                player.posX + half, player.posY + height(player, pose) * scale, player.posZ + half);
    }

    public static boolean fits(EntityPlayer player, Pose pose) {
        return player.world.getCollisionBoxes(player, box(player, pose)).isEmpty();
    }

    // ------------------------------------------------------------------------------------------------
    // The engine
    // ------------------------------------------------------------------------------------------------

    static List<PoseRules> rules() {
        return RULES;
    }

    static List<PlayerMovement> movement() {
        return MOVEMENT;
    }

    static boolean moving() {
        return !MOVEMENT.isEmpty() && active();
    }

    static void tick(EntityPlayer player) {
        PoseState state = STATES.get(player);
        if (!active()) {
            if (state != null && (state.pose != Pose.STANDING || state.resized)) {
                Pose before = state.pose;
                state.pose = Pose.STANDING;
                apply(player, state, Pose.STANDING);
                state.swim = state.prevSwim = 0.0F;
                sync(player, before, Pose.STANDING);
            }
            return;
        }
        if (state == null) {
            state = new PoseState();
            STATES.put(player, state);
        }
        if (player.world.isRemote) {
            // 1.14 moves the animation at the start of the tick, from the pose the last tick chose.
            state.tickSwim();
        }
        if (!player.world.isRemote || ownPlayer.test(player)) {
            for (PoseRules rules : RULES) {
                if (rules.enabled()) {
                    rules.tick(player);
                }
            }
            Pose before = state.pose;
            Pose pose = decide(player, before);
            state.pose = pose;
            apply(player, state, pose);
            sync(player, before, pose);
        } else {
            // Someone else on a client: the pose is the server's.
            apply(player, state, state.pose);
        }
    }

    static Pose decide(EntityPlayer player, Pose previous) {
        if (player.isPlayerSleeping()) {
            // In a bed, whatever is above: 1.14 sizes the sleeper itself. Keeping the last pose (no swimming box fits
            // under a block over the bed) resized the sleeper every tick, and 1.12's growing box shifted it each time.
            return Pose.SLEEPING;
        }
        if (!fits(player, Pose.SWIMMING)) {
            return previous;
        }
        Pose pose;
        if (player.isElytraFlying()) {
            pose = Pose.FALL_FLYING;
        } else if (player.isPlayerSleeping()) {
            pose = Pose.SLEEPING;
        } else if (anyRule(player, 0)) {
            pose = Pose.SWIMMING;
        } else if (anyRule(player, 1)) {
            pose = Pose.SPIN_ATTACK;
        } else if (crawlKey(player)) {
            pose = Pose.SWIMMING;
        } else if (player.isSneaking() && !player.capabilities.isFlying) {
            pose = Pose.SNEAKING;
        } else {
            pose = Pose.STANDING;
        }
        if (!player.isSpectator() && !player.isRiding() && !fits(player, pose)) {
            if (fits(player, Pose.SNEAKING)) {
                pose = Pose.SNEAKING;
            } else if (anyRule(player, 2)) {
                pose = Pose.SWIMMING;
            }
        }
        return pose;
    }

    static void setCrawlKey(EntityPlayer player, boolean down) {
        PoseState state = STATES.get(player);
        if (state == null) {
            if (!down) {
                return;
            }
            state = new PoseState();
            STATES.put(player, state);
        }
        state.crawlKey = down;
    }

    static boolean crawlKey(EntityPlayer player) {
        PoseState state = STATES.get(player);
        return state != null && state.crawlKey && Crawling.on() && Crawling.appliesTo(player) && !player.isInWater()
                && !player.capabilities.isFlying && !player.isRiding() && !player.isSpectator() && !player.isOnLadder();
    }

    private static boolean anyRule(EntityPlayer player, int which) {
        for (PoseRules rules : RULES) {
            if (rules.enabled() && rules.appliesTo(player) && (which == 0 ? rules.isSwimming(player) : which == 1 ? rules.isSpinAttacking(player) : rules.crawls())) {
                return true;
            }
        }
        return false;
    }

    static void apply(EntityPlayer player, PoseState state, Pose pose) {
        if (resized(player, pose)) {
            float height = height(player, pose);
            float scale = com.canoestudio.retrofuturecore.attribute.CoreAttributes.scale(player); // minecraft:scale
            if (player.width != pose.width * scale || player.height != height * scale) {
                setSize(player, pose.width, height);
            }
            // The short crouch's eyes come from patch P33 (MovementHooks.eyeHeight), which knows the pose.
            player.eyeHeight = pose == Pose.SNEAKING ? player.getDefaultEyeHeight() : SWIM_EYE_BASE;
            state.resized = true;
            return;
        }
        if (!state.resized) {
            return;
        }
        if (pose == Pose.FALL_FLYING || pose == Pose.SLEEPING) {
            // Vanilla's updateSize has already given these their own boxes.
            player.eyeHeight = player.getDefaultEyeHeight();
            state.resized = false;
            return;
        }
        // Standing or sneaking: grow back only into room, as vanilla's updateSize does.
        Pose target = pose == Pose.SNEAKING || player.isSneaking() ? Pose.SNEAKING : Pose.STANDING;
        float scale = com.canoestudio.retrofuturecore.attribute.CoreAttributes.scale(player); // minecraft:scale
        float width = target.width * scale;
        if (player.width == width && player.height == target.height * scale) {
            player.eyeHeight = player.getDefaultEyeHeight();
            state.resized = false;
        } else if (player.world.getCollisionBoxes(player, new AxisAlignedBB(player.posX - width / 2.0D, player.posY,
                player.posZ - width / 2.0D, player.posX + width / 2.0D, player.posY + target.height * scale,
                player.posZ + width / 2.0D)).isEmpty()) {
            // Vanilla's own size for the pose (1.65 sneaking), which the short crouch does not use.
            setSize(player, target.width, target.height);
            player.eyeHeight = player.getDefaultEyeHeight();
            state.resized = false;
        }
    }

    private static void sync(EntityPlayer player, Pose before, Pose now) {
        if (before != now && !player.world.isRemote) {
            PoseNetwork.sendToTrackers(player, now);
        }
    }

    static void received(EntityPlayer player, Pose pose) {
        PoseState state = STATES.get(player);
        if (state == null) {
            state = new PoseState();
            STATES.put(player, state);
        }
        state.pose = pose;
    }

    static void setSize(Entity entity, float width, float height) {
        try {
            if (setSize == null) {
                setSize = ObfuscationReflectionHelper.findMethod(Entity.class, "func_70105_a", void.class, float.class, float.class);
            }
            setSize.invoke(entity, width, height);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("RetroFutureCore: cannot resize " + entity, e);
        }
    }

    private static boolean anyLoaded(String[] ids) {
        for (String id : ids) {
            if (Loader.isModLoaded(id)) {
                return true;
            }
        }
        return false;
    }
}
