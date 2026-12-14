package com.canoestudio.retrofuturecore.command.tick.client;

import com.canoestudio.retrofuturecore.command.tick.TickHooks;
import com.canoestudio.retrofuturecore.command.tick.TickRateManager;
import com.canoestudio.retrofuturecore.command.tick.Ticks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.crash.CrashReport;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ReportedException;
import net.minecraft.util.Timer;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

import java.lang.reflect.Field;

public final class ClientTicks {

    private static final float DEFAULT_TICK_MILLIS = 50.0F;
    private static Field tickLength;
    private static Timer timer;

    private ClientTicks() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new ClientTicks.Events());
        TickHooks.paused = () -> Minecraft.getMinecraft().isGamePaused();
    }

    public static void schedule(Runnable task) {
        Minecraft.getMinecraft().addScheduledTask(task);
    }

    public static float tickTargetMillis(boolean inWorld, TickRateManager manager) {
        if (inWorld && manager.runsNormally()) {
            return Math.max(DEFAULT_TICK_MILLIS, manager.millisecondsPerTick());
        }
        return DEFAULT_TICK_MILLIS;
    }

    public static float timerTickLength() {
        try {
            return tickLength().getFloat(timer());
        } catch (ReflectiveOperationException e) {
            return Float.NaN;
        }
    }

    private static Timer timer() {
        if (timer == null) {
            timer = ObfuscationReflectionHelper.getPrivateValue(Minecraft.class, Minecraft.getMinecraft(), "field_71428_T");
        }
        return timer;
    }

    private static Field tickLength() {
        if (tickLength == null) {
            tickLength = ObfuscationReflectionHelper.findField(Timer.class, "field_194149_e");
        }
        return tickLength;
    }

    public static boolean screenInputEachFrame(boolean inWorld, boolean screenOpen, TickRateManager manager) {
        return screenOpen && tickTargetMillis(inWorld, manager) > DEFAULT_TICK_MILLIS;
    }

    static void frame() {
        syncTimer();
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen screen = mc.currentScreen;
        if (screenInputEachFrame(mc.world != null, screen != null, Ticks.client())) {
            try {
                screen.handleInput();
            } catch (Throwable t) {
                CrashReport report = CrashReport.makeCrashReport(t, "Updating screen events");
                report.makeCategory("Affected screen").addCrashSection("Screen name", screen.getClass().getCanonicalName());
                throw new ReportedException(report);
            }
            // A screen closed, or a world left, by that input: the tick length for the new state.
            syncTimer();
        }
    }

    static void syncTimer() {
        Minecraft mc = Minecraft.getMinecraft();
        float target = tickTargetMillis(mc.world != null, Ticks.client());
        try {
            Field field = tickLength();
            Timer t = timer();
            if (field.getFloat(t) != target) {
                field.setFloat(t, target);
            }
        } catch (ReflectiveOperationException ignored) {
            // A timer this mod cannot reach keeps vanilla's 20 per second.
        }
    }

    // ---- P40 hooks ---------------------------------------------------------------------------------------------

    private static boolean frozen() {
        return !Ticks.client().runsNormally();
    }

    public static void updateParticles(ParticleManager particles) {
        if (!frozen()) {
            particles.updateEffects();
        } else {
            settle(particles);
        }
    }

    private static Field fxLayers;
    private static Field[] settleFields;
    private static boolean settleBroken;

    @SuppressWarnings("unchecked")
    private static void settle(ParticleManager particles) {
        if (settleBroken) {
            return;
        }
        try {
            if (fxLayers == null) {
                fxLayers = ObfuscationReflectionHelper.findField(ParticleManager.class, "field_78876_b");
                String[][] pairs = {{"field_187123_c", "field_187126_f"}, {"field_187124_d", "field_187127_g"},
                        {"field_187125_e", "field_187128_h"}, {"field_190015_G", "field_190014_F"}};
                settleFields = new Field[pairs.length * 2];
                for (int i = 0; i < pairs.length; i++) {
                    settleFields[i * 2] = ObfuscationReflectionHelper.findField(net.minecraft.client.particle.Particle.class, pairs[i][0]);
                    settleFields[i * 2 + 1] = ObfuscationReflectionHelper.findField(net.minecraft.client.particle.Particle.class, pairs[i][1]);
                }
            }
            java.util.ArrayDeque<net.minecraft.client.particle.Particle>[][] layers =
                    (java.util.ArrayDeque<net.minecraft.client.particle.Particle>[][]) fxLayers.get(particles);
            for (java.util.ArrayDeque<net.minecraft.client.particle.Particle>[] layer : layers) {
                for (java.util.ArrayDeque<net.minecraft.client.particle.Particle> queue : layer) {
                    for (net.minecraft.client.particle.Particle p : queue) {
                        settleFields[0].setDouble(p, settleFields[1].getDouble(p));
                        settleFields[2].setDouble(p, settleFields[3].getDouble(p));
                        settleFields[4].setDouble(p, settleFields[5].getDouble(p));
                        settleFields[6].setFloat(p, settleFields[7].getFloat(p));
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            settleBroken = true;
            com.canoestudio.retrofuturecore.RetroFutureCore.LOGGER.warn("Frozen particles keep 1.12.2's drawing between ticks", e);
        }
    }

    public static void animateTick(WorldClient world, int x, int y, int z) {
        if (!frozen()) {
            world.doVoidFogParticles(x, y, z);
        }
    }

    public static void setTotalWorldTime(World world, long time) {
        if (!frozen()) {
            world.setTotalWorldTime(time);
        }
    }

    public static void setWorldTime(World world, long time) {
        if (!frozen()) {
            world.setWorldTime(time);
        }
    }

    public static float entityPartialTicks(Entity entity, float partialTicks) {
        return Ticks.client().isEntityFrozen(entity) ? 1.0F : partialTicks;
    }

    public static float tilePartialTicks(TileEntity tile, float partialTicks) {
        return frozen() ? 1.0F : partialTicks;
    }

    public static final class Events {

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.START) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world == null) {
                // No level, no level's manager (26.3 makes a new one with each ClientLevel).
                if (Ticks.client().tickrate() != 20.0F || Ticks.client().isFrozen() || !Ticks.client().runsNormally()) {
                    Ticks.client().reset();
                }
            } else if (!mc.isGamePaused()) {
                Ticks.client().tick();
            }
            syncTimer();
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onRenderTick(TickEvent.RenderTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                frame();
            }
        }

        @SubscribeEvent
        public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            schedule(() -> {
                Ticks.client().reset();
                syncTimer();
            });
        }
    }
}
