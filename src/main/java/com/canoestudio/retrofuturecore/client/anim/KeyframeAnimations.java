package com.canoestudio.retrofuturecore.client.anim;

import java.util.List;
import java.util.Map;

public final class KeyframeAnimations {

    private static final float RAD = (float) (Math.PI / 180.0D);

    private KeyframeAnimations() {
    }

    public static void animate(Map<String, ? extends Posable> parts, AnimationDefinition def, long millis, float targetScale,
            Vec3f cache) {
        float seconds = elapsedSeconds(def, millis);
        for (Map.Entry<String, List<AnimationChannel>> e : def.boneAnimations.entrySet()) {
            Posable part = parts.get(e.getKey());
            if (part == null) {
                continue;
            }
            for (AnimationChannel channel : e.getValue()) {
                sample(channel, seconds, targetScale, cache);
                channel.target.apply(part, cache);
            }
        }
    }

    public static float elapsedSeconds(AnimationDefinition def, long millis) {
        float seconds = millis / 1000.0F;
        if (def.looping) {
            seconds %= def.lengthInSeconds;
        }
        return seconds;
    }

    public static Vec3f sample(AnimationChannel channel, float seconds, float targetScale, Vec3f out) {
        Keyframe[] frames = channel.keyframes;
        int prev = Math.max(0, firstAtOrAfter(frames, seconds) - 1);
        int next = Math.min(frames.length - 1, prev + 1);
        Keyframe a = frames[prev];
        Keyframe b = frames[next];
        float alpha = 0.0F;
        if (next != prev) {
            alpha = Math.max(0.0F, Math.min(1.0F, (seconds - a.timestamp) / (b.timestamp - a.timestamp)));
        }
        return b.interpolation.apply(out, alpha, frames, prev, next, targetScale);
    }

    private static int firstAtOrAfter(Keyframe[] frames, float seconds) {
        int from = 0;
        int len = frames.length;
        while (len > 0) {
            int half = len / 2;
            int middle = from + half;
            if (seconds <= frames[middle].timestamp) {
                len = half;
            } else {
                from = middle + 1;
                len -= half + 1;
            }
        }
        return from;
    }

    public static Vec3f posVec(float x, float y, float z) {
        return new Vec3f(x, -y, z);
    }

    public static Vec3f degreeVec(float x, float y, float z) {
        return new Vec3f(x * RAD, y * RAD, z * RAD);
    }

    public static Vec3f scaleVec(double x, double y, double z) {
        return new Vec3f((float) (x - 1.0D), (float) (y - 1.0D), (float) (z - 1.0D));
    }
}
