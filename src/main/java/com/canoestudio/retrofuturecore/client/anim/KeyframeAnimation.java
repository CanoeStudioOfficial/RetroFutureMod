package com.canoestudio.retrofuturecore.client.anim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.canoestudio.retrofuturecore.client.model.ModelPart;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class KeyframeAnimation {

    private final AnimationDefinition definition;
    private final List<ModelPart> parts = new ArrayList<ModelPart>();
    private final List<AnimationChannel> channels = new ArrayList<AnimationChannel>();
    private final Vec3f scratch = new Vec3f(0.0F, 0.0F, 0.0F);

    private KeyframeAnimation(ModelPart root, AnimationDefinition definition) {
        this.definition = definition;
        Map<String, ModelPart> byName = new LinkedHashMap<String, ModelPart>();
        root.collect("root", byName);
        for (Map.Entry<String, List<AnimationChannel>> bone : definition.boneAnimations.entrySet()) {
            ModelPart part = byName.get(bone.getKey());
            if (part == null) {
                throw new IllegalArgumentException("Cannot animate " + bone.getKey() + ", which does not exist in model");
            }
            for (AnimationChannel channel : bone.getValue()) {
                this.parts.add(part);
                this.channels.add(channel);
            }
        }
    }

    public static KeyframeAnimation bake(AnimationDefinition definition, ModelPart root) {
        return new KeyframeAnimation(root, definition);
    }

    public void apply(AnimationState state, float ageInTicks) {
        if (state.isStarted()) {
            apply(state.getTimeInMillis(ageInTicks), 1.0F);
        }
    }

    public void applyWalk(float animationPos, float animationSpeed, float speedFactor, float scaleFactor) {
        apply((long) (animationPos * 50.0F * speedFactor), Math.min(animationSpeed * scaleFactor, 1.0F));
    }

    public void apply(long millis, float targetScale) {
        float seconds = KeyframeAnimations.elapsedSeconds(this.definition, millis);
        for (int i = 0; i < this.channels.size(); i++) {
            AnimationChannel channel = this.channels.get(i);
            KeyframeAnimations.sample(channel, seconds, targetScale, this.scratch);
            channel.target.apply(this.parts.get(i), this.scratch);
        }
    }
}
