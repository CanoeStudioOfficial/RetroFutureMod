package com.canoestudio.retrofutureupdateaquatic.bubble;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

public final class BoatRocking {

    public static final int ROCKING_TICKS = 60;

    static final class State {
        int ticks;
        boolean downwards;
        boolean touched;
        float intensity;
        float angle;
        float prevAngle;
    }

    private static final Map<EntityBoat, State> SERVER = new WeakHashMap<EntityBoat, State>();
    private static final Map<EntityBoat, State> CLIENT = new WeakHashMap<EntityBoat, State>();

    private BoatRocking() {
    }

    private static Map<EntityBoat, State> table(boolean client) {
        return client ? CLIENT : SERVER;
    }

    static void touch(EntityBoat boat, boolean downwards) {
        Map<EntityBoat, State> table = table(boat.world.isRemote);
        State state = table.get(boat);
        if (state == null) {
            state = new State();
            table.put(boat, state);
        }
        state.touched = true;
        state.downwards = downwards;
        if (state.ticks == 0) {
            state.ticks = ROCKING_TICKS;
        }
    }

    public static int ticks(EntityBoat boat) {
        State state = table(boat.world.isRemote).get(boat);
        return state == null ? 0 : state.ticks;
    }

    public static void tickServer(World world) {
        if (SERVER.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<EntityBoat, State>> it = SERVER.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<EntityBoat, State> e = it.next();
            EntityBoat boat = e.getKey();
            if (boat.world != world) {
                continue;
            }
            State state = e.getValue();
            if (boat.isDead || !state.touched) {
                it.remove();
                continue;
            }
            state.touched = false;
            if (--state.ticks <= 0) {
                it.remove();
                if (state.downwards) {
                    boat.motionY -= 0.7;
                    boat.removePassengers();
                } else {
                    boat.motionY = hasPlayer(boat) ? 2.7 : 0.6;
                }
                boat.velocityChanged = true;
            }
        }
    }

    private static boolean hasPlayer(EntityBoat boat) {
        for (Entity passenger : boat.getPassengers()) {
            if (passenger instanceof EntityPlayer) {
                return true;
            }
        }
        return false;
    }

    public static void tickClient(World world) {
        if (CLIENT.isEmpty()) {
            return;
        }
        for (Iterator<Map.Entry<EntityBoat, State>> it = CLIENT.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<EntityBoat, State> e = it.next();
            EntityBoat boat = e.getKey();
            State state = e.getValue();
            if (boat.world != world || boat.isDead) {
                it.remove();
                continue;
            }
            if (!state.touched) {
                state.ticks = 0;
            } else if (state.ticks > 0) {
                state.ticks--;
            }
            state.touched = false;
            state.intensity = MathHelper.clamp(state.intensity + (state.ticks > 0 ? 0.05F : -0.1F), 0.0F, 1.0F);
            state.prevAngle = state.angle;
            state.angle = 10.0F * MathHelper.sin(0.5F * (float) world.getTotalWorldTime()) * state.intensity;
            if (state.ticks == 0 && state.intensity == 0.0F && state.prevAngle == 0.0F) {
                it.remove();
            }
        }
    }

    public static float angle(EntityBoat boat, float partialTicks) {
        State state = CLIENT.get(boat);
        return state == null ? 0.0F : state.prevAngle + (state.angle - state.prevAngle) * partialTicks;
    }
}
