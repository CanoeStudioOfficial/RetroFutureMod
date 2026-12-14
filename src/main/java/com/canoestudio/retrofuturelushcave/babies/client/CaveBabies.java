package com.canoestudio.retrofuturelushcave.babies.client;

import com.canoestudio.retrofuturelushcave.axolotl.AxolotlVariant;
import com.canoestudio.retrofuturelushcave.axolotl.EntityAxolotl;
import com.canoestudio.retrofuturelushcave.babies.client.model.BabyAxolotlModel;
import com.canoestudio.retrofuturelushcave.babies.client.model.BabyGoatModel;
import com.canoestudio.retrofuturelushcave.babies.client.render.BabyRender;
import com.canoestudio.retrofuturelushcave.babies.client.render.BabyWrapper;
import com.canoestudio.retrofuturecore.goat.EntityGoat;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

public final class CaveBabies {

    private CaveBabies() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends EntityLiving> Render<T> wrap(Render<T> adult, BabyRender<T> baby) {
        return new BabyWrapper(adult, baby);
    }

    public static Render<EntityGoat> goat(RenderManager manager, Render<EntityGoat> adult) {
        final ResourceLocation texture = BabyRender.tex("goat/goat_baby");
        return wrap(adult, new BabyRender<EntityGoat>(manager, new BabyGoatModel(), 0.7F, new BabyRender.Texture<EntityGoat>() {
            @Override
            public ResourceLocation get(EntityGoat goat) {
                return texture;
            }
        }));
    }

    public static Render<EntityAxolotl> axolotl(RenderManager manager, Render<EntityAxolotl> adult) {
        final ResourceLocation[] textures = new ResourceLocation[AxolotlVariant.values().length];
        for (AxolotlVariant v : AxolotlVariant.values()) {
            textures[v.id] = BabyRender.tex("axolotl/axolotl_" + v.name + "_baby");
        }
        return wrap(adult, new BabyRender<EntityAxolotl>(manager, new BabyAxolotlModel(), 0.5F, new BabyRender.Texture<EntityAxolotl>() {
            @Override
            public ResourceLocation get(EntityAxolotl axolotl) {
                return textures[axolotl.getVariant().id];
            }
        }));
    }
}
