package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.OrderedSteps;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

@SideOnly(Side.CLIENT)
public final class FogPipeline {

    public interface Step {
        default void colors(Colors colors) {
        }

        default void density(Density density) {
        }

        default void distance(Distance distance) {
        }

        default void sky(Sky sky) {
        }

        default void clouds(Clouds clouds) {
        }

        default void sunrise(Sunrise sunrise) {
        }

        default boolean cloudsFollowWorldTime() {
            return false;
        }
    }

    public static final class Sunrise {
        public final net.minecraft.world.WorldProvider provider;
        public final float celestialAngle;
        public final float partialTicks;
        @javax.annotation.Nullable
        public float[] rgba;

        Sunrise(net.minecraft.world.WorldProvider provider, float celestialAngle, float partialTicks, @javax.annotation.Nullable float[] rgba) {
            this.provider = provider;
            this.celestialAngle = celestialAngle;
            this.partialTicks = partialTicks;
            this.rgba = rgba;
        }
    }

    @javax.annotation.Nullable
    public static float[] sunriseColors(net.minecraft.world.WorldProvider provider, float angle, float partialTicks,
                                        @javax.annotation.Nullable float[] vanilla) {
        List<Step> steps = STEPS.steps();
        if (steps.isEmpty()) {
            return vanilla;
        }
        // 1.12.2 returns one shared array; the steps get their own copy.
        Sunrise s = new Sunrise(provider, angle, partialTicks, vanilla == null ? null : vanilla.clone());
        for (Step step : steps) {
            step.sunrise(s);
        }
        return s.rgba;
    }

    public static int cloudTicks(int vanilla) {
        for (Step step : STEPS.steps()) {
            if (step.cloudsFollowWorldTime()) {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
                return mc.world == null ? vanilla : (int) (mc.world.getTotalWorldTime() % 2147483647L);
            }
        }
        return vanilla;
    }

    public static final class Sky {
        public final net.minecraft.world.World world;
        public final Entity entity;
        public final float partialTicks;
        public double red;
        public double green;
        public double blue;

        Sky(net.minecraft.world.World world, Entity entity, float partialTicks, net.minecraft.util.math.Vec3d color) {
            this.world = world;
            this.entity = entity;
            this.partialTicks = partialTicks;
            this.red = color.x;
            this.green = color.y;
            this.blue = color.z;
        }
    }

    public static final class Clouds {
        public final net.minecraft.world.WorldProvider provider;
        public float height;

        Clouds(net.minecraft.world.WorldProvider provider, float height) {
            this.provider = provider;
            this.height = height;
        }
    }

    public static net.minecraft.util.math.Vec3d skyColor(net.minecraft.world.World world, Entity entity, float partialTicks,
                                                       net.minecraft.util.math.Vec3d vanilla) {
        List<Step> steps = STEPS.steps();
        if (steps.isEmpty()) {
            return vanilla;
        }
        Sky s = new Sky(world, entity, partialTicks, vanilla);
        for (Step step : steps) {
            step.sky(s);
        }
        if (s.red == vanilla.x && s.green == vanilla.y && s.blue == vanilla.z) {
            return vanilla;
        }
        return new net.minecraft.util.math.Vec3d(s.red, s.green, s.blue);
    }

    public static float cloudHeight(net.minecraft.world.WorldProvider provider, float vanilla) {
        List<Step> steps = STEPS.steps();
        if (steps.isEmpty()) {
            return vanilla;
        }
        Clouds c = new Clouds(provider, vanilla);
        for (Step step : steps) {
            step.clouds(c);
        }
        return c.height;
    }

    private static volatile List<Step> cloudCheckedFor;
    private static volatile boolean movesClouds;

    public static boolean movesClouds() {
        List<Step> steps = STEPS.steps();
        if (steps != cloudCheckedFor) {
            boolean any = false;
            for (Step step : steps) {
                try {
                    any |= step.getClass().getMethod("clouds", Clouds.class).getDeclaringClass() != Step.class;
                } catch (NoSuchMethodException e) {
                    // cannot happen: Step declares it
                }
            }
            movesClouds = any;
            cloudCheckedFor = steps;
        }
        return movesClouds;
    }

