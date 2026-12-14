package com.canoestudio.retrofuturegamedrops.babies.client.model;

import com.canoestudio.retrofuturecore.client.anim.AnimationDefinition;
import com.canoestudio.retrofuturecore.client.anim.AnimationState;
import com.canoestudio.retrofuturecore.client.anim.KeyframeAnimation;
import com.canoestudio.retrofuturecore.client.model.BabyModel;
import com.canoestudio.retrofuturecore.client.model.LayerDefinition;
import com.canoestudio.retrofuturecore.client.model.ModelPart;

import net.minecraft.entity.passive.EntityRabbit;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public abstract class RabbitModel extends BabyModel<EntityRabbit> {

    private static final Random RANDOM = new Random();
    private static final Map<EntityRabbit, States> STATES = new WeakHashMap<EntityRabbit, States>();

    private final ModelPart head;
    private final KeyframeAnimation hopAnimation;
    private final KeyframeAnimation idleHeadTiltAnimation;

    public static final class States {
        public final AnimationState hop = new AnimationState();
        public final AnimationState idleHeadTilt = new AnimationState();
        public int idleAnimationTimeout = RANDOM.nextInt(40) + 180;
        int lastTick = Integer.MIN_VALUE;
    }

    protected RabbitModel(LayerDefinition layer, AnimationDefinition hop, AnimationDefinition idleHeadTilt) {
        super(layer);
        head = root.getChild("body").getChild("head");
        hopAnimation = KeyframeAnimation.bake(hop, root);
        idleHeadTiltAnimation = KeyframeAnimation.bake(idleHeadTilt, root);
    }

    @Override
    protected void setupAnim(EntityRabbit e, float pos, float speed, float ageInTicks, float yRot, float xRot) {
        States s = tick(e);
        if (!s.idleHeadTilt.isStarted()) {
            head.yRot = yRot * RAD;
            head.xRot = xRot * RAD;
        }
        hopAnimation.apply(s.hop, ageInTicks);
        idleHeadTiltAnimation.apply(s.idleHeadTilt, ageInTicks);
    }

    public static States states(EntityRabbit e) {
        States s = STATES.get(e);
        if (s == null) {
            s = new States();
            STATES.put(e, s);
        }
        return s;
    }

    public static States tick(EntityRabbit e) {
        States s = states(e);
        int now = e.ticksExisted;
        if (s.lastTick == now) {
            return s;
        }
        int elapsed = s.lastTick == Integer.MIN_VALUE ? 1 : Math.max(1, now - s.lastTick);
        s.lastTick = now;
        // Rabbit.jumpTicks > 0: 1.12's getJumpCompletion(0) is jumpTicks / jumpDuration.
        boolean jumping = e.getJumpCompletion(0.0F) > 0.0F;
        if (s.idleAnimationTimeout <= 0 && !e.getLeashed() && !e.isAIDisabled()) {
            s.idleAnimationTimeout = RANDOM.nextInt(40) + 180;
            s.idleHeadTilt.start(now);
        } else if (jumping) {
            s.hop.startIfStopped(now);
            s.idleHeadTilt.stop();
        } else {
            s.idleAnimationTimeout -= elapsed;
            s.hop.stop();
        }
        if (e.getLeashed()) {
            // Rabbit.setLeashData stops the tilt.
            s.idleHeadTilt.stop();
        }
        return s;
    }
}
