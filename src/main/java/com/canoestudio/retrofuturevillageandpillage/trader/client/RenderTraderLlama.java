package com.canoestudio.retrofuturevillageandpillage.trader.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.model.ModelLlama;
import net.minecraft.client.renderer.entity.RenderLlama;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.passive.EntityLlama;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderTraderLlama extends RenderLlama {

    private static final ResourceLocation DECOR =
            new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "textures/entity/llama/decor/trader_llama.png");

    public RenderTraderLlama(RenderManager manager) {
        super(manager);
        addLayer(new Decor());
    }

    private final class Decor implements LayerRenderer<EntityLlama> {

        private final ModelLlama model = new ModelLlama(0.5F);

        @Override
        public void doRenderLayer(EntityLlama llama, float limbSwing, float limbSwingAmount, float partialTicks,
                                  float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            if (llama.hasColor()) {
                return;
            }
            bindTexture(DECOR);
            this.model.setModelAttributes(getMainModel());
            this.model.render(llama, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
