package com.canoestudio.retrofuturetrailsandtales.effectparticles.client;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.effectparticles.EffectParticles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Iterator;

public final class EffectParticlesClient {

    public static int drawn;
    public static int lastColor;

    private int ticks;

    private EffectParticlesClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new EffectParticlesClient());
        // `runClient -Pselftest=liveeffects`: the client check (not "client", which runs the look-and-feel one), reached by name (a release jar has no test classes).
        String selftest = System.getProperty(RetroFutureTrailsAndTales.MOD_ID + ".selftest");
        if (selftest != null && selftest.contains("liveeffects")) {
            try {
                Class.forName("com.canoestudio.retrofuturetrailsandtales.selftest.ClientEffectParticlesTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureTrailsAndTales.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build", e);
            }
        }
    }

    public static void schedule(final int entityId, final EffectParticles.Synced synced) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                EffectParticles.received(entityId, synced);
            }
        });
    }

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote) {
            clear(event.getEntity().getEntityId());
        }
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            clearAll();
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++this.ticks % 100 != 0) {
            return;
        }
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            clearAll();
            return;
        }
        for (Iterator<Integer> it = ids().iterator(); it.hasNext(); ) {
            if (world.getEntityByID(it.next()) == null) {
                it.remove();
            }
        }
    }

    private static java.util.Set<Integer> ids() {
        return EffectParticles.clientLists().keySet();
    }

    private static void clear(int id) {
        EffectParticles.clientLists().remove(id);
    }

    private static void clearAll() {
        EffectParticles.clientLists().clear();
    }

    public static void spawn(double x, double y, double z, int argb) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!shown(mc, x, y, z)) {
            return;
        }
        Particle particle = mc.effectRenderer.spawnEffectParticle(EnumParticleTypes.SPELL_MOB.getParticleID(), x, y, z, 1.0, 1.0, 1.0);
        if (particle == null) {
            return;
        }
        particle.setRBGColorF((argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F);
        particle.setAlphaF((argb >>> 24) / 255.0F);
        drawn++;
        lastColor = argb;
    }

    private static boolean shown(Minecraft mc, double x, double y, double z) {
        Entity view = mc.getRenderViewEntity();
        if (view == null || mc.world == null || mc.effectRenderer == null) {
            return false;
        }
        double dx = view.posX - x;
        double dy = view.posY - y;
        double dz = view.posZ - z;
        // calculateParticleLevel runs first, and draws from the world's random whether or not the particle is in range.
        int level = mc.gameSettings.particleSetting;
        if (level == 1 && mc.world.rand.nextInt(3) == 0) {
            level = 2;
        }
        return dx * dx + dy * dy + dz * dz <= 1024.0 && level <= 1;
    }
}
