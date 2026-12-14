package com.canoestudio.retrofuturecore.client.anim;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AnimationDefinition {

    public final float lengthInSeconds;
    public final boolean looping;
    public final Map<String, List<AnimationChannel>> boneAnimations;

    private AnimationDefinition(float lengthInSeconds, boolean looping, Map<String, List<AnimationChannel>> boneAnimations) {
        this.lengthInSeconds = lengthInSeconds;
        this.looping = looping;
        this.boneAnimations = boneAnimations;
    }

    public static Builder withLength(float lengthInSeconds) {
        return new Builder(lengthInSeconds);
    }

    public static final class Builder {
        private final float length;
        private final Map<String, List<AnimationChannel>> animationByBone = new LinkedHashMap<String, List<AnimationChannel>>();
        private boolean looping;

        private Builder(float length) {
            this.length = length;
        }

        public static Builder withLength(float lengthInSeconds) {
            return new Builder(lengthInSeconds);
        }

        public Builder looping() {
            this.looping = true;
            return this;
        }

        public Builder addAnimation(String bone, AnimationChannel channel) {
            List<AnimationChannel> list = this.animationByBone.get(bone);
            if (list == null) {
                list = new ArrayList<AnimationChannel>();
                this.animationByBone.put(bone, list);
            }
            list.add(channel);
            return this;
        }

        public AnimationDefinition build() {
            return new AnimationDefinition(this.length, this.looping, this.animationByBone);
        }
    }
}
