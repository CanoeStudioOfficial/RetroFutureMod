package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class LayerInstaller {

    private static boolean installed;

    @javax.annotation.Nullable
    private static RenderLivingBase<?> installedOn;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderLiving(RenderLivingEvent.Pre<?> event) {
        if (!(event.getEntity() instanceof EntityVillager)) {
            return;
        }
        if (installed) {
            blankForLayer(event);
            return;
        }

        // Set before attempting, so a failure is not retried on every villager on every frame.
        installed = true;

        try {
            // Under the 26.1 baby wrapper, when Game Drops' babies are on: the 1.14 skins go on the renderer adults use.
            install(com.canoestudio.retrofuturevillageandpillage.babies.client.BabyModels.unwrap(Minecraft.getMinecraft()
                    .getRenderManager().getEntityClassRenderObject(EntityVillager.class)));
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.error(
                    "Could not attach the villager level badge layer. Trading is unaffected; "
                            + "villagers simply will not show their rank.", e);
        }
    }

    private static void blankForLayer(RenderLivingEvent.Pre<?> event) {
        EntityVillager villager = (EntityVillager) event.getEntity();
        if (event.getRenderer() != installedOn || villager.isInvisible()
                || !com.canoestudio.retrofuturevillageandpillage.ModConfig.display.useModernVillagerSkins) {
            return;
        }
        VanillaSkinSuppressor.blankWhileDrawing(villager.getProfessionForge());
    }

    @SubscribeEvent
    public void onRenderPost(RenderLivingEvent.Post<?> event) {
        if (event.getEntity() instanceof EntityVillager) {
            VanillaSkinSuppressor.restore();
        }
    }

    @SuppressWarnings("unchecked")
    private void install(Render<?> render) {
        if (!(render instanceof RenderLivingBase)) {
            RetroFutureVillageAndPillage.LOGGER.warn(
                    "The villager renderer is a {}, which has no layers to add to. Skipping the "
                            + "level badge.", render == null ? "null" : render.getClass().getName());
            return;
        }

        RenderLivingBase<?> living = (RenderLivingBase<?>) render;
        installedOn = living;

        Field field = ReflectionHelper.findField(RenderLivingBase.class, "layerRenderers", "field_177097_h");
        field.setAccessible(true);

        List<LayerRenderer<?>> layers;
        try {
            layers = (List<LayerRenderer<?>>) field.get(living);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        // One layer, not two. The rank badge is composited into the same texture as the outfit, so
        // there is no second pass to order against the first.
        layers.add((LayerRenderer) new LayerVillagerSkin(living));

        // 1.14's model mirrors the left arm; 1.12.2's does not. See VillagerArms.
        VillagerArms.mirrorLeftArm(living.getMainModel());

        // What a villager holds up to show a player its trades. See ShowWares.
        layers.add((LayerRenderer) new LayerVillagerHeldItem());

        // Only now that a villager is actually being rendered is it safe to blank the vanilla
        // textures: the texture manager is up and every mod has finished registering professions.
        VanillaSkinSuppressor.apply();

        RetroFutureVillageAndPillage.LOGGER.info("Villager skin layer attached to {}.", living.getClass().getName());
    }
}
