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

/**
 * Shader packs and the water surface that kelp, seagrass, coral, bubble columns and the conduit draw without
 * Fluidlogged API ({@code PseudoWater}).
 *
 * <p>An OptiFine shader pack knows water by its block id: OptiFine tags every vertex a block draws with that block's
 * id ({@code SVertexBuilder.pushEntity}), the pack's {@code block.properties} maps {@code minecraft:water} to its
 * water id, and only quads with that id get the pack's water (color, transparency, waves, reflections). Without
 * Fluidlogged API these blocks are the water in their space and draw its surface in their own model, so the surface
 * was tagged as seagrass (or kelp, coral...) and drawn as plain tinted glass: opaque blue squares in the water.
 *
 * <ul>
 *   <li>{@link #splitLayers}: the plant draws in the cut-out layer, as with Fluidlogged API, and only the water
 *       surface in the translucent layer.</li>
 *   <li>{@link #shaderBlockState}, called at the head of OptiFine's {@code SVertexBuilder.pushEntity} (patch
 *       {@code asm.ShaderWaterPatch}): in the translucent layer such a block reports vanilla water, so its surface
 *       carries water's id. The plant, in the cut-out layer, keeps its own.</li>
 * </ul>
 * Without OptiFine nothing calls the hook; with Fluidlogged API none of these blocks is pseudo-water and nothing
 * changes.
 */
public final class ShaderWater {

    private ShaderWater() {
    }

    /**
     * OptiFine's {@code SVertexBuilder.pushEntity}: the state whose id its quads carry.
     *
     * @return vanilla water for a pseudo-water block that is water, drawn in the translucent layer; else the state
     */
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

    /** @return true for a pseudo-water block: drawn in the cut-out (plant) and translucent (water surface) layers */
    public static boolean pseudoWaterLayer(BlockRenderLayer layer) {
        return layer == BlockRenderLayer.CUTOUT || layer == BlockRenderLayer.TRANSLUCENT;
    }

    /** Every pseudo-water model ({@code blockstates/pseudo_water/}) draws its water in one layer, the rest in the other. */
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

    /** @return true if the quad is water (vanilla's water sprites) */
    static boolean water(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.getSprite();
        String name = sprite == null ? "" : sprite.getIconName();
        return name.startsWith("minecraft:blocks/water_");
    }

    /** Water quads in the translucent layer, everything else in the cut-out layer; outside chunk building, all. */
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
