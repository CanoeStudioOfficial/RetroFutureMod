package com.canoestudio.retrofuturenetherupdate.soul.client;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleFlame;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class SoulClient {

    private static TextureAtlasSprite flame;
    private static final TextureAtlasSprite[] SOUL = new TextureAtlasSprite[11];

    private SoulClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new SoulClient());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        flame = event.getMap().registerSprite(new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, "particle/soul_fire_flame"));
        for (int i = 0; i < SOUL.length; i++) {
            SOUL[i] = event.getMap().registerSprite(new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, "particle/soul_" + i));
        }
    }

    public static void soulFlame(World world, double x, double y, double z, double vx, double vy, double vz) {
        if (flame != null) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new Flame(world, x, y, z, vx, vy, vz));
        }
    }

    public static void soul(World world, double x, double y, double z, double vx, double vy, double vz) {
        if (SOUL[0] != null) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new Soul(world, x, y, z, vx, vy, vz));
        }
    }

    private static final class Flame extends ParticleFlame {
        private boolean atlas;

        Flame(World world, double x, double y, double z, double vx, double vy, double vz) {
            super(world, x, y, z, vx, vy, vz);
            this.atlas = true;
            setParticleTexture(flame);
        }

        @Override
        public int getFXLayer() {
            return this.atlas ? 1 : 0;
        }
    }

    private static final class Soul extends ParticleFlame {
        private boolean atlas;

        Soul(World world, double x, double y, double z, double vx, double vy, double vz) {
            super(world, x, y, z, vx, vy, vz);
            this.atlas = true;
            this.particleScale *= 1.5F;
            setParticleTexture(SOUL[0]);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            int frame = Math.min(SOUL.length - 1, this.particleAge * SOUL.length / Math.max(1, this.particleMaxAge));
            setParticleTexture(SOUL[frame]);
        }

        @Override
        public int getFXLayer() {
            return this.atlas ? 1 : 0;
        }
    }
}
