package com.canoestudio.retrofuturetrailsandtales.effectparticles;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.network.NetworkHandler;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.PotionColorCalculationEvent;
import net.minecraftforge.event.entity.living.PotionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class EffectParticles {

    public static final int AMBIENT_ALPHA = 38;
    public static final String VERSION = "1.20.5";

    public static final List<ResourceLocation> OWN_PARTICLE = Arrays.asList(
            new ResourceLocation("minecraft", "wind_charged"),
            new ResourceLocation("minecraft", "weaving"),
            new ResourceLocation("minecraft", "oozing"),
            new ResourceLocation("minecraft", "infested"),
            new ResourceLocation("retrofuturetrickytrials", "wind_charged"),
            new ResourceLocation("retrofuturetrickytrials", "weaving"),
            new ResourceLocation("retrofuturetrickytrials", "oozing"),
            new ResourceLocation("retrofuturetrickytrials", "infested"));

    private static final Map<EntityLivingBase, Synced> LAST = new WeakHashMap<EntityLivingBase, Synced>();
    private static final Map<EntityLivingBase, Boolean> PENDING = new WeakHashMap<EntityLivingBase, Boolean>();
    public static int sent;

    static final Map<Integer, Synced> CLIENT = new HashMap<Integer, Synced>();

    private EffectParticles() {
    }

    public static boolean active() {
        return ModConfig.misc.effectParticles && Presentation.isAtLeast(VERSION);
    }

    // ---------------------------------------------------------------------------------------------
    // What is synced
    // ---------------------------------------------------------------------------------------------

    public static final class Synced {
        public final int[] colors;
        public final boolean ambient;

        public Synced(int[] colors, boolean ambient) {
            this.colors = colors;
            this.ambient = ambient;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Synced && ((Synced) o).ambient == this.ambient && Arrays.equals(((Synced) o).colors, this.colors);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(this.colors) * 2 + (this.ambient ? 1 : 0);
        }

        @Override
        public String toString() {
            StringBuilder b = new StringBuilder("[");
            for (int c : this.colors) {
                b.append(b.length() > 1 ? "," : "").append(String.format("%08x", c));
            }
            return b.append(this.ambient ? "] ambient" : "]").toString();
        }
    }

    public static Synced compute(EntityLivingBase entity) {
        Collection<PotionEffect> effects = entity.getActivePotionEffects();
        int[] colors = new int[effects.size()];
        int n = 0;
        boolean ambient = true;
        for (PotionEffect effect : effects) {
            if (!effect.doesShowParticles()) {
                continue;
            }
            ambient &= effect.getIsAmbient();
            colors[n++] = color(effect);
        }
        colors = Arrays.copyOf(colors, n);
        // The pick is random, so the order means nothing; sorted, a list compares equal whatever the map's order.
        Arrays.sort(colors);
        return new Synced(colors, ambient);
    }

    public static int color(PotionEffect effect) {
        Potion potion = effect.getPotion();
        int alpha = OWN_PARTICLE.contains(potion.getRegistryName()) ? 0 : effect.getIsAmbient() ? AMBIENT_ALPHA : 255;
        return alpha << 24 | potion.getLiquidColor() & 0xFFFFFF;
    }

    public static Synced lastSent(EntityLivingBase entity) {
        return LAST.get(entity);
    }

    // ---------------------------------------------------------------------------------------------
    // Server: sending
    // ---------------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void colorCalculated(PotionColorCalculationEvent event) {
        changed(event.getEntityLiving());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void removed(PotionEvent.PotionRemoveEvent event) {
        changed(event.getEntityLiving());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void expired(PotionEvent.PotionExpiryEvent event) {
        changed(event.getEntityLiving());
    }

    private static void changed(EntityLivingBase entity) {
        if (entity != null && entity.world != null && !entity.world.isRemote) {
            PENDING.put(entity, Boolean.TRUE);
        }
    }

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        if (event.world.getTotalWorldTime() % 20 == 0) {
            // Once a second, entities with particles are looked at again: an effect taken away by a mod without an
            // event is caught here.
            for (EntityLivingBase entity : LAST.keySet()) {
                PENDING.put(entity, Boolean.TRUE);
            }
        }
        if (PENDING.isEmpty()) {
            return;
        }
        List<EntityLivingBase> here = new ArrayList<EntityLivingBase>();
        for (EntityLivingBase entity : PENDING.keySet()) {
            if (entity.world == event.world) {
                here.add(entity);
            }
        }
        for (EntityLivingBase entity : here) {
            PENDING.remove(entity);
            update(entity);
        }
    }

    static void update(EntityLivingBase entity) {
        Synced now = entity.isDead ? new Synced(new int[0], true) : compute(entity);
        Synced last = LAST.get(entity);
        boolean empty = now.colors.length == 0;
        if (last == null ? empty : last.equals(now)) {
            if (empty) {
                LAST.remove(entity);
            }
            return;
        }
        if (entity.world instanceof WorldServer && NetworkHandler.channel != null) {
            ((WorldServer) entity.world).getEntityTracker().sendToTrackingAndSelf(entity,
                    NetworkHandler.channel.getPacketFrom(new EffectParticlesMessage(entity.getEntityId(), now)));
            sent++;
        }
        if (empty) {
            LAST.remove(entity);
        } else {
            LAST.put(entity, now);
        }
    }

    static void sendTo(EntityLivingBase entity, EntityPlayerMP player) {
        Synced now = compute(entity);
        if (now.colors.length > 0 && NetworkHandler.channel != null && player.connection != null) {
            NetworkHandler.channel.sendTo(new EffectParticlesMessage(entity.getEntityId(), now), player);
            sent++;
        }
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityLivingBase && event.getEntityPlayer() instanceof EntityPlayerMP) {
            sendTo((EntityLivingBase) event.getTarget(), (EntityPlayerMP) event.getEntityPlayer());
        }
    }

    @SubscribeEvent
    public static void loggedIn(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        self(event.player);
    }

    @SubscribeEvent
    public static void respawned(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent event) {
        self(event.player);
    }

    @SubscribeEvent
    public static void changedDimension(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        self(event.player);
    }

    private static void self(net.minecraft.entity.player.EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            sendTo(player, (EntityPlayerMP) player);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Client: drawing (patch P3)
    // ---------------------------------------------------------------------------------------------

    public static int effectColor(int vanilla, EntityLivingBase entity) {
        World world = entity.world;
        if (world == null || !world.isRemote || CLIENT.isEmpty()) {
            return vanilla;
        }
        Synced synced = CLIENT.get(entity.getEntityId());
        if (synced == null || !active()) {
            return vanilla;
        }
        int color = roll(entity.getRNG(), entity.isInvisible(), synced);
        if (color != 0) {
            Random random = entity.getRNG();
            // 1.20.6's getRandomX(0.5), getRandomY(), getRandomZ(0.5), in that order.
            double x = entity.posX + (2.0 * random.nextDouble() - 1.0) * entity.width * 0.5;
            double y = entity.posY + entity.height * random.nextDouble();
            double z = entity.posZ + (2.0 * random.nextDouble() - 1.0) * entity.width * 0.5;
            com.canoestudio.retrofuturetrailsandtales.effectparticles.client.EffectParticlesClient.spawn(x, y, z, color);
        }
        return 0;
    }

    public static int roll(Random random, boolean invisible, Synced synced) {
        if (synced.colors.length == 0) {
            return 0;
        }
        int rate = invisible ? 15 : 4;
        int ambient = synced.ambient ? 5 : 1;
        if (random.nextInt(rate * ambient) != 0) {
            return 0;
        }
        int color = synced.colors[random.nextInt(synced.colors.length)];
        return color >>> 24 == 0 ? 0 : color;
    }

    public static Map<Integer, Synced> clientLists() {
        return CLIENT;
    }

    public static void received(int entityId, Synced synced) {
        CLIENT.put(entityId, synced);
    }
}
