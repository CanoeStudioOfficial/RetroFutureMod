package com.canoestudio.retrofuturecore.gameevent;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

public final class GameEventTags {

    private GameEventTags() {
    }

    private static Set<GameEvent> set(GameEvent... events) {
        return Collections.unmodifiableSet(new HashSet<GameEvent>(Arrays.asList(events)));
    }

    public static final Set<GameEvent> VIBRATIONS_1_19 = set(GameEvent.BLOCK_ATTACH, GameEvent.BLOCK_CHANGE, GameEvent.BLOCK_CLOSE,
            GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_DETACH, GameEvent.BLOCK_OPEN, GameEvent.BLOCK_PLACE, GameEvent.BLOCK_ACTIVATE,
            GameEvent.BLOCK_DEACTIVATE, GameEvent.CONTAINER_CLOSE, GameEvent.CONTAINER_OPEN, GameEvent.DISPENSE_FAIL, GameEvent.DRINK,
            GameEvent.EAT, GameEvent.ELYTRA_GLIDE, GameEvent.ENTITY_DAMAGE, GameEvent.ENTITY_DIE, GameEvent.ENTITY_INTERACT,
            GameEvent.ENTITY_PLACE, GameEvent.ENTITY_ROAR, GameEvent.ENTITY_SHAKE, GameEvent.EQUIP, GameEvent.EXPLODE,
            GameEvent.FLUID_PICKUP, GameEvent.FLUID_PLACE, GameEvent.HIT_GROUND, GameEvent.INSTRUMENT_PLAY,
            GameEvent.ITEM_INTERACT_FINISH, GameEvent.LIGHTNING_STRIKE, GameEvent.NOTE_BLOCK_PLAY, GameEvent.PISTON_CONTRACT,
            GameEvent.PISTON_EXTEND, GameEvent.PRIME_FUSE, GameEvent.PROJECTILE_LAND, GameEvent.PROJECTILE_SHOOT, GameEvent.SHEAR,
            GameEvent.SPLASH, GameEvent.STEP, GameEvent.SWIM, GameEvent.TELEPORT, GameEvent.FLAP);

    public static final Set<GameEvent> VIBRATIONS_1_20;

    public static final Set<GameEvent> WARDEN_CAN_LISTEN_1_19;

    public static final Set<GameEvent> WARDEN_CAN_LISTEN_1_20;

    static {
        Set<GameEvent> v = new HashSet<GameEvent>(Arrays.asList(GameEvent.BLOCK_ATTACH, GameEvent.BLOCK_CHANGE, GameEvent.BLOCK_CLOSE,
                GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_DETACH, GameEvent.BLOCK_OPEN, GameEvent.BLOCK_PLACE, GameEvent.BLOCK_ACTIVATE,
                GameEvent.BLOCK_DEACTIVATE, GameEvent.CONTAINER_CLOSE, GameEvent.CONTAINER_OPEN, GameEvent.DRINK, GameEvent.EAT,
                GameEvent.BOUNCE, GameEvent.ELYTRA_GLIDE, GameEvent.ENTITY_DAMAGE, GameEvent.ENTITY_DIE, GameEvent.ENTITY_DISMOUNT,
                GameEvent.ENTITY_INTERACT, GameEvent.ENTITY_MOUNT, GameEvent.ENTITY_PLACE, GameEvent.ENTITY_ACTION, GameEvent.EQUIP,
                GameEvent.EXPLODE, GameEvent.FLUID_PICKUP, GameEvent.FLUID_PLACE, GameEvent.HIT_GROUND, GameEvent.INSTRUMENT_PLAY,
                GameEvent.ITEM_INTERACT_FINISH, GameEvent.LIGHTNING_STRIKE, GameEvent.NOTE_BLOCK_PLAY, GameEvent.PRIME_FUSE,
                GameEvent.PROJECTILE_LAND, GameEvent.PROJECTILE_SHOOT, GameEvent.SHEAR, GameEvent.SPLASH, GameEvent.STEP,
                GameEvent.SWIM, GameEvent.TELEPORT, GameEvent.UNEQUIP));
        for (int f = 1; f <= 15; f++) {
            v.add(GameEvent.resonance(f));
        }
        // 1.19.2's names for what 1.20 posts as block_activate, block_deactivate and entity_action.
        v.add(GameEvent.PISTON_EXTEND);
        v.add(GameEvent.PISTON_CONTRACT);
        v.add(GameEvent.ENTITY_ROAR);
        v.add(GameEvent.ENTITY_SHAKE);
        Set<GameEvent> warden20 = new HashSet<GameEvent>(v);
        v.add(GameEvent.FLAP);
        VIBRATIONS_1_20 = Collections.unmodifiableSet(v);
        warden20.add(GameEvent.SHRIEK);
        warden20.add(GameEvent.SCULK_SENSOR_TENDRILS_CLICKING);
        WARDEN_CAN_LISTEN_1_20 = Collections.unmodifiableSet(warden20);

        Set<GameEvent> warden = new HashSet<GameEvent>(VIBRATIONS_1_19);
        warden.remove(GameEvent.FLAP);
        warden.add(GameEvent.SHRIEK);
        warden.add(GameEvent.SCULK_SENSOR_TENDRILS_CLICKING);
        WARDEN_CAN_LISTEN_1_19 = Collections.unmodifiableSet(warden);
    }

    public static final Set<GameEvent> SHRIEKER_CAN_LISTEN = set(GameEvent.SCULK_SENSOR_TENDRILS_CLICKING);

    public static final Set<GameEvent> ALLAY_CAN_LISTEN = set(GameEvent.NOTE_BLOCK_PLAY);

    public static final Set<GameEvent> IGNORE_VIBRATIONS_SNEAKING = set(GameEvent.HIT_GROUND, GameEvent.PROJECTILE_SHOOT,
            GameEvent.STEP, GameEvent.SWIM, GameEvent.ITEM_INTERACT_START, GameEvent.ITEM_INTERACT_FINISH);

    public static Set<GameEvent> vibrations() {
        return GameEvents.isAtLeast("1.20") ? VIBRATIONS_1_20 : VIBRATIONS_1_19;
    }

    public static Set<GameEvent> wardenCanListen() {
        return GameEvents.isAtLeast("1.20") ? WARDEN_CAN_LISTEN_1_20 : WARDEN_CAN_LISTEN_1_19;
    }

    public static boolean occludes(IBlockState state) {
        return state.getBlock() == Blocks.WOOL;
    }

    private static final ResourceLocation WARDEN = new ResourceLocation("retrofuturethewildupdate", "warden");

    private static final Set<Block> DAMPENERS = new CopyOnWriteArraySet<Block>();

    public static void addDampener(Block block) {
        if (block != null && block != Blocks.AIR) {
            DAMPENERS.add(block);
        }
    }

    private static boolean dampener(Block b) {
        return b == Blocks.WOOL || b == Blocks.CARPET || DAMPENERS.contains(b);
    }

    public static boolean dampens(IBlockState state) {
        return dampener(state.getBlock());
    }

    public static boolean dampens(Entity entity) {
        if (WARDEN.equals(EntityList.getKey(entity))) {
            return true;
        }
        if (entity instanceof EntityItem) {
            return dampener(Block.getBlockFromItem(((EntityItem) entity).getItem().getItem()));
        }
        return false;
    }

    private static final Set<Block> RESONATORS = new CopyOnWriteArraySet<Block>();

    public static void addResonator(Block block) {
        if (block != null) {
            RESONATORS.add(block);
        }
    }

    public static boolean resonates(IBlockState state) {
        return RESONATORS.contains(state.getBlock());
    }
}
