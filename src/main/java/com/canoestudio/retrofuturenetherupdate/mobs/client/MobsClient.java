package com.canoestudio.retrofuturenetherupdate.mobs.client;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.babies.client.NetherBabies;
import com.canoestudio.retrofuturenetherupdate.mobs.MobsContent;

import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;

public final class MobsClient {

    static final ResourceLocation TEXTURE = new ResourceLocation(RetroFutureNetherUpdate.MOD_ID,
            "textures/entity/piglin/zombified_piglin.png");

    private MobsClient() {
    }

    public static void init() {
        if (!MobsContent.enabled()) {
            return;
        }
        RenderingRegistry.registerEntityRenderingHandler(EntityPigZombie.class,
                m -> NetherBabies.zombifiedPiglin(m, new RenderZombifiedPiglin(m)));
    }

    static final class RenderZombifiedPiglin extends RenderBiped<EntityPigZombie> {

        RenderZombifiedPiglin(RenderManager manager) {
            super(manager, new ModelZombifiedPiglin(), 0.5F);
            this.addLayer(new LayerBipedArmor(this) {
                @Override
                protected void initArmor() {
                    this.modelLeggings = new ModelZombie(0.5F, true);
                    this.modelArmor = new ModelZombie(1.02F, true);
                }
            });
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityPigZombie entity) {
            return TEXTURE;
        }
    }
}
