package com.canoestudio.retrofuturevillageandpillage.babies.client.render;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

public class BabyRender<T extends EntityLiving> extends RenderLiving<T> {

    public interface Texture<T> {
        ResourceLocation get(T entity);
    }

    private final Texture<T> texture;

    public BabyRender(RenderManager manager, ModelBase model, float shadow, Texture<T> texture) {
        super(manager, model, shadow);
        this.texture = texture;
    }

    public static ResourceLocation tex(String path) {
        return new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "textures/entity/" + path + ".png");
    }

    public ResourceLocation texture(T entity) {
        return texture.get(entity);
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return texture.get(entity);
    }

    public boolean handles(T entity) {
        return true;
    }
}
