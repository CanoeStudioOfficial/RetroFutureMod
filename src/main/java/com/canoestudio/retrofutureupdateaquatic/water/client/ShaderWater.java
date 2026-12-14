package com.canoestudio.retrofutureupdateaquatic.water.client;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.PseudoWaterBlock;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class ShaderWater {

    private ShaderWater() {
    }

    public static IBlockState shaderBlockState(IBlockState state) {
        try {
            Block block = state.getBlock();
            if (block instanceof PseudoWaterBlock && ((PseudoWaterBlock) block).isPseudoWater()
                    && MinecraftForgeClient.getRenderLayer() == BlockRenderLayer.TRANSLUCENT
                    && ((PseudoWaterBlock) block).isWater(state)) {
                return Blocks.WATER.getDefaultState();
            }
        } catch (RuntimeException e) {
            // Never break chunk building over a shader tag.
        }
        return state;
    }

    public static boolean pseudoWaterLayer(BlockRenderLayer layer) {
        return layer == BlockRenderLayer.CUTOUT || layer == BlockRenderLayer.TRANSLUCENT;
    }

    public static void splitLayers(ModelBakeEvent event) {
        int wrapped = 0;
        for (ModelResourceLocation key : new ArrayList<>(event.getModelRegistry().getKeys())) {
            if (RetroFutureUpdateAquatic.MOD_ID.equals(key.getNamespace()) && key.getPath().startsWith("pseudo_water/")) {
                IBakedModel model = event.getModelRegistry().getObject(key);
                if (model != null && !(model instanceof LayerSplit)) {
                    event.getModelRegistry().putObject(key, new LayerSplit(model));
                    wrapped++;
                }
            }
        }
        RetroFutureUpdateAquatic.LOGGER.debug("Pseudo-water models split by layer: {}", wrapped);
    }

    static boolean water(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.getSprite();
        String name = sprite == null ? "" : sprite.getIconName();
        return name.startsWith("minecraft:blocks/water_");
    }

    public static final class LayerSplit extends BakedModelWrapper<IBakedModel> {

        LayerSplit(IBakedModel model) {
            super(model);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            List<BakedQuad> all = this.originalModel.getQuads(state, side, rand);
            BlockRenderLayer layer = MinecraftForgeClient.getRenderLayer();
            if (layer == null || all.isEmpty()) {
                return all;
            }
            boolean wantWater = layer == BlockRenderLayer.TRANSLUCENT;
            List<BakedQuad> out = new ArrayList<>(all.size());
            for (BakedQuad quad : all) {
                if (water(quad) == wantWater) {
                    out.add(quad);
                }
            }
            return out;
        }
    }
}
