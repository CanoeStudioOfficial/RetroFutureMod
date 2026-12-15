package com.canoestudio.retrofuturetrickytrials.mounts.client;

import com.canoestudio.retrofuturetrailsandtales.camel.client.ModelCamel;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.mounts.EntityCamelHusk;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

final class CamelHuskClient {

    private CamelHuskClient() {
    }

    static void init() {
        RenderingRegistry.registerEntityRenderingHandler(EntityCamelHusk.class, RenderCamelHusk::new);
    }

    static final class RenderCamelHusk extends RenderLiving<EntityCamelHusk> {
        static final ResourceLocation TEXTURE = Content.id("textures/entity/camel/camel_husk.png");

        RenderCamelHusk(RenderManager manager) {
            super(manager, new ModelCamel(), 0.7F);
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityCamelHusk entity) {
            return TEXTURE;
        }
    }
}