    private static final OrderedSteps<Step> STEPS = new OrderedSteps<Step>(com.canoestudio.retrofuturecore.presentation.LookArea.SKY);

    public static void add(String version, String name, Step step) {
        STEPS.add(version, name, step);
    }

    public static OrderedSteps<Step> steps() {
        return STEPS;
    }

    public abstract static class Context {
        public final Entity entity;
        public final IBlockState state;
        public final double partialTicks;

        Context(EntityViewRenderEvent event) {
            this.entity = event.getEntity();
            this.state = event.getState();
            this.partialTicks = event.getRenderPartialTicks();
        }
    }

    public static final class Colors extends Context {
        public float red;
        public float green;
        public float blue;

        Colors(EntityViewRenderEvent.FogColors event) {
            super(event);
            this.red = event.getRed();
            this.green = event.getGreen();
            this.blue = event.getBlue();
        }
    }

    public static final class Density extends Context {
        private float density;
        private boolean set;

        Density(EntityViewRenderEvent.FogDensity event) {
            super(event);
            this.density = event.getDensity();
        }

        public float get() {
            return this.density;
        }

        public void set(float density) {
            this.density = density;
            this.set = true;
        }

        public boolean isSet() {
            return this.set;
        }
    }

    public static final class Distance extends Context {
        public final int fogMode;
        public final float far;
        private float start = Float.NaN;
        private float end = Float.NaN;

        Distance(EntityViewRenderEvent.RenderFogEvent event) {
            super(event);
            this.fogMode = event.getFogMode();
            this.far = event.getFarPlaneDistance();
        }

        public void set(float start, float end) {
            this.start = start;
            this.end = end;
        }

        public float start() {
            return this.start;
        }

        public float end() {
            return this.end;
        }
    }

    public static final class Events {

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onColors(EntityViewRenderEvent.FogColors event) {
            List<Step> steps = STEPS.steps();
            if (steps.isEmpty()) {
                return;
            }
            Colors c = new Colors(event);
            for (Step s : steps) {
                s.colors(c);
            }
            event.setRed(c.red);
            event.setGreen(c.green);
            event.setBlue(c.blue);
            last = finite(c.red) && finite(c.green) && finite(c.blue) ? new float[] {c.red, c.green, c.blue} : null;
        }

        /**
         * A mod's own fog color can come out NaN (a division by zero in its blend). Vanilla hands it straight to
         * {@code glFog}, and every shaded fragment that mixes with it turns NaN, so the whole screen goes black.
         * When the color left at the end of the event is not a number, the pipeline's own color stands in for it.
         */
        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void onColorsLast(EntityViewRenderEvent.FogColors event) {
            if (finite(event.getRed()) && finite(event.getGreen()) && finite(event.getBlue())) {
                return;
            }
            float[] c = last;
            if (c == null) {
                return;
            }
            event.setRed(c[0]);
            event.setGreen(c[1]);
            event.setBlue(c[2]);
        }

        private static boolean finite(float f) {
            return !Float.isNaN(f) && !Float.isInfinite(f);
        }

        /** The color this pipeline last produced, for {@link #onColorsLast}; null when it was not a number either. */
        private static volatile float[] last;

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onDensity(EntityViewRenderEvent.FogDensity event) {
            List<Step> steps = STEPS.steps();
            if (steps.isEmpty()) {
                return;
            }
            Density d = new Density(event);
            for (Step s : steps) {
                s.density(d);
            }
            if (d.isSet()) {
                event.setDensity(d.get());
                event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onFog(EntityViewRenderEvent.RenderFogEvent event) {
            List<Step> steps = STEPS.steps();
            if (steps.isEmpty()) {
                return;
            }
            Distance d = new Distance(event);
            for (Step s : steps) {
                s.distance(d);
            }
            if (!Float.isNaN(d.start)) {
                GlStateManager.setFogStart(d.start);
                GlStateManager.setFogEnd(d.end);
            }
        }
    }
}
