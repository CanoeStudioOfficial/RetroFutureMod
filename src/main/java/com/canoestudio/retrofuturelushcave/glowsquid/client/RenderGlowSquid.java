package com.canoestudio.retrofuturelushcave.glowsquid.client;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderSquid;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.util.ResourceLocation;

public class RenderGlowSquid extends RenderSquid {

    private static final ResourceLocation TEXTURE = new ResourceLocation(RetroFutureLushCave.MOD_ID, "textures/entity/squid/glow_squid.png");

    public RenderGlowSquid(RenderManager manager) {
        super(manager);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySquid entity) {
        return TEXTURE;
    }
}
