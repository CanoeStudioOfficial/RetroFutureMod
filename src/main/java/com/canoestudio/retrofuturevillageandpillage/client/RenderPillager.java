package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.illager.EntityPillager;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerCustomHead;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;

/** 1.14's pillager renderer: the illager scale, the crossbow drawn in its hand, and a captain's banner on its head. */
public final class RenderPillager extends RenderLiving<EntityPillager> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "textures/entity/illager/pillager.png");

    public RenderPillager(RenderManager manager) {
        super(manager, new ModelPillager(), 0.5F);
        // 1.14's IllagerRenderer: HeadLayer, which draws the ominous banner a captain wears.
        addLayer(new LayerCustomHead(((ModelPillager) getMainModel()).getHead()));
        addLayer(new LayerHeldItem(this) {
            @Override
            protected void translateToHand(EnumHandSide side) {
                ((ModelPillager) this.livingEntityRenderer.getMainModel()).getArm(side).postRender(0.0625F);
            }
        });
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityPillager entity) {
        return TEXTURE;
    }

    /** Illagers are drawn at fifteen sixteenths, as vanilla's are. */
    @Override
    protected void preRenderCallback(EntityPillager entity, float partialTicks) {
        GlStateManager.scale(0.9375F, 0.9375F, 0.9375F);
    }
}
