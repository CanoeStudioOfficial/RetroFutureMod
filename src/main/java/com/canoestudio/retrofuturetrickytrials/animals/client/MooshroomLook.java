package com.canoestudio.retrofuturetrickytrials.animals.client;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.animals.FarmVariant;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelCow;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderMooshroom;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/**
 * 1.21.5's red mooshroom: the new cow's model, with its muzzle, and its 64x64 texture.
 *
 * <p>1.12.2's own renderer keeps drawing it, with this model put in: other mods look for that renderer (Game Drops'
 * babies, Village &amp; Pillage's brown mooshrooms, Core's resource packs). The model binds its texture itself.
 */
final class MooshroomLook extends ModelCow {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, "textures/entity/cow/red_mooshroom.png");

    private MooshroomLook() {
        ModelFarmCow cow = new ModelFarmCow(FarmVariant.TEMPERATE);
        this.textureWidth = cow.textureWidth;
        this.textureHeight = cow.textureHeight;
        this.head = cow.head;
        this.body = cow.body;
        this.leg1 = cow.leg1;
        this.leg2 = cow.leg2;
        this.leg3 = cow.leg3;
        this.leg4 = cow.leg4;
        this.childYOffset = 8.0F;
        this.childZOffset = 6.0F;
    }

    static Render<EntityMooshroom> renderer(RenderManager manager) {
        RenderMooshroom render = new RenderMooshroom(manager);
        ObfuscationReflectionHelper.setPrivateValue(RenderLivingBase.class, render, new MooshroomLook(), "field_77045_g");
        return render;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        super.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
    }
}
