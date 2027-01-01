package com.canoestudio.retrofuturetrickytrials.animals.client;

import com.canoestudio.retrofuturecore.util.ModIds;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.animals.AnimalsContent;
import com.canoestudio.retrofuturetrickytrials.animals.EntityColoredEgg;
import com.canoestudio.retrofuturetrickytrials.animals.FarmAnimals;
import com.canoestudio.retrofuturetrickytrials.animals.FarmVariant;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityPig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Map;

/** The animals stream's renderers, called from the mod's pre-init on a client only, and the variant packet's end. */
public final class AnimalsClient {

    private AnimalsClient() {
    }

    public static void init() {
        if (!AnimalsContent.enabled()) {
            return;
        }
        // Registered after vanilla's, so these replace RenderCow, RenderPig and RenderChicken.
        if (ModConfig.animals.cowVariants) {
            RenderingRegistry.registerEntityRenderingHandler(EntityCow.class, FarmRenderers.Cow::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityMooshroom.class, MooshroomLook::renderer);
        }
        if (ModConfig.animals.pigVariants) {
            RenderingRegistry.registerEntityRenderingHandler(EntityPig.class, FarmRenderers.Pig::new);
        }
        if (ModConfig.animals.chickenVariants) {
            RenderingRegistry.registerEntityRenderingHandler(EntityChicken.class, FarmRenderers.Chicken::new);
        }
        if (ModIds.loaded(BETTER_ANIMALS)) {
            MinecraftForge.EVENT_BUS.register(new AnimalsClient.Adopter());
        }
        if (AnimalsContent.eggs()) {
            RenderingRegistry.registerEntityRenderingHandler(EntityColoredEgg.class,
                    manager -> new FarmRenderers.Egg(manager, Minecraft.getMinecraft().getRenderItem()));
        }
    }

    /** Better Animal Models (Cyber's), which replaces the cow, pig and chicken renderers at the model registry event. */
    static final String BETTER_ANIMALS = "betteranimals";

    /**
     * On the first client tick, once the render manager holds every mod's renderers: puts this mod's variant renderers
     * back over Better Animal Models' and hands them its renderers for the temperate animal. Better Animal Models
     * registers after this mod's pre-init, so its renderers win and draw every variant with its one texture; its
     * models (128x64, its own parts) cannot take 1.21.5's textures, so the warm and cold animals keep 1.21.5's models.
     */
    static final class Adopter {
        private boolean done;

        @SubscribeEvent
        public void tick(TickEvent.ClientTickEvent event) {
            if (this.done || event.phase != TickEvent.Phase.END || Minecraft.getMinecraft().getRenderManager() == null) {
                return;
            }
            this.done = true;
            adoptReplacements(Minecraft.getMinecraft().getRenderManager());
        }
    }

    @SuppressWarnings("unchecked")
    static void adoptReplacements(RenderManager manager) {
        Map<Class<? extends Entity>, Render<? extends Entity>> map = manager.entityRenderMap;
        StringBuilder adopted = new StringBuilder();
        if (ModConfig.animals.cowVariants && !(map.get(EntityCow.class) instanceof FarmRenderers.Cow)) {
            FarmRenderers.Cow r = new FarmRenderers.Cow(manager);
            r.temperate = (Render<EntityCow>) map.get(EntityCow.class);
            map.put(EntityCow.class, r);
            adopted.append(" cow (").append(name(r.temperate)).append(')');
        }
        if (ModConfig.animals.pigVariants && !(map.get(EntityPig.class) instanceof FarmRenderers.Pig)) {
            FarmRenderers.Pig r = new FarmRenderers.Pig(manager);
            r.temperate = (Render<EntityPig>) map.get(EntityPig.class);
            map.put(EntityPig.class, r);
            adopted.append(" pig (").append(name(r.temperate)).append(')');
        }
        if (ModConfig.animals.chickenVariants && !(map.get(EntityChicken.class) instanceof FarmRenderers.Chicken)) {
            FarmRenderers.Chicken r = new FarmRenderers.Chicken(manager);
            r.temperate = (Render<EntityChicken>) map.get(EntityChicken.class);
            map.put(EntityChicken.class, r);
            adopted.append(" chicken (").append(name(r.temperate)).append(')');
        }
        RetroFutureTrickyTrials.LOGGER.info("RetroFuture check: Better Animal Models is installed: temperate animals use its"
                + " models, warm and cold ones 1.21.5's; renderers taken back for:{}", adopted.length() == 0 ? " none" : adopted);
    }

    private static String name(Render<?> r) {
        return r == null ? "none" : r.getClass().getSimpleName();
    }

    /** From packet 80, on the network thread: sets the variant on the client's entity on the main thread. */
    public static void schedule(final int entityId, final String variant) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.world == null) {
                return;
            }
            Entity e = mc.world.getEntityByID(entityId);
            if (e != null) {
                FarmAnimals.setVariantId(e, variant);
            }
        });
    }
}
