package com.canoestudio.retrofuturetrailsandtales.mechanics.client;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderBat;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

public final class MechanicsClient {

    static final ResourceLocation BAT_TEXTURE = new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "textures/entity/bat.png");

    private MechanicsClient() {
    }

    public static void init() {
        RenderingRegistry.registerEntityRenderingHandler(EntityBat.class, BatRender::new);
    }

    public static final class BatRender extends RenderLiving<EntityBat> {

        private final RenderBat old;

        BatRender(RenderManager manager) {
            super(manager, new ModelBat120(), 0.25F);
            this.old = new RenderBat(manager);
        }

        @Override
        public void doRender(EntityBat entity, double x, double y, double z, float entityYaw, float partialTicks) {
            if (!ModConfig.mechanics.batModel) {
                this.old.doRender(entity, x, y, z, entityYaw, partialTicks);
                return;
            }
            super.doRender(entity, x, y, z, entityYaw, partialTicks);
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityBat entity) {
            return BAT_TEXTURE;
        }
    }

    public static boolean canRenderName(Entity entity) {
        if (entity.getAlwaysRenderNameTagForRender() && entity.hasCustomName()) {
            return true;
        }
        return ModConfig.mechanics.entityNames && entity.hasCustomName() && entity == crosshairEntity();
    }

    static Entity crosshairEntity() {
        RayTraceResult hit = Minecraft.getMinecraft().objectMouseOver;
        return hit != null && hit.typeOfHit == RayTraceResult.Type.ENTITY ? hit.entityHit : null;
    }
}
