package com.canoestudio.retrofuturecore.goat.client;

import com.canoestudio.retrofuturecore.goat.EntityGoat;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.function.BiFunction;

@SideOnly(Side.CLIENT)
public final class GoatClient {

    @Nullable
    private static BiFunction<RenderManager, Render<EntityGoat>, Render<EntityGoat>> wrapper;

    private GoatClient() {
    }

    public static void preInit() {
        RenderingRegistry.registerEntityRenderingHandler(EntityGoat.class, manager -> {
            Render<EntityGoat> adult = new RenderGoat(manager);
            return wrapper == null ? adult : wrapper.apply(manager, adult);
        });
    }

    public static void setWrapper(@Nullable BiFunction<RenderManager, Render<EntityGoat>, Render<EntityGoat>> wrap) {
        wrapper = wrap;
    }
}
